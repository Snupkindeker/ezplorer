package com.snupkindeker.ezplorer.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import com.snupkindeker.ezplorer.util.FileTypeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlinx.coroutines.ensureActive
import java.util.PriorityQueue

class FileRepository(private val context: Context) {

    private val ignoredDirs = setOf("Android", "LOST.DIR")
    private val whitespaceRegex = Regex("\\s+")

    suspend fun getRecentFiles(limit: Int = 500): List<FileItem> =
        withContext(Dispatchers.IO) {
            val root = Environment.getExternalStorageDirectory()
            val result = scanFilesRecursive(root)
            result.sortedByDescending { it.dateModified }.take(limit)
        }

    suspend fun getCategoryFiles(category: String, limit: Int = 1000): List<FileItem> =
        withContext(Dispatchers.IO) {
            val root = Environment.getExternalStorageDirectory()
            scanFilesRecursive(root)
                .filter { matchesCategory(it, category) }
                .sortedByDescending { it.dateModified }
                .take(limit)
        }

    suspend fun listDirectory(directory: File): List<FileItem> =
        withContext(Dispatchers.IO) {
            val children = try {
                directory.listFiles()
            } catch (e: SecurityException) {
                null
            } ?: return@withContext emptyList()

            val dirs = mutableListOf<FileItem>()
            val files = mutableListOf<FileItem>()

            for (child in children) {
                val name = child.name
                if (name.startsWith(".")) continue

                if (child.isDirectory) {
                    // if (name in ignoredDirs) continue
                    dirs += FileItem(
                        id            = child.absolutePath,
                        name          = name,
                        uri           = Uri.fromFile(child),
                        path          = child.absolutePath,
                        mimeType      = null,
                        size          = 0L,
                        dateModified  = child.lastModified() / 1000L,
                        fileTypeLabel = "Папка",
                        isDirectory   = true
                    )
                } else if (child.isFile) {
                    val mime = getMimeType(child)
                    files += FileItem(
                        id            = child.absolutePath,
                        name          = name,
                        uri           = Uri.fromFile(child),
                        path          = child.absolutePath,
                        mimeType      = mime,
                        size          = child.length(),
                        dateModified  = child.lastModified() / 1000L,
                        fileTypeLabel = FileTypeFormatter.format(mime, name),
                        isDirectory   = false
                    )
                }
            }

            dirs.sortedBy { it.name.lowercase() } +
                    files.sortedBy { it.name.lowercase() }
        }

    private fun scanFilesRecursive(root: File): List<FileItem> {
        val result = ArrayList<FileItem>()
        val queue = ArrayDeque<File>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val dir = queue.removeFirst()
            val children = try {
                dir.listFiles()
            } catch (e: SecurityException) {
                null
            } ?: continue

            for (child in children) {
                val name = child.name
                if (name.startsWith(".")) continue

                if (child.isDirectory) {
                    if (name in ignoredDirs) continue
                    queue.add(child)
                } else if (child.isFile) {
                    val mime = getMimeType(child)
                    result += FileItem(
                        id            = child.absolutePath,
                        name          = name,
                        uri           = Uri.fromFile(child),
                        path          = child.absolutePath,
                        mimeType      = mime,
                        size          = child.length(),
                        dateModified  = child.lastModified() / 1000L,
                        fileTypeLabel = FileTypeFormatter.format(mime, name),
                        isDirectory   = false
                    )
                }
            }
        }
        return result
    }

    private fun matchesCategory(file: FileItem, category: String): Boolean {
        val ext = file.name.substringAfterLast('.', "").lowercase()
        val mime = file.mimeType?.lowercase().orEmpty()

        return when (category) {
            "Документы" -> mime == "application/pdf" ||
                    mime.startsWith("text/") ||
                    mime == "application/json" ||
                    mime.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml") ||
                    mime == "application/msword" ||
                    mime.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml") ||
                    mime == "application/vnd.ms-excel" ||
                    mime.startsWith("application/vnd.openxmlformats-officedocument.presentationml") ||
                    mime == "application/vnd.ms-powerpoint" ||
                    ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "odt", "csv", "json", "xml", "log")

            "Изображения" -> mime.startsWith("image/") ||
                    ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic")

            "Видео" -> mime.startsWith("video/") ||
                    ext in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")

            "Музыка" -> mime.startsWith("audio/") ||
                    ext in setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus")

            "Архивы" -> mime in listOf(
                "application/zip", "application/x-zip-compressed",
                "application/x-rar-compressed", "application/vnd.rar",
                "application/x-7z-compressed", "application/x-tar",
                "application/gzip", "application/x-gzip"
            ) || ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2")

            "APK" -> mime == "application/vnd.android.package-archive" || ext == "apk"

            else -> false
        }
    }

    suspend fun searchFiles(
        query: String,
        limit: Int = 500,
        rootDir: File = Environment.getExternalStorageDirectory(),
        category: String? = null
    ): List<FileItem> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty() || limit <= 0) return@withContext emptyList()

            val matcher = buildMatcher(trimmed)
            val storageRoot = Environment.getExternalStorageDirectory()
            val isRootSearch = rootDir.absolutePath == storageRoot.absolutePath
            val heap = PriorityQueue<FileItem>(limit, compareBy<FileItem> { it.dateModified })

            fun addMatch(item: FileItem) {
                if (heap.size < limit) {
                    heap.add(item)
                } else {
                    val oldest = heap.peek()
                    if (oldest != null && item.dateModified > oldest.dateModified) {
                        heap.poll()
                        heap.add(item)
                    }
                }
            }

            val stack = ArrayDeque<File>()
            stack.addLast(rootDir)

            while (stack.isNotEmpty()) {
                ensureActive()
                val dir = stack.removeLast()
                val children = try {
                    dir.listFiles()
                } catch (e: SecurityException) {
                    null
                } ?: continue

                for (child in children) {
                    ensureActive()
                    val name = child.name
                    if (name.startsWith(".")) continue

                    if (child.isDirectory) {
                        if (isRootSearch && name in ignoredDirs) continue

                        if (matcher(name) && category == null) {
                            addMatch(
                                FileItem(
                                    id            = child.absolutePath,
                                    name          = name,
                                    uri           = Uri.fromFile(child),
                                    path          = child.absolutePath,
                                    mimeType      = null,
                                    size          = 0L,
                                    dateModified  = child.lastModified() / 1000L,
                                    fileTypeLabel = "Папка",
                                    isDirectory   = true
                                )
                            )
                        }
                        stack.addLast(child)
                    } else if (child.isFile) {
                        if (matcher(name)) {
                            val mime = getMimeType(child)
                            val item = FileItem(
                                id            = child.absolutePath,
                                name          = name,
                                uri           = Uri.fromFile(child),
                                path          = child.absolutePath,
                                mimeType      = mime,
                                size          = child.length(),
                                dateModified  = child.lastModified() / 1000L,
                                fileTypeLabel = FileTypeFormatter.format(mime, name),
                                isDirectory   = false
                            )
                            if (category == null || matchesCategory(item, category)) {
                                addMatch(item)
                            }
                        }
                    }
                }
            }

            heap.toList().sortedByDescending { it.dateModified }
        }

    data class DeleteResult(
        val deleted: Int,
        val failed: Int,
        val failedNames: List<String>
    )

    suspend fun deleteFiles(files: List<FileItem>): DeleteResult = withContext(Dispatchers.IO) {
        var deleted = 0
        var failed = 0
        val failedNames = mutableListOf<String>()

        files.forEach { item ->
            val file = File(item.path)
            if (!file.exists()) {
                deleted++
                return@forEach
            }
            try {
                val ok = if (item.isDirectory) file.deleteRecursively() else file.delete()
                if (ok) deleted++ else {
                    failed++
                    failedNames.add(item.name)
                }
            } catch (e: Exception) {
                failed++
                failedNames.add(item.name)
            }
        }

        DeleteResult(deleted, failed, failedNames)
    }

    private fun buildMatcher(query: String): (String) -> Boolean {
        val hasWildcard = query.indexOf('*') >= 0 || query.indexOf('?') >= 0

        if (hasWildcard) {
            val regex = globToRegex(query)
            return { name -> regex.matches(name) }
        }

        val tokens = query.split(whitespaceRegex).filter { it.isNotEmpty() }
        return { name ->
            tokens.all { token -> name.contains(token, ignoreCase = true) }
        }
    }

    private fun globToRegex(glob: String): Regex {
        val sb = StringBuilder("^")
        for (c in glob) {
            when (c) {
                '*' -> sb.append(".*")
                '?' -> sb.append('.')
                '.', '\\', '+', '^', '$', '(', ')', '[', ']', '{', '}', '|' ->
                    sb.append('\\').append(c)
                else -> sb.append(c)
            }
        }
        sb.append('$')
        return Regex(sb.toString(), RegexOption.IGNORE_CASE)
    }

    private fun getMimeType(file: File): String? {
        val ext = file.extension.lowercase()
        if (ext.isEmpty()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }
}
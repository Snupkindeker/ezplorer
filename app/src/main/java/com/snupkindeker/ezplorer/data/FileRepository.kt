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

    suspend fun getCategoryFiles(category: OverviewCategory, limit: Int = 1000): List<FileItem> =
        withContext(Dispatchers.IO) {
            val root = Environment.getExternalStorageDirectory()
            val exts = category.extensions.map { it.lowercase() }.toSet()
            scanFilesRecursive(root)
                .filter { matchesExtensions(it, exts) }
                .sortedByDescending { it.dateModified }
                .take(limit)
        }

    private fun matchesExtensions(file: FileItem, exts: Set<String>): Boolean {
        val name = file.name.lowercase()
        val ext = name.substringAfterLast('.', "")
        if (ext in exts) return true
        if (name.endsWith(".tar.gz") && ("tar.gz" in exts || "gz" in exts)) return true
        if (name.endsWith(".tar.xz") && ("tar.xz" in exts || "xz" in exts)) return true
        return false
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

    suspend fun searchFiles(
        query: String,
        limit: Int = 500,
        rootDir: File = Environment.getExternalStorageDirectory(),
        category: OverviewCategory? = null
    ): List<FileItem> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty() || limit <= 0) return@withContext emptyList()

            val matcher = buildMatcher(trimmed)
            val storageRoot = Environment.getExternalStorageDirectory()
            val isRootSearch = rootDir.absolutePath == storageRoot.absolutePath
            val heap = PriorityQueue<FileItem>(limit, compareBy<FileItem> { it.dateModified })
            val categoryExts = category?.extensions?.map { it.lowercase() }?.toSet()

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
                } catch (_: SecurityException) {
                    null
                } ?: continue

                for (child in children) {
                    ensureActive()
                    val name = child.name
                    if (name.startsWith(".")) continue

                    if (child.isDirectory) {
                        if (isRootSearch && name in ignoredDirs) continue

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
                            if (categoryExts == null || matchesExtensions(item, categoryExts)) {
                                addMatch(item)
                            }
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
                            if (categoryExts == null || matchesExtensions(item, categoryExts)) {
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

    data class OperationResult(
        val success: Int,
        val failed: Int,
        val failedNames: List<String>
    )

    suspend fun moveFiles(files: List<FileItem>, destinationDir: File): OperationResult =
        withContext(Dispatchers.IO) {
            if (!destinationDir.exists() || !destinationDir.isDirectory) {
                return@withContext OperationResult(0, files.size, files.map { it.name })
            }
            var success = 0
            var failed = 0
            val failedNames = mutableListOf<String>()

            files.forEach { item ->
                val source = File(item.path)
                if (!source.exists()) {
                    failed++
                    failedNames.add(item.name)
                    return@forEach
                }
                // Нельзя переместить папку внутрь самой себя
                if (source.isDirectory &&
                    (destinationDir.absolutePath == source.absolutePath ||
                            destinationDir.absolutePath.startsWith(source.absolutePath + File.separator))
                ) {
                    failed++
                    failedNames.add(item.name)
                    return@forEach
                }
                // Перемещение в ту же папку — no-op
                if (source.parentFile?.absolutePath == destinationDir.absolutePath) {
                    success++
                    return@forEach
                }

                val target = uniqueTarget(destinationDir, source.name)
                val ok = try {
                    if (source.renameTo(target)) {
                        true
                    } else {
                        if (copyRecursive(source, target)) {
                            if (source.isDirectory) source.deleteRecursively() else source.delete()
                        } else false
                    }
                } catch (e: Exception) {
                    false
                }

                if (ok) success++ else {
                    failed++
                    failedNames.add(item.name)
                }
            }
            OperationResult(success, failed, failedNames)
        }

    suspend fun copyFiles(files: List<FileItem>, destinationDir: File): OperationResult =
        withContext(Dispatchers.IO) {
            if (!destinationDir.exists() || !destinationDir.isDirectory) {
                return@withContext OperationResult(0, files.size, files.map { it.name })
            }
            var success = 0
            var failed = 0
            val failedNames = mutableListOf<String>()

            files.forEach { item ->
                val source = File(item.path)
                if (!source.exists()) {
                    failed++
                    failedNames.add(item.name)
                    return@forEach
                }
                if (source.isDirectory &&
                    (destinationDir.absolutePath == source.absolutePath ||
                            destinationDir.absolutePath.startsWith(source.absolutePath + File.separator))
                ) {
                    failed++
                    failedNames.add(item.name)
                    return@forEach
                }

                val target = uniqueTarget(destinationDir, source.name)
                val ok = try {
                    copyRecursive(source, target)
                } catch (e: Exception) {
                    false
                }

                if (ok) success++ else {
                    failed++
                    failedNames.add(item.name)
                }
            }
            OperationResult(success, failed, failedNames)
        }

    suspend fun renameFile(file: FileItem, newName: String): Boolean =
        withContext(Dispatchers.IO) {
            val trimmed = newName.trim()
            if (trimmed.isEmpty() || trimmed.contains('/') || trimmed.contains('\\')) return@withContext false

            val source = File(file.path)
            val parent = source.parentFile ?: return@withContext false
            val target = File(parent, trimmed)

            if (target.absolutePath == source.absolutePath) return@withContext true
            if (target.exists()) return@withContext false

            try {
                source.renameTo(target)
            } catch (e: Exception) {
                false
            }
        }

    private fun uniqueTarget(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate

        val hasExt = name.contains('.')
        val base = if (hasExt) name.substringBeforeLast('.') else name
        val ext = if (hasExt) "." + name.substringAfterLast('.') else ""
        var index = 1
        while (true) {
            candidate = File(dir, "$base ($index)$ext")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private fun copyRecursive(source: File, target: File): Boolean {
        return try {
            if (source.isDirectory) {
                if (!target.exists() && !target.mkdirs()) return false
                val children = source.listFiles() ?: return true
                for (child in children) {
                    val childTarget = File(target, child.name)
                    if (!copyRecursive(child, childTarget)) return false
                }
                true
            } else {
                source.copyTo(target, overwrite = false)
                true
            }
        } catch (e: Exception) {
            false
        }
    }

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
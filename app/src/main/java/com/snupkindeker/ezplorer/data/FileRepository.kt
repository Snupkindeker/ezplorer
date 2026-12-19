package com.snupkindeker.ezplorer.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import com.snupkindeker.ezplorer.util.FileTypeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FileRepository(private val context: Context) {

    // Исключаемые папки верхнего/любого уровня
    private val ignoredDirs = setOf("Android", "LOST.DIR")

    suspend fun getRecentFiles(limit: Int = 500): List<FileItem> =
        withContext(Dispatchers.IO) {
            val root = Environment.getExternalStorageDirectory()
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
                    if (name.startsWith(".")) continue // скрытые файлы/папки

                    if (child.isDirectory) {
                        if (name in ignoredDirs) continue
                        queue.add(child)
                    } else if (child.isFile) {
                        val mime = getMimeType(child)
                        result.add(
                            FileItem(
                                id            = child.absolutePath,
                                name          = name,
                                uri           = Uri.fromFile(child),
                                path          = child.absolutePath,
                                mimeType      = mime,
                                size          = child.length(),
                                dateModified  = child.lastModified() / 1000L,
                                fileTypeLabel = FileTypeFormatter.format(mime, name)
                            )
                        )
                    }
                }
            }

            result.sortedByDescending { it.dateModified }.take(limit)
        }

    private fun getMimeType(file: File): String? {
        val ext = file.extension.lowercase()
        if (ext.isEmpty()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }
}
package com.snupkindeker.ezplorer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.snupkindeker.ezplorer.util.FileTypeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FileRepository(private val context: Context) {

    suspend fun getRecentFiles(limit: Int = 500): List<FileItem> =
        withContext(Dispatchers.IO) {
            if (hasAllFilesAccess()) {
                queryAllFilesViaMediaStore(limit)
            } else {
                // Резервный вариант, если разрешение ещё не получено
                emptyList()
            }
        }

    private fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    private fun queryAllFilesViaMediaStore(limit: Int): List<FileItem> {
        val files = mutableListOf<FileItem>()

        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.DATA // Путь к файлу (может быть null)
        )

        val selection = "${MediaStore.Files.FileColumns.SIZE} > 0"
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

        context.contentResolver.query(
            MediaStore.Files.getContentUri("external"),
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)

            var count = 0
            while (cursor.moveToNext() && count < limit) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: continue
                val mime = cursor.getString(mimeCol)
                val size = cursor.getLong(sizeCol)
                val date = cursor.getLong(dateCol)

                files += FileItem(
                    id = id,
                    name = name,
                    uri = ContentUris.withAppendedId(
                        MediaStore.Files.getContentUri("external"), id
                    ),
                    mimeType = mime,
                    size = size,
                    dateModified = date,
                    fileTypeLabel = FileTypeFormatter.format(mime, name)
                )
                count++
            }
        }

        return files
    }

    // Метод для будущего обзора файлов по прямому пути
    suspend fun listFilesInDirectory(directory: File): List<FileItem> =
        withContext(Dispatchers.IO) {
            directory.listFiles()?.map { file ->
                FileItem(
                    id = file.absolutePath.hashCode().toLong(),
                    name = file.name,
                    uri = Uri.fromFile(file),
                    mimeType = null, // можно определить позже
                    size = file.length(),
                    dateModified = file.lastModified() / 1000,
                    fileTypeLabel = FileTypeFormatter.format(null, file.name)
                )
            } ?: emptyList()
        }
}
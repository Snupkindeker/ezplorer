package com.snupkindeker.ezplorer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.snupkindeker.ezplorer.util.FileTypeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileRepository(private val context: Context) {

    suspend fun getRecentFiles(limit: Int = 500): List<FileItem> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<FileItem>()

            result += queryCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, limit)
            result += queryCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, limit)
            result += queryCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, limit)

            result
                .sortedByDescending { it.dateModified }
                .take(limit)
        }

    private fun queryCollection(
        collection: Uri,
        limit: Int
    ): List<FileItem> {
        val files = mutableListOf<FileItem>()

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol   = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id   = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val mime = cursor.getString(mimeCol)
                    val size = cursor.getLong(sizeCol)
                    val date = cursor.getLong(dateCol)

                    files += FileItem(
                        id            = id,
                        name          = name,
                        uri           = ContentUris.withAppendedId(collection, id),
                        mimeType      = mime,
                        size          = size,
                        dateModified  = date,
                        fileTypeLabel = FileTypeFormatter.format(mime, name)
                    )
                    count++
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return files
    }
}
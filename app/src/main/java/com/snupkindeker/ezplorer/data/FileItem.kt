package com.snupkindeker.ezplorer.data

import android.net.Uri

data class FileItem(
    val id: Long,
    val name: String,
    val uri: Uri,
    val mimeType: String?,
    val size: Long,
    val dateModified: Long,      // секунды с epoch
    val fileTypeLabel: String    // «Изображение JPG», «Аудио MP3» и т.п.
) {
    val dateModifiedMillis: Long get() = dateModified * 1000L
}
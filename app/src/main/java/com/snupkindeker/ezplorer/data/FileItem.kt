package com.snupkindeker.ezplorer.data

import android.net.Uri

data class FileItem(
    val id: String,              // абсолютный путь (уникальный ключ)
    val name: String,
    val uri: Uri,
    val path: String,
    val mimeType: String?,
    val size: Long,
    val dateModified: Long,      // секунды с epoch
    val fileTypeLabel: String
) {
    val dateModifiedMillis: Long get() = dateModified * 1000L
}
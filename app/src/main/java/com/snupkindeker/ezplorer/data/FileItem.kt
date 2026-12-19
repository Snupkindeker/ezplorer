package com.snupkindeker.ezplorer.data

import android.net.Uri

data class FileItem(
    val id: String,
    val name: String,
    val uri: Uri? = null,
    val path: String,
    val mimeType: String?,
    val size: Long,
    val dateModified: Long,
    val fileTypeLabel: String,
    val isDirectory: Boolean = false
) {
    val dateModifiedMillis: Long get() = dateModified * 1000L
}
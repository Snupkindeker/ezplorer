package com.snupkindeker.ezplorer.util

import android.content.Context
import android.webkit.MimeTypeMap
import androidx.annotation.StringRes
import com.snupkindeker.ezplorer.R

fun interface StringProvider {
    fun get(@StringRes resId: Int, vararg args: Any): String
}

object FileTypeFormatter {

    fun format(context: Context, mimeType: String?, fileName: String): String =
        format(mimeType, fileName) { resId, args -> context.getString(resId, *args) }

    fun format(
        mimeType: String?,
        fileName: String,
        provider: StringProvider
    ): String {
        val ext = fileName.substringAfterLast('.', "").uppercase()
        val extLower = ext.lowercase()

        when {
            mimeType == null -> Unit
            mimeType.startsWith("image/") ->
                return if (ext.isNotEmpty()) provider.get(R.string.type_image, ext)
                else provider.get(R.string.type_image_no_ext)
            mimeType.startsWith("video/") ->
                return if (ext.isNotEmpty()) provider.get(R.string.type_video, ext)
                else provider.get(R.string.type_video_no_ext)
            mimeType.startsWith("audio/") ->
                return if (ext.isNotEmpty()) provider.get(R.string.type_audio, ext)
                else provider.get(R.string.type_audio_no_ext)
            mimeType == "application/pdf" -> return provider.get(R.string.type_document_pdf)
            mimeType == "application/vnd.android.package-archive" -> return provider.get(R.string.type_apk)
            mimeType.startsWith("text/") ->
                return if (ext.isNotEmpty()) provider.get(R.string.type_text, ext)
                else provider.get(R.string.type_text_no_ext)
            mimeType == "application/json" -> return provider.get(R.string.type_json)
            mimeType in listOf(
                "application/zip", "application/x-zip-compressed",
                "application/x-rar-compressed", "application/vnd.rar",
                "application/x-7z-compressed", "application/x-tar",
                "application/gzip", "application/x-gzip"
            ) -> return if (ext.isNotEmpty()) provider.get(R.string.type_archive, ext)
            else provider.get(R.string.type_archive_no_ext)
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml") ||
                    mimeType == "application/msword" -> return provider.get(R.string.type_docx)
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml") ||
                    mimeType == "application/vnd.ms-excel" -> return provider.get(R.string.type_xlsx)
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.presentationml") ||
                    mimeType == "application/vnd.ms-powerpoint" -> return provider.get(R.string.type_pptx)
        }

        val imageExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg")
        val videoExt = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
        val audioExt = setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus", "wma")
        val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "bz2")
        val textExt = setOf("txt", "md", "log", "csv", "json", "xml")

        return when {
            extLower in imageExt -> provider.get(R.string.type_image, ext)
            extLower in videoExt -> provider.get(R.string.type_video, ext)
            extLower in audioExt -> provider.get(R.string.type_audio, ext)
            extLower in archiveExt -> provider.get(R.string.type_archive, ext)
            extLower in textExt -> provider.get(R.string.type_text, ext)
            extLower == "apk" -> provider.get(R.string.type_apk)
            extLower == "pdf" -> provider.get(R.string.type_document_pdf)
            else -> {
                val extFromMime = mimeType?.let {
                    MimeTypeMap.getSingleton().getExtensionFromMimeType(it)
                }
                when {
                    extFromMime != null -> provider.get(R.string.type_file, extFromMime.uppercase())
                    ext.isNotEmpty() -> provider.get(R.string.type_file, ext)
                    else -> provider.get(R.string.type_file_no_ext)
                }
            }
        }
    }
}
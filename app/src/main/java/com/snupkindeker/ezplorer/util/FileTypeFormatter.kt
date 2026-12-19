package com.snupkindeker.ezplorer.util

import android.webkit.MimeTypeMap

object FileTypeFormatter {

    private val audioExt = setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus", "wma")
    private val imageExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg")
    private val videoExt = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
    private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "bz2")
    private val textExt = setOf("txt", "md", "log", "csv", "json", "xml")

    fun format(mimeType: String?, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").uppercase()
        val extLower = ext.lowercase()

        // Приоритет MIME-типа
        when {
            mimeType == null -> Unit // упадём в проверку по расширению
            mimeType.startsWith("image/") -> return if (ext.isNotEmpty()) "Изображение $ext" else "Изображение"
            mimeType.startsWith("video/") -> return if (ext.isNotEmpty()) "Видео $ext" else "Видео"
            mimeType.startsWith("audio/") -> return if (ext.isNotEmpty()) "Аудио $ext" else "Аудио"
            mimeType == "application/pdf" -> return "Документ PDF"
            mimeType == "application/vnd.android.package-archive" -> return "Приложение APK"
            mimeType.startsWith("text/") -> return if (ext.isNotEmpty()) "Текст $ext" else "Текст"
            mimeType == "application/json" -> return "Документ JSON"
            mimeType in listOf(
                "application/zip", "application/x-zip-compressed",
                "application/x-rar-compressed", "application/vnd.rar",
                "application/x-7z-compressed", "application/x-tar",
                "application/gzip", "application/x-gzip"
            ) -> return if (ext.isNotEmpty()) "Архив $ext" else "Архив"
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml") ||
                    mimeType == "application/msword" -> return "Документ DOCX"
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml") ||
                    mimeType == "application/vnd.ms-excel" -> return "Таблица XLSX"
            mimeType.startsWith("application/vnd.openxmlformats-officedocument.presentationml") ||
                    mimeType == "application/vnd.ms-powerpoint" -> return "Презентация PPTX"
        }

        // Фолбэк по расширению
        return when {
            extLower in imageExt -> "Изображение $ext"
            extLower in videoExt -> "Видео $ext"
            extLower in audioExt -> "Аудио $ext"
            extLower in archiveExt -> "Архив $ext"
            extLower in textExt -> "Текст $ext"
            extLower == "apk" -> "Приложение APK"
            extLower == "pdf" -> "Документ PDF"
            else -> {
                val extFromMime = mimeType?.let {
                    MimeTypeMap.getSingleton().getExtensionFromMimeType(it)
                }
                when {
                    extFromMime != null -> "Файл ${extFromMime.uppercase()}"
                    ext.isNotEmpty()    -> "Файл $ext"
                    else                -> "Файл"
                }
            }
        }
    }
}
package com.snupkindeker.ezplorer.util

import android.webkit.MimeTypeMap

object FileTypeFormatter {

    fun format(mimeType: String?, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").uppercase()

        return when {
            mimeType == null ->
                if (ext.isNotEmpty()) "Файл $ext" else "Файл"

            mimeType.startsWith("image/") ->
                if (ext.isNotEmpty()) "Изображение $ext" else "Изображение"

            mimeType.startsWith("video/") ->
                if (ext.isNotEmpty()) "Видео $ext" else "Видео"

            mimeType.startsWith("audio/") ->
                if (ext.isNotEmpty()) "Аудио $ext" else "Аудио"

            mimeType == "application/pdf" -> "Документ PDF"

            mimeType in listOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/x-rar-compressed",
                "application/vnd.rar",
                "application/x-7z-compressed",
                "application/x-tar",
                "application/gzip",
                "application/x-gzip"
            ) -> if (ext.isNotEmpty()) "Архив $ext" else "Архив"

            mimeType == "application/vnd.android.package-archive" -> "Приложение APK"

            mimeType.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml") ||
                    mimeType == "application/msword" -> "Документ DOCX"

            mimeType.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml") ||
                    mimeType == "application/vnd.ms-excel" -> "Таблица XLSX"

            mimeType.startsWith("application/vnd.openxmlformats-officedocument.presentationml") ||
                    mimeType == "application/vnd.ms-powerpoint" -> "Презентация PPTX"

            mimeType.startsWith("text/") ->
                if (ext.isNotEmpty()) "Текст $ext" else "Текст"

            mimeType == "application/json" -> "Документ JSON"

            else -> {
                val extFromMime = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(mimeType)
                when {
                    extFromMime != null -> "Файл ${extFromMime.uppercase()}"
                    ext.isNotEmpty()    -> "Файл $ext"
                    else                -> "Файл"
                }
            }
        }
    }
}
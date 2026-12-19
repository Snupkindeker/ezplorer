package com.snupkindeker.ezplorer.ui

import com.snupkindeker.ezplorer.data.FileItem

object CategoryFilters {

    fun filtersFor(category: String): List<String> = when (category) {
        "Документы"   -> listOf("Все", "DOC", "XLS", "PDF", "PPT", "Др...")
        "Изображения" -> listOf("Все", "JPG", "PNG", "WEBP", "GIF", "Др...")
        "Видео"       -> listOf("Все", "MP4", "MKV", "AVI", "MOV", "Др...")
        "Музыка"      -> listOf("Все", "MP3", "FLAC", "WAV", "M4A", "Др...")
        "Архивы"      -> listOf("Все", "ZIP", "RAR", "7Z", "TAR", "Др...")
        "APK"         -> listOf("Все", "APK")
        else          -> listOf("Все")
    }

    private val chipExtensions = mapOf(
        "DOC"  to setOf("doc", "docx", "rtf", "odt"),
        "XLS"  to setOf("xls", "xlsx", "csv"),
        "PDF"  to setOf("pdf"),
        "PPT"  to setOf("ppt", "pptx"),
        "JPG"  to setOf("jpg", "jpeg"),
        "PNG"  to setOf("png"),
        "WEBP" to setOf("webp"),
        "GIF"  to setOf("gif"),
        "MP4"  to setOf("mp4", "m4v"),
        "MKV"  to setOf("mkv"),
        "AVI"  to setOf("avi"),
        "MOV"  to setOf("mov"),
        "MP3"  to setOf("mp3"),
        "FLAC" to setOf("flac"),
        "WAV"  to setOf("wav"),
        "M4A"  to setOf("m4a", "aac"),
        "ZIP"  to setOf("zip"),
        "RAR"  to setOf("rar"),
        "7Z"   to setOf("7z"),
        "TAR"  to setOf("tar", "gz", "bz2"),
        "APK"  to setOf("apk")
    )

    fun apply(files: List<FileItem>, category: String, filter: String): List<FileItem> {
        if (filter == "Все") return files

        if (filter == "Другое") {
            val standardExts = filtersFor(category)
                .filter { it != "Все" && it != "Другое" }
                .flatMap { chipExtensions[it].orEmpty() }
                .toSet()
            return files.filter { file ->
                file.name.substringAfterLast('.', "").lowercase() !in standardExts
            }
        }

        val exts = chipExtensions[filter] ?: return files
        return files.filter { file ->
            file.name.substringAfterLast('.', "").lowercase() in exts
        }
    }
}
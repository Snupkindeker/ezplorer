package com.snupkindeker.ezplorer.ui

import android.annotation.SuppressLint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.OverviewCategory
import com.snupkindeker.ezplorer.R

object CategoryFilters {
    const val ALL_FILTER = "Все"
    const val OTHER_FILTER = "Другое"

    // ---------- Для встроенных категорий по названию (String) ----------

    private fun builtinName(category: OverviewCategory): String = when (category.id) {
        "documents" -> "Документы"
        "images" -> "Изображения"
        "videos" -> "Видео"
        "music" -> "Музыка"
        "archives" -> "Архивы"
        "apk" -> "APK"
        else -> category.title
    }

    fun filtersFor(category: String): List<String> = when (category) {
        "Документы"   -> listOf(ALL_FILTER, "DOC", "XLS", "PDF", "PPT", OTHER_FILTER)
        "Изображения" -> listOf(ALL_FILTER, "JPG", "PNG", "WEBP", "GIF", OTHER_FILTER)
        "Видео"       -> listOf(ALL_FILTER, "MP4", "MKV", "AVI", "MOV", OTHER_FILTER)
        "Музыка"      -> listOf(ALL_FILTER, "MP3", "FLAC", "WAV", "M4A", OTHER_FILTER)
        "Архивы"      -> listOf(ALL_FILTER, "ZIP", "RAR", "7Z", "TAR", OTHER_FILTER)
        "APK"         -> listOf(ALL_FILTER, "APK")
        else          -> listOf(ALL_FILTER)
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
        if (filter == ALL_FILTER) return files

        if (filter == OTHER_FILTER) {
            val standardExts = filtersFor(category)
                .filter { it != ALL_FILTER && it != OTHER_FILTER }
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

    // ---------- Для категорий из настроек (OverviewCategory) ----------

    fun filtersFor(category: OverviewCategory): List<String> {
        if (category.isBuiltin) return filtersFor(builtinName(category))

        val exts = category.extensions.map { it.uppercase() }.distinct()
        return if (exts.size <= 1) listOf(ALL_FILTER) + exts
        else listOf(ALL_FILTER) + exts + OTHER_FILTER
    }

    fun apply(files: List<FileItem>, category: OverviewCategory, filter: String): List<FileItem> {
        if (filter == ALL_FILTER) return files
        if (category.isBuiltin) return apply(files, builtinName(category), filter)

        if (filter == OTHER_FILTER) {
            val standard = category.extensions.map { it.lowercase() }.toSet()
            return files.filter { file ->
                file.name.substringAfterLast('.', "").lowercase() !in standard
            }
        }

        val ext = filter.lowercase()
        return files.filter { file ->
            file.name.substringAfterLast('.', "").lowercase() == ext
        }
    }
}
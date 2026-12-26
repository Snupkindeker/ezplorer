package com.snupkindeker.ezplorer.data

import androidx.annotation.StringRes
import com.snupkindeker.ezplorer.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

data class AccentPreset(
    @StringRes val nameRes: Int,
    val argb: Long
)

data class OverviewCategory(
    val id: String,
    val title: String,
    val iconKey: String,
    val extensions: List<String>,
    val isBuiltin: Boolean = false
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: Long = DEFAULT_ACCENTS.first().argb,
    val categories: List<OverviewCategory> = DEFAULT_CATEGORIES
)

val DEFAULT_ACCENTS = listOf(
    AccentPreset(R.string.accent_lavender, 0xFFB388FF),
    AccentPreset(R.string.accent_soft_blue, 0xFF8AB4F8),
    AccentPreset(R.string.accent_mint, 0xFF80CBC4),
    AccentPreset(R.string.accent_sage, 0xFFA5D6A7),
    AccentPreset(R.string.accent_peach, 0xFFFFAB91),
    AccentPreset(R.string.accent_rose, 0xFFF48FB1),
    AccentPreset(R.string.accent_amber, 0xFFFFD54F)
)

val DEFAULT_CATEGORIES = listOf(
    OverviewCategory(
        id = "documents",
        title = "Документы",
        iconKey = "document",
        extensions = listOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "rtf", "odt", "csv", "json", "xml", "log"
        ),
        isBuiltin = true
    ),
    OverviewCategory(
        id = "images",
        title = "Изображения",
        iconKey = "image",
        extensions = listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic"),
        isBuiltin = true
    ),
    OverviewCategory(
        id = "videos",
        title = "Видео",
        iconKey = "video",
        extensions = listOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v"),
        isBuiltin = true
    ),
    OverviewCategory(
        id = "music",
        title = "Музыка",
        iconKey = "audio",
        extensions = listOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus"),
        isBuiltin = true
    ),
    OverviewCategory(
        id = "archives",
        title = "Архивы",
        iconKey = "archive",
        extensions = listOf("zip", "rar", "7z", "tar", "gz", "xz", "bz2", "tgz", "txz"),
        isBuiltin = true
    ),
    OverviewCategory(
        id = "apk",
        title = "APK",
        iconKey = "apk",
        extensions = listOf("apk"),
        isBuiltin = true
    )
)
package com.snupkindeker.ezplorer.data

enum class ThemeMode(val label: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

data class AccentPreset(
    val name: String,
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
    AccentPreset("Лаванда",      0xFFB388FF),
    AccentPreset("Мягкий синий", 0xFF8AB4F8),
    AccentPreset("Мята",         0xFF80CBC4),
    AccentPreset("Шалфей",       0xFFA5D6A7),
    AccentPreset("Персик",       0xFFFFAB91),
    AccentPreset("Роза",         0xFFF48FB1),
    AccentPreset("Янтарь",       0xFFFFD54F)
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
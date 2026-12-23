package com.snupkindeker.ezplorer.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.snupkindeker.ezplorer.data.FileItem
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile

data class FileVisual(
    val icon: ImageVector,
    val tint: Color
)

object FileIconMapper {

    fun visualFor(file: FileItem): FileVisual {
        if (file.isDirectory) {
            return FileVisual(Icons.Rounded.Folder, Color(0xFFFFB300))
        }
        val ext = file.name.substringAfterLast('.', "").lowercase()
        val mime = file.mimeType?.lowercase().orEmpty()

        return when {
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg") ->
                FileVisual(Icons.Rounded.Image, Color(0xFF4CAF50))

            mime.startsWith("video/") || ext in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp") ->
                FileVisual(Icons.Rounded.Movie, Color(0xFFE91E63))

            mime.startsWith("audio/") || ext in setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus") ->
                FileVisual(Icons.Rounded.AudioFile, Color(0xFFFF9800))

            mime == "application/vnd.android.package-archive" || ext == "apk" ->
                FileVisual(Icons.Rounded.Android, Color(0xFF3DDC84))

            mime == "application/pdf" || ext == "pdf" ->
                FileVisual(Icons.Rounded.PictureAsPdf, Color(0xFFF44336))

            mime in listOf(
                "application/zip", "application/x-zip-compressed",
                "application/x-rar-compressed", "application/vnd.rar",
                "application/x-7z-compressed", "application/x-tar",
                "application/gzip", "application/x-gzip"
            ) || ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2") ->
                FileVisual(Icons.Rounded.FolderZip, Color(0xFFFFC107))

            mime.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml") ||
                    mime == "application/msword" || ext in setOf("doc", "docx", "rtf", "odt") ->
                FileVisual(Icons.Rounded.Description, Color(0xFF2196F3))

            mime.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml") ||
                    mime == "application/vnd.ms-excel" || ext in setOf("xls", "xlsx", "csv") ->
                FileVisual(Icons.Rounded.TableChart, Color(0xFF4CAF50))

            mime.startsWith("application/vnd.openxmlformats-officedocument.presentationml") ||
                    mime == "application/vnd.ms-powerpoint" || ext in setOf("ppt", "pptx") ->
                FileVisual(Icons.Rounded.Slideshow, Color(0xFFFF5722))

            mime.startsWith("text/") || mime == "application/json" ||
                    ext in setOf("txt", "md", "log", "json", "xml") ->
                FileVisual(Icons.AutoMirrored.Rounded.Article, Color(0xFF00BCD4))

            else ->
                FileVisual(Icons.AutoMirrored.Rounded.InsertDriveFile, Color(0xFF90A4AE))
        }
    }

    fun isImage(file: FileItem): Boolean {
        if (file.isDirectory) return false
        val ext = file.name.substringAfterLast('.', "").lowercase()
        return file.mimeType?.startsWith("image/") == true ||
                ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic")
    }

    fun iconForCategory(iconKey: String): ImageVector = when (iconKey) {
        "document" -> Icons.Rounded.Description
        "image"    -> Icons.Rounded.Image
        "video"    -> Icons.Rounded.Movie
        "audio"    -> Icons.Rounded.AudioFile
        "archive"  -> Icons.Rounded.FolderZip
        "apk"      -> Icons.Rounded.Android
        "code"     -> Icons.Rounded.Code
        "book"     -> Icons.Rounded.Book
        "star"     -> Icons.Rounded.Star
        "folder"   -> Icons.Rounded.Folder
        else       -> Icons.Rounded.Folder
    }

    fun colorForCategory(iconKey: String): Color = when (iconKey) {
        "document" -> Color(0xFF2196F3)
        "image"    -> Color(0xFF4CAF50)
        "video"    -> Color(0xFFE91E63)
        "audio"    -> Color(0xFFFF9800)
        "archive"  -> Color(0xFFFFC107)
        "apk"      -> Color(0xFF3DDC84)
        "code"     -> Color(0xFF9C27B0)
        "book"     -> Color(0xFF00BCD4)
        "star"     -> Color(0xFFFFD600)
        "folder"   -> Color(0xFFFFB300)
        else       -> Color(0xFF90A4AE)
    }
}
package com.snupkindeker.ezplorer.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.snupkindeker.ezplorer.data.FileItem
import java.io.File

object FileOpener {

    fun openFile(context: Context, file: FileItem) {
        if (file.isDirectory) return

        val actualFile = File(file.path)
        if (!actualFile.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show()
            return
        }

        val ext = actualFile.extension.lowercase()

        // APK: на Android 8+ нужно разрешение «Установка неизвестных приложений»
        if (ext == "apk" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(settingsIntent)
                    Toast.makeText(
                        context,
                        "Разрешите установку приложений из этого источника и повторите",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "Не удалось открыть настройки", Toast.LENGTH_SHORT).show()
                }
                return
            }
        }

        val mimeType = resolveMimeType(file, ext)

        val uri: Uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                actualFile
            )
        } catch (e: IllegalArgumentException) {
            Toast.makeText(context, "Не удалось получить доступ к файлу", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Нет приложения для открытия этого файла", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Не удалось открыть файл", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resolveMimeType(file: FileItem, ext: String): String {
        if (ext == "apk") return "application/vnd.android.package-archive"
        file.mimeType?.takeIf { it.isNotBlank() }?.let { return it }
        if (ext.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
        }
        return "*/*"
    }

    fun shareFiles(context: Context, files: List<FileItem>) {
        val uris = ArrayList<Uri>()
        files.forEach { file ->
            if (file.isDirectory) return@forEach
            val actual = File(file.path)
            if (!actual.exists()) return@forEach
            try {
                uris.add(
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        actual
                    )
                )
            } catch (_: Exception) { /* пропускаем битые файлы */ }
        }

        if (uris.isEmpty()) {
            Toast.makeText(context, "Нет файлов для отправки", Toast.LENGTH_SHORT).show()
            return
        }

        val mimeTypes = files
            .filter { !it.isDirectory }
            .mapNotNull {
                val ext = it.name.substringAfterLast('.', "").lowercase()
                it.mimeType ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            }

        val type = when {
            mimeTypes.isEmpty() -> "*/*"
            mimeTypes.all { it == mimeTypes.first() } -> mimeTypes.first()
            else -> "*/*"
        }

        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            this.type = type
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(sendIntent, "Отправить файлы").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Не удалось открыть меню «Поделиться»", Toast.LENGTH_SHORT).show()
        }
    }

    fun openFileWithChooser(context: Context, file: FileItem) {
        if (file.isDirectory) return

        val actualFile = File(file.path)
        if (!actualFile.exists()) {
            Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show()
            return
        }

        val ext = actualFile.extension.lowercase()
        val mimeType = resolveMimeType(file, ext)

        val uri: Uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                actualFile
            )
        } catch (e: IllegalArgumentException) {
            Toast.makeText(context, "Не удалось получить доступ к файлу", Toast.LENGTH_SHORT).show()
            return
        }

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(viewIntent, "Открыть в приложении").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Нет приложений для открытия файла", Toast.LENGTH_SHORT).show()
        }
    }

    fun hasDefaultArchiveViewer(context: Context, file: FileItem): Boolean {
        val actual = File(file.path)
        if (!actual.exists()) return false
        val ext = actual.extension.lowercase()
        val mime = file.mimeType
            ?: android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "*/*"
        val uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", actual)
        } catch (_: Exception) { return false }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return intent.resolveActivity(context.packageManager) != null
    }
}
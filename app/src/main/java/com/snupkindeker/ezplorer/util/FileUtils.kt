package com.snupkindeker.ezplorer.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.snupkindeker.ezplorer.data.FileItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatFileSize(bytes: Long): String {
    if (bytes < 0) return "—"
    val units = arrayOf("Б", "КБ", "МБ", "ГБ", "ТБ")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.size - 1) {
        value /= 1024
        unitIndex++
    }
    return if (unitIndex == 0) "$bytes ${units[0]}"
    else String.format(Locale.US, "%.2f %s", value, units[unitIndex])
}

fun formatDateTime(millis: Long): String {
    val format = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
    return format.format(Date(millis))
}

fun copyPathsToClipboard(context: Context, files: List<FileItem>) {
    val text = files.joinToString("\n") { it.path }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Пути файлов", text))
    Toast.makeText(
        context,
        if (files.size == 1) "Путь скопирован в буфер обмена"
        else "Пути скопированы в буфер обмена",
        Toast.LENGTH_SHORT
    ).show()
}
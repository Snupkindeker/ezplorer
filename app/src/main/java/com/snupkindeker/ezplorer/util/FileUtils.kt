package com.snupkindeker.ezplorer.util

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatFileSize(bytes: Long, units: Array<String>): String {
    if (bytes < 0) return "—"
    if (bytes < 1024 || units.isEmpty()) return "$bytes ${units.firstOrNull().orEmpty()}"
    var value = bytes.toDouble()
    var i = 0
    while (value >= 1024 && i < units.lastIndex) {
        value /= 1024
        i++
    }
    return String.format(Locale.getDefault(), "%.2f %s", value, units[i])
}

fun formatFileSize(context: Context, bytes: Long): String = formatFileSize(
    bytes,
    arrayOf(
        context.getString(R.string.size_unit_b),
        context.getString(R.string.size_unit_kb),
        context.getString(R.string.size_unit_mb),
        context.getString(R.string.size_unit_gb),
        context.getString(R.string.size_unit_tb)
    )
)

@SuppressLint("ConstantLocale")
private val dateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss", Locale.getDefault())

fun formatDateTime(millis: Long): String =
    dateTimeFormatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun copyPathsToClipboard(context: Context, files: List<FileItem>) {
    if (files.isEmpty()) return
    val text = files.joinToString("\n") { it.path }
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(
        ClipData.newPlainText(context.getString(R.string.clipboard_label_paths), text)
    )
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(
            context,
            if (files.size == 1) context.getString(R.string.toast_path_copied)
            else context.getString(R.string.toast_paths_copied),
            Toast.LENGTH_SHORT
        ).show()
    }
}
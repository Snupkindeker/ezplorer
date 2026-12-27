package com.snupkindeker.ezplorer.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatFileSize(bytes: Long, units: Array<String>): String {
    if (bytes < 0) return "—"
    var value = bytes.toDouble()
    var i = 0
    while (value >= 1024 && i < units.lastIndex) {
        value /= 1024
        i++
    }
    return if (i == 0) "$bytes ${units[0]}"
    else String.format(Locale.US, "%.2f %s", value, units[i])
}

fun formatFileSize(context: Context, bytes: Long): String =
    formatFileSize(bytes, arrayOf(
        context.getString(R.string.size_unit_b),
        context.getString(R.string.size_unit_kb),
        context.getString(R.string.size_unit_mb),
        context.getString(R.string.size_unit_gb),
        context.getString(R.string.size_unit_tb)
    ))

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
        if (files.size == 1) context.getString(R.string.toast_path_copied)
        else context.getString(R.string.toast_paths_copied),
        Toast.LENGTH_SHORT
    ).show()
}
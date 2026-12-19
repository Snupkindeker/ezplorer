package com.snupkindeker.ezplorer.ui

import com.snupkindeker.ezplorer.data.FileItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun groupByDate(files: List<FileItem>): Map<String, List<FileItem>> {
    val now = Calendar.getInstance()

    val today = now.clone() as Calendar
    today.set(Calendar.HOUR_OF_DAY, 0)
    today.set(Calendar.MINUTE, 0)
    today.set(Calendar.SECOND, 0)
    today.set(Calendar.MILLISECOND, 0)

    val yesterday = today.clone() as Calendar
    yesterday.add(Calendar.DAY_OF_YEAR, -1)

    val weekAgo = today.clone() as Calendar
    weekAgo.add(Calendar.DAY_OF_YEAR, -7)

    val monthAgo = today.clone() as Calendar
    monthAgo.add(Calendar.MONTH, -1)

    val monthFormat = SimpleDateFormat("LLLL yyyy", Locale.forLanguageTag("ru-RU"))

    val result = LinkedHashMap<String, MutableList<FileItem>>()

    files.sortedByDescending { it.dateModified }.forEach { file ->
        val t = file.dateModifiedMillis
        val label = when {
            t >= today.timeInMillis     -> "Сегодня"
            t >= yesterday.timeInMillis -> "Вчера"
            t >= weekAgo.timeInMillis   -> "На этой неделе"
            t >= monthAgo.timeInMillis  -> "В этом месяце"
            else -> monthFormat.format(Date(t))
                .replaceFirstChar { it.uppercase() }
        }
        result.getOrPut(label) { mutableListOf() }.add(file)
    }

    return result
}
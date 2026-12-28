package com.snupkindeker.ezplorer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DateBucket {
    TODAY, YESTERDAY, THIS_WEEK, THIS_MONTH, MONTH_YEAR
}

data class DateLabel(
    val bucket: DateBucket,
    val monthYear: String? = null
)

fun bucketFor(millis: Long, now: Calendar = Calendar.getInstance()): DateLabel {
    val today = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val weekAgo = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
    val monthAgo = (today.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
    val monthFormat = SimpleDateFormat("LLLL yyyy", Locale.forLanguageTag("ru-RU"))

    return when {
        millis >= today.timeInMillis -> DateLabel(DateBucket.TODAY)
        millis >= yesterday.timeInMillis -> DateLabel(DateBucket.YESTERDAY)
        millis >= weekAgo.timeInMillis -> DateLabel(DateBucket.THIS_WEEK)
        millis >= monthAgo.timeInMillis -> DateLabel(DateBucket.THIS_MONTH)
        else -> DateLabel(
            bucket = DateBucket.MONTH_YEAR,
            monthYear = monthFormat.format(Date(millis))
                .replaceFirstChar { it.uppercase() }
        )
    }
}

fun groupFilesByDate(
    files: List<FileItem>,
    now: Calendar = Calendar.getInstance()
): Map<DateLabel, List<FileItem>> {
    val result = LinkedHashMap<DateLabel, MutableList<FileItem>>()
    files.sortedByDescending { it.dateModified }.forEach { file ->
        val label = bucketFor(file.dateModifiedMillis, now)
        result.getOrPut(label) { mutableListOf() }.add(file)
    }
    return result
}

@Composable
fun groupByDate(files: List<FileItem>): Map<String, List<FileItem>> {
    val grouped = groupFilesByDate(files)
    val result = LinkedHashMap<String, List<FileItem>>(grouped.size)
    for ((label, list) in grouped) {
        val title = when (label.bucket) {
            DateBucket.TODAY -> stringResource(R.string.date_today)
            DateBucket.YESTERDAY -> stringResource(R.string.date_yesterday)
            DateBucket.THIS_WEEK -> stringResource(R.string.date_this_week)
            DateBucket.THIS_MONTH -> stringResource(R.string.date_this_month)
            DateBucket.MONTH_YEAR -> label.monthYear.orEmpty()
        }
        result[title] = list
    }
    return result
}
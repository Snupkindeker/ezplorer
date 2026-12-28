package com.snupkindeker.ezplorer.ui

import com.snupkindeker.ezplorer.data.FileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateGroupingTest {

    private fun fileWithDate(name: String, seconds: Long) = FileItem(
        id = name,
        name = name,
        path = "/storage/emulated/0/$name",
        mimeType = null,
        size = 0,
        dateModified = seconds,
        fileTypeLabel = "",
        isDirectory = false
    )

    private fun localizedMap(files: List<FileItem>): Map<String, List<FileItem>> {
        val grouped = groupFilesByDate(files)
        return grouped.entries.associate { (label, list) ->
            val key = when (label.bucket) {
                DateBucket.TODAY -> "Сегодня"
                DateBucket.YESTERDAY -> "Вчера"
                DateBucket.THIS_WEEK -> "На этой неделе"
                DateBucket.THIS_MONTH -> "В этом месяце"
                DateBucket.MONTH_YEAR -> label.monthYear.orEmpty()
            }
            key to list
        }
    }

    @Test fun emptyList_returnsEmptyMap() {
        assertTrue(groupFilesByDate(emptyList()).isEmpty())
    }

    @Test fun todayFile_goesToTodayGroup() {
        val nowSec = System.currentTimeMillis() / 1000
        val map = localizedMap(listOf(fileWithDate("today", nowSec)))
        assertTrue(map.containsKey("Сегодня"))
        assertEquals("today", map["Сегодня"]!!.first().name)
    }

    @Test fun yesterdayFile_goesToYesterdayGroup() {
        val nowSec = System.currentTimeMillis() / 1000
        val map = localizedMap(listOf(fileWithDate("y", nowSec - 24 * 3600)))
        assertTrue(map.containsKey("Вчера"))
        assertEquals("y", map["Вчера"]!!.first().name)
    }

    @Test fun threeDaysAgo_goesToThisWeekGroup() {
        val nowSec = System.currentTimeMillis() / 1000
        val map = localizedMap(listOf(fileWithDate("w", nowSec - 3 * 24 * 3600)))
        assertTrue(map.containsKey("На этой неделе"))
    }

    @Test fun tenDaysAgo_goesToThisMonthGroup() {
        val nowSec = System.currentTimeMillis() / 1000
        val map = localizedMap(listOf(fileWithDate("m", nowSec - 10 * 24 * 3600)))
        assertTrue(map.containsKey("В этом месяце"))
    }

    @Test fun oldFile_goesToMonthYearGroup() {
        val nowSec = System.currentTimeMillis() / 1000
        val map = localizedMap(listOf(fileWithDate("old", nowSec - 400L * 24 * 3600)))
        val key = map.keys.first()
        assertFalse(key in setOf("Сегодня", "Вчера", "На этой неделе", "В этом месяце"))
        assertTrue(key.isNotEmpty())
    }

    @Test fun filesInSameGroup_sortedByDateDescending() {
        val nowSec = System.currentTimeMillis() / 1000
        val files = listOf(
            fileWithDate("older", nowSec - 3600),
            fileWithDate("newer", nowSec)
        )
        val map = localizedMap(files)
        val today = map["Сегодня"]
        assertEquals(listOf("newer", "older"), today!!.map { it.name })
    }

    @Test fun multipleFilesAcrossGroups_areDistributedCorrectly() {
        val nowSec = System.currentTimeMillis() / 1000
        val files = listOf(
            fileWithDate("t", nowSec),
            fileWithDate("y", nowSec - 24 * 3600),
            fileWithDate("w", nowSec - 3 * 24 * 3600),
            fileWithDate("m", nowSec - 10 * 24 * 3600)
        )
        val map = localizedMap(files)
        assertEquals(setOf("Сегодня", "Вчера", "На этой неделе", "В этом месяце"), map.keys)
    }
}
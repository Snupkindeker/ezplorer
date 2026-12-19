package com.snupkindeker.ezplorer.ui

import com.snupkindeker.ezplorer.data.FileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryFiltersTest {

    private fun file(name: String) = FileItem(
        id = name,
        name = name,
        uri = android.net.Uri.EMPTY,
        path = "/storage/emulated/0/$name",
        mimeType = null,
        size = 0,
        dateModified = 0,
        fileTypeLabel = "",
        isDirectory = false
    )

    @Test
    fun documentsFilter_doc_returnsOnlyDocFiles() {
        val files = listOf(file("a.docx"), file("b.pdf"), file("c.txt"))
        val filtered = CategoryFilters.apply(files, "Документы", "DOC")
        assertEquals(listOf("a.docx"), filtered.map { it.name })
    }

    @Test
    fun documentsFilter_pdf_returnsOnlyPdf() {
        val files = listOf(file("a.docx"), file("b.pdf"))
        val filtered = CategoryFilters.apply(files, "Документы", "PDF")
        assertEquals(listOf("b.pdf"), filtered.map { it.name })
    }

    @Test
    fun documentsFilter_other_returnsFilesOutsideStandardChips() {
        val files = listOf(file("a.docx"), file("b.txt"), file("c.fcstd"))
        val filtered = CategoryFilters.apply(files, "Документы", "Др...")
        assertEquals(listOf("b.txt", "c.fcstd"), filtered.map { it.name })
    }

    @Test
    fun musicFilter_mp3_returnsOnlyMp3() {
        val files = listOf(file("song.mp3"), file("track.flac"), file("voice.m4a"))
        val filtered = CategoryFilters.apply(files, "Музыка", "MP3")
        assertEquals(listOf("song.mp3"), filtered.map { it.name })
    }

    @Test
    fun filterAll_returnsAllFiles() {
        val files = listOf(file("a.docx"), file("b.pdf"))
        val filtered = CategoryFilters.apply(files, "Документы", "Все")
        assertEquals(files, filtered)
    }

    @Test
    fun filtersFor_apk_containsOnlyAllAndApk() {
        assertEquals(listOf("Все", "APK"), CategoryFilters.filtersFor("APK"))
    }
}
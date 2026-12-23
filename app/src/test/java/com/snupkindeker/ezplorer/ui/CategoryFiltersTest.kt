package com.snupkindeker.ezplorer.ui

import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.OverviewCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryFiltersTest {

    private fun file(name: String) = FileItem(
        id = name,
        name = name,
        path = "/storage/emulated/0/$name",
        mimeType = null,
        size = 0,
        dateModified = 0,
        fileTypeLabel = "",
        isDirectory = false
    )

    private fun customCategory(vararg exts: String) = OverviewCategory(
        id = "custom",
        title = "Мои",
        iconKey = "folder",
        extensions = exts.toList(),
        isBuiltin = false
    )

    @Test fun documentsFilter_doc_returnsOnlyDocFiles() {
        val files = listOf(file("a.docx"), file("b.pdf"), file("c.txt"))
        val filtered = CategoryFilters.apply(files, "Документы", "DOC")
        assertEquals(listOf("a.docx"), filtered.map { it.name })
    }

    @Test fun documentsFilter_pdf_returnsOnlyPdf() {
        val files = listOf(file("a.docx"), file("b.pdf"))
        val filtered = CategoryFilters.apply(files, "Документы", "PDF")
        assertEquals(listOf("b.pdf"), filtered.map { it.name })
    }

    @Test fun documentsFilter_other_returnsFilesOutsideStandardChips() {
        val files = listOf(file("a.docx"), file("b.xyz"), file("c.qwerty"))
        val filtered = CategoryFilters.apply(files, "Документы", CategoryFilters.OTHER_FILTER)
        assertEquals(listOf("b.xyz", "c.qwerty"), filtered.map { it.name })
    }

    @Test fun imagesFilter_jpg_returnsJpgAndJpeg() {
        val files = listOf(file("a.jpg"), file("b.jpeg"), file("c.png"))
        val filtered = CategoryFilters.apply(files, "Изображения", "JPG")
        assertEquals(listOf("a.jpg", "b.jpeg"), filtered.map { it.name })
    }

    @Test fun archivesFilter_tar_returnsTarGzBz2() {
        val files = listOf(file("a.tar"), file("b.gz"), file("c.bz2"), file("d.zip"))
        val filtered = CategoryFilters.apply(files, "Архивы", "TAR")
        assertEquals(listOf("a.tar", "b.gz", "c.bz2"), filtered.map { it.name })
    }

    @Test fun apkFilter_apk_returnsApk() {
        val files = listOf(file("app.apk"), file("app.zip"))
        val filtered = CategoryFilters.apply(files, "APK", "APK")
        assertEquals(listOf("app.apk"), filtered.map { it.name })
    }

    @Test fun musicFilter_mp3_returnsOnlyMp3() {
        val files = listOf(file("song.mp3"), file("track.flac"), file("voice.m4a"))
        val filtered = CategoryFilters.apply(files, "Музыка", "MP3")
        assertEquals(listOf("song.mp3"), filtered.map { it.name })
    }

    @Test fun filterAll_returnsAllFiles() {
        val files = listOf(file("a.docx"), file("b.pdf"))
        val filtered = CategoryFilters.apply(files, "Документы", CategoryFilters.ALL_FILTER)
        assertEquals(files, filtered)
    }

    @Test fun filtersFor_apk_containsOnlyAllAndApk() {
        assertEquals(listOf("Все", "APK"), CategoryFilters.filtersFor("APK"))
    }

    @Test fun filtersFor_images_containsExpectedChips() {
        val chips = CategoryFilters.filtersFor("Изображения")
        assertTrue(chips.contains("JPG"))
        assertTrue(chips.contains("PNG"))
        assertTrue(chips.contains("WEBP"))
        assertTrue(chips.contains("GIF"))
        assertTrue(chips.contains(CategoryFilters.OTHER_FILTER))
    }

    @Test fun caseInsensitive_musicMp3() {
        val files = listOf(file("SONG.MP3"), file("track.flac"))
        val filtered = CategoryFilters.apply(files, "Музыка", "MP3")
        assertEquals(listOf("SONG.MP3"), filtered.map { it.name })
    }

    @Test fun customCategory_filtersFor_twoExtensions() {
        val chips = CategoryFilters.filtersFor(customCategory("mp3", "wav"))
        assertEquals(
            listOf(CategoryFilters.ALL_FILTER, "MP3", "WAV", CategoryFilters.OTHER_FILTER),
            chips
        )
    }

    @Test fun customCategory_filtersFor_oneExtension() {
        val chips = CategoryFilters.filtersFor(customCategory("apk"))
        assertEquals(listOf(CategoryFilters.ALL_FILTER, "APK"), chips)
    }

    @Test fun customCategory_apply_other() {
        val cat = customCategory("mp3", "wav")
        val files = listOf(file("a.mp3"), file("b.txt"), file("c.wav"))
        val filtered = CategoryFilters.apply(files, cat, CategoryFilters.OTHER_FILTER)
        assertEquals(listOf("b.txt"), filtered.map { it.name })
    }

    @Test fun customCategory_apply_specificExtension() {
        val cat = customCategory("mp3", "wav")
        val files = listOf(file("a.mp3"), file("b.wav"), file("c.ogg"))
        val filtered = CategoryFilters.apply(files, cat, "MP3")
        assertEquals(listOf("a.mp3"), filtered.map { it.name })
    }

    @Test fun unknownFilter_forBuiltin_returnsAll() {
        val files = listOf(file("a.docx"), file("b.pdf"))
        val filtered = CategoryFilters.apply(files, "Документы", "XYZ")
        assertEquals(files, filtered)
    }

    @Test fun unknownFilter_forCustom_returnsMatchingExtOnly() {
        val cat = customCategory("mp3")
        val files = listOf(file("a.mp3"), file("b.txt"))
        val filtered = CategoryFilters.apply(files, cat, "XYZ")
        assertTrue(filtered.isEmpty())
    }

    @Test fun otherFilter_doesNotIncludeStandardExts() {
        val files = listOf(file("a.mp3"), file("b.wav"), file("c.ogg"))
        val filtered = CategoryFilters.apply(files, customCategory("mp3", "wav"), CategoryFilters.OTHER_FILTER)
        assertEquals(listOf("c.ogg"), filtered.map { it.name })
    }

    @Test fun filtersFor_unknownCategory_returnsAllOnly() {
        assertEquals(listOf(CategoryFilters.ALL_FILTER), CategoryFilters.filtersFor("Неизвестно"))
    }

    @Test fun apply_other_forImages_excludesAllStandardImageExts() {
        val files = listOf(file("a.jpg"), file("b.png"), file("c.txt"))
        val filtered = CategoryFilters.apply(files, "Изображения", CategoryFilters.OTHER_FILTER)
        assertEquals(listOf("c.txt"), filtered.map { it.name })
    }

    @Test fun filtersFor_videos_containsMp4AndOther() {
        val chips = CategoryFilters.filtersFor("Видео")
        assertTrue(chips.contains("MP4"))
        assertTrue(chips.contains(CategoryFilters.OTHER_FILTER))
    }

    @Test fun filtersFor_archives_containsZipRar7zTar() {
        val chips = CategoryFilters.filtersFor("Архивы")
        assertTrue(chips.contains("ZIP"))
        assertTrue(chips.contains("RAR"))
        assertTrue(chips.contains("7Z"))
        assertTrue(chips.contains("TAR"))
        assertTrue(chips.contains(CategoryFilters.OTHER_FILTER))
    }

    @Test fun filterAll_forCustomCategory_returnsAll() {
        val cat = customCategory("mp3")
        val files = listOf(file("a.mp3"), file("b.txt"))
        assertEquals(files, CategoryFilters.apply(files, cat, CategoryFilters.ALL_FILTER))
    }

    @Test fun filtersFor_music_containsMp3AndOther() {
        val chips = CategoryFilters.filtersFor("Музыка")
        assertTrue(chips.contains("MP3"))
        assertTrue(chips.contains("FLAC"))
        assertTrue(chips.contains("WAV"))
        assertTrue(chips.contains("M4A"))
        assertTrue(chips.contains(CategoryFilters.OTHER_FILTER))
    }

    @Test fun filtersFor_documents_containsAllExpected() {
        val chips = CategoryFilters.filtersFor("Документы")
        assertEquals(
            listOf(CategoryFilters.ALL_FILTER, "DOC", "XLS", "PDF", "PPT", CategoryFilters.OTHER_FILTER),
            chips
        )
    }

    @Test fun apply_emptyList_returnsEmpty() {
        assertTrue(CategoryFilters.apply(emptyList(), "Документы", "DOC").isEmpty())
    }

    @Test fun customCategory_withUppercaseExtensions_normalizes() {
        val cat = customCategory("MP3", "WAV")
        val files = listOf(file("a.mp3"), file("b.wav"))
        assertEquals(2, CategoryFilters.apply(files, cat, CategoryFilters.ALL_FILTER).size)
        assertEquals(1, CategoryFilters.apply(files, cat, "MP3").size)
    }
}
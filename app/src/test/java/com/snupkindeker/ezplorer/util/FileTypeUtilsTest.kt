package com.snupkindeker.ezplorer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTypeUtilsTest {

    @Test fun extensionOf_simple() {
        assertEquals("mp3", FileTypeUtils.extensionOf("song.mp3"))
    }

    @Test fun extensionOf_uppercase() {
        assertEquals("txt", FileTypeUtils.extensionOf("FILE.TXT"))
    }

    @Test fun extensionOf_tarGz() {
        assertEquals("gz", FileTypeUtils.extensionOf("archive.tar.gz"))
    }

    @Test fun extensionOf_noExtension() {
        assertEquals("", FileTypeUtils.extensionOf("noext"))
    }

    @Test fun matchesExtensions_simple() {
        assertTrue(FileTypeUtils.matchesExtensions("song.mp3", setOf("mp3")))
    }

    @Test fun matchesExtensions_caseInsensitive() {
        assertTrue(FileTypeUtils.matchesExtensions("song.MP3", setOf("mp3")))
    }

    @Test fun matchesExtensions_tarGz_byTarGz() {
        assertTrue(FileTypeUtils.matchesExtensions("archive.tar.gz", setOf("tar.gz")))
    }

    @Test fun matchesExtensions_tarGz_byGz() {
        assertTrue(FileTypeUtils.matchesExtensions("archive.tar.gz", setOf("gz")))
    }

    @Test fun matchesExtensions_tarGz_byTarOnly_false() {
        assertFalse(FileTypeUtils.matchesExtensions("archive.tar.gz", setOf("tar")))
    }

    @Test fun matchesExtensions_tarXz_byTarXz() {
        assertTrue(FileTypeUtils.matchesExtensions("archive.tar.xz", setOf("tar.xz")))
    }

    @Test fun matchesExtensions_tarXz_byXz() {
        assertTrue(FileTypeUtils.matchesExtensions("archive.tar.xz", setOf("xz")))
    }

    @Test fun matchesExtensions_nonMatching() {
        assertFalse(FileTypeUtils.matchesExtensions("file.txt", setOf("mp3", "wav")))
    }

    @Test fun matchesExtensions_emptySet() {
        assertFalse(FileTypeUtils.matchesExtensions("file.txt", emptySet()))
    }

    @Test fun matchesExtensions_noExtension() {
        assertFalse(FileTypeUtils.matchesExtensions("noext", setOf("txt")))
    }

    @Test fun matchesExtensions_multiple() {
        assertTrue(FileTypeUtils.matchesExtensions("archive.7z", setOf("zip", "7z", "rar")))
    }
}
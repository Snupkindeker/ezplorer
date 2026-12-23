package com.snupkindeker.ezplorer.util

import com.snupkindeker.ezplorer.data.FileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveManagerTest {

    private fun file(name: String, isDir: Boolean = false) = FileItem(
        id = name,
        name = name,
        path = "/storage/emulated/0/$name",
        mimeType = null,
        size = 0,
        dateModified = 0,
        fileTypeLabel = "",
        isDirectory = isDir
    )

    @Test fun zip_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.zip")))
    }

    @Test fun rar_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.rar")))
    }

    @Test fun sevenZip_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.7z")))
    }

    @Test fun tar_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.tar")))
    }

    @Test fun tarGz_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.tar.gz")))
    }

    @Test fun tgz_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.tgz")))
    }

    @Test fun tarXz_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.tar.xz")))
    }

    @Test fun txz_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("a.txz")))
    }

    @Test fun txt_isNotArchive() {
        assertFalse(ArchiveManager.isArchive(file("a.txt")))
    }

    @Test fun directory_isNotArchive() {
        assertFalse(ArchiveManager.isArchive(file("folder", isDir = true)))
    }

    @Test fun uppercaseZip_isArchive() {
        assertTrue(ArchiveManager.isArchive(file("A.ZIP")))
    }

    @Test fun formatOf_zip() {
        assertEquals(CreateArchiveFormat.ZIP, ArchiveManager.formatOf("a.zip"))
    }

    @Test fun formatOf_uppercaseZip() {
        assertEquals(CreateArchiveFormat.ZIP, ArchiveManager.formatOf("A.ZIP"))
    }

    @Test fun formatOf_tarGz() {
        assertEquals(CreateArchiveFormat.TAR_GZ, ArchiveManager.formatOf("a.tar.gz"))
    }

    @Test fun formatOf_tarXz() {
        assertEquals(CreateArchiveFormat.TAR_XZ, ArchiveManager.formatOf("a.tar.xz"))
    }

    @Test fun formatOf_tar() {
        assertEquals(CreateArchiveFormat.TAR, ArchiveManager.formatOf("a.tar"))
    }

    @Test fun formatOf_sevenZip() {
        assertEquals(CreateArchiveFormat.SEVEN_ZIP, ArchiveManager.formatOf("a.7z"))
    }

    @Test fun formatOf_rar_returnsNull() {
        assertNull(ArchiveManager.formatOf("a.rar"))
    }

    @Test fun formatOf_txt_returnsNull() {
        assertNull(ArchiveManager.formatOf("a.txt"))
    }

    @Test fun formatOf_noExtension_returnsNull() {
        assertNull(ArchiveManager.formatOf("noext"))
    }

    @Test fun formatOf_emptyName_returnsNull() {
        assertNull(ArchiveManager.formatOf(""))
    }
}
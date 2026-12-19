package com.snupkindeker.ezplorer.util

import org.junit.Assert
import org.junit.Test

class FileTypeFormatterTest {

    @Test
    fun imageMimeType_returnsImageLabel() {
        Assert.assertEquals("Изображение JPG", FileTypeFormatter.format("image/jpeg", "photo.jpg"))
    }

    @Test
    fun audioMimeType_returnsAudioLabel() {
        Assert.assertEquals("Аудио MP3", FileTypeFormatter.format("audio/mpeg", "song.mp3"))
    }

    @Test
    fun archiveMimeType_returnsArchiveLabel() {
        Assert.assertEquals("Архив ZIP", FileTypeFormatter.format("application/zip", "backup.zip"))
    }

    @Test
    fun pdfMimeType_returnsPdfLabel() {
        Assert.assertEquals("Документ PDF", FileTypeFormatter.format("application/pdf", "doc.pdf"))
    }

    @Test
    fun apkMimeType_returnsApkLabel() {
        Assert.assertEquals(
            "Приложение APK", FileTypeFormatter.format(
                "application/vnd.android.package-archive", "app.apk"
            )
        )
    }

    @Test
    fun nullMimeType_fallsBackToExtension() {
        Assert.assertEquals("Текст TXT", FileTypeFormatter.format(null, "notes.txt"))
        Assert.assertEquals("Аудио MP3", FileTypeFormatter.format(null, "track.mp3"))
        Assert.assertEquals("Изображение PNG", FileTypeFormatter.format(null, "img.png"))
        Assert.assertEquals("Архив RAR", FileTypeFormatter.format(null, "data.rar"))
    }

    @Test
    fun unknownExtension_returnsGenericFileLabel() {
        Assert.assertEquals("Файл XYZ", FileTypeFormatter.format(null, "file.xyz"))
    }

    @Test
    fun noExtension_returnsFile() {
        Assert.assertEquals("Файл", FileTypeFormatter.format(null, "README"))
    }
}
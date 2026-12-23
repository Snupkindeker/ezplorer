package com.snupkindeker.ezplorer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FileTypeFormatterTest {

    @Test fun imageMimeType_returnsImageLabel() {
        assertEquals("Изображение JPG", FileTypeFormatter.format("image/jpeg", "photo.jpg"))
    }

    @Test fun imageMimeType_withoutExtension() {
        assertEquals("Изображение", FileTypeFormatter.format("image/png", "photo"))
    }

    @Test fun videoMimeType_returnsVideoLabel() {
        assertEquals("Видео MP4", FileTypeFormatter.format("video/mp4", "movie.mp4"))
    }

    @Test fun audioMimeType_returnsAudioLabel() {
        assertEquals("Аудио MP3", FileTypeFormatter.format("audio/mpeg", "song.mp3"))
    }

    @Test fun audioMimeType_withoutExtension() {
        assertEquals("Аудио", FileTypeFormatter.format("audio/mpeg", "song"))
    }

    @Test fun archiveMimeType_zip() {
        assertEquals("Архив ZIP", FileTypeFormatter.format("application/zip", "backup.zip"))
    }

    @Test fun archiveMimeType_rar() {
        assertEquals("Архив RAR", FileTypeFormatter.format("application/x-rar-compressed", "arch.rar"))
    }

    @Test fun archiveMimeType_7z() {
        assertEquals("Архив 7Z", FileTypeFormatter.format("application/x-7z-compressed", "arch.7z"))
    }

    @Test fun archiveMimeType_gzip() {
        assertEquals("Архив GZ", FileTypeFormatter.format("application/gzip", "arch.gz"))
    }

    @Test fun pdfMimeType_returnsPdfLabel() {
        assertEquals("Документ PDF", FileTypeFormatter.format("application/pdf", "doc.pdf"))
    }

    @Test fun pdfMimeType_evenWithoutExtension() {
        assertEquals("Документ PDF", FileTypeFormatter.format("application/pdf", "doc"))
    }

    @Test fun docxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        assertEquals("Документ DOCX", FileTypeFormatter.format(mime, "doc.docx"))
    }

    @Test fun xlsxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        assertEquals("Таблица XLSX", FileTypeFormatter.format(mime, "table.xlsx"))
    }

    @Test fun pptxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        assertEquals("Презентация PPTX", FileTypeFormatter.format(mime, "slides.pptx"))
    }

    @Test fun apkMimeType_returnsApkLabel() {
        assertEquals(
            "Приложение APK",
            FileTypeFormatter.format("application/vnd.android.package-archive", "app.apk")
        )
    }

    @Test fun textMimeType() {
        assertEquals("Текст TXT", FileTypeFormatter.format("text/plain", "notes.txt"))
    }

    @Test fun textMimeType_withoutExtension() {
        assertEquals("Текст", FileTypeFormatter.format("text/plain", "notes"))
    }

    @Test fun nullMimeType_fallsBackToExtension() {
        assertEquals("Текст TXT", FileTypeFormatter.format(null, "notes.txt"))
        assertEquals("Аудио MP3", FileTypeFormatter.format(null, "track.mp3"))
        assertEquals("Изображение PNG", FileTypeFormatter.format(null, "img.png"))
        assertEquals("Архив RAR", FileTypeFormatter.format(null, "data.rar"))
    }

    @Test fun nullMimeType_tarGz() {
        assertEquals("Архив GZ", FileTypeFormatter.format(null, "archive.tar.gz"))
    }

    @Test fun unknownExtension_returnsGenericFileLabel() {
        assertEquals("Файл XYZ", FileTypeFormatter.format(null, "file.xyz"))
    }

    @Test fun noExtension_returnsFile() {
        assertEquals("Файл", FileTypeFormatter.format(null, "README"))
    }

    @Test fun trailingDot_returnsFile() {
        assertEquals("Файл", FileTypeFormatter.format(null, "file."))
    }
}
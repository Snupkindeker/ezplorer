package com.snupkindeker.ezplorer.util

import com.snupkindeker.ezplorer.R
import org.junit.Assert.assertEquals
import org.junit.Test

private val provider = StringProvider { resId, args ->
    when (resId) {
        R.string.type_image -> "Изображение ${args[0]}"
        R.string.type_audio -> "Аудио ${args[0]}"
        R.string.type_archive -> "Архив ${args[0]}"
        R.string.type_document_pdf -> "Документ PDF"
        R.string.type_apk -> "Приложение APK"
        R.string.type_text -> "Текст ${args[0]}"
        R.string.type_file -> "Файл ${args[0]}"
        R.string.type_file_no_ext -> "Файл"
        else -> "Файл"
    }
}

class FileTypeFormatterTest {

    @Test fun imageMimeType_returnsImageLabel() {
        assertEquals("Изображение JPG", FileTypeFormatter.format("image/jpeg", "photo.jpg", provider))
    }

    @Test fun imageMimeType_withoutExtension() {
        assertEquals("Изображение", FileTypeFormatter.format("image/png", "photo", provider))
    }

    @Test fun videoMimeType_returnsVideoLabel() {
        assertEquals("Видео MP4", FileTypeFormatter.format("video/mp4", "movie.mp4", provider))
    }

    @Test fun audioMimeType_returnsAudioLabel() {
        assertEquals("Аудио MP3", FileTypeFormatter.format("audio/mpeg", "song.mp3", provider))
    }

    @Test fun audioMimeType_withoutExtension() {
        assertEquals("Аудио", FileTypeFormatter.format("audio/mpeg", "song", provider))
    }

    @Test fun archiveMimeType_zip() {
        assertEquals("Архив ZIP", FileTypeFormatter.format("application/zip", "backup.zip", provider))
    }

    @Test fun archiveMimeType_rar() {
        assertEquals("Архив RAR", FileTypeFormatter.format("application/x-rar-compressed", "arch.rar", provider))
    }

    @Test fun archiveMimeType_7z() {
        assertEquals("Архив 7Z", FileTypeFormatter.format("application/x-7z-compressed", "arch.7z", provider))
    }

    @Test fun archiveMimeType_gzip() {
        assertEquals("Архив GZ", FileTypeFormatter.format("application/gzip", "arch.gz", provider))
    }

    @Test fun pdfMimeType_returnsPdfLabel() {
        assertEquals("Документ PDF", FileTypeFormatter.format("application/pdf", "doc.pdf", provider))
    }

    @Test fun pdfMimeType_evenWithoutExtension() {
        assertEquals("Документ PDF", FileTypeFormatter.format("application/pdf", "doc", provider))
    }

    @Test fun docxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        assertEquals("Документ DOCX", FileTypeFormatter.format(mime, "doc.docx", provider))
    }

    @Test fun xlsxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        assertEquals("Таблица XLSX", FileTypeFormatter.format(mime, "table.xlsx", provider))
    }

    @Test fun pptxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        assertEquals("Презентация PPTX", FileTypeFormatter.format(mime, "slides.pptx", provider))
    }

    @Test fun apkMimeType_returnsApkLabel() {
        assertEquals(
            "Приложение APK",
            FileTypeFormatter.format("application/vnd.android.package-archive", "app.apk", provider)
        )
    }

    @Test fun textMimeType() {
        assertEquals("Текст TXT", FileTypeFormatter.format("text/plain", "notes.txt", provider))
    }

    @Test fun textMimeType_withoutExtension() {
        assertEquals("Текст", FileTypeFormatter.format("text/plain", "notes", provider))
    }

    @Test fun nullMimeType_fallsBackToExtension() {
        assertEquals("Текст TXT", FileTypeFormatter.format(null, "notes.txt", provider))
        assertEquals("Аудио MP3", FileTypeFormatter.format(null, "track.mp3", provider))
        assertEquals("Изображение PNG", FileTypeFormatter.format(null, "img.png", provider))
        assertEquals("Архив RAR", FileTypeFormatter.format(null, "data.rar", provider))
    }

    @Test fun nullMimeType_tarGz() {
        assertEquals("Архив GZ", FileTypeFormatter.format(null, "archive.tar.gz", provider))
    }

    @Test fun unknownExtension_returnsGenericFileLabel() {
        assertEquals("Файл XYZ", FileTypeFormatter.format(null, "file.xyz", provider))
    }

    @Test fun noExtension_returnsFile() {
        assertEquals("Файл", FileTypeFormatter.format(null, "README", provider))
    }

    @Test fun trailingDot_returnsFile() {
        assertEquals("Файл", FileTypeFormatter.format(null, "file.", provider))
    }
}
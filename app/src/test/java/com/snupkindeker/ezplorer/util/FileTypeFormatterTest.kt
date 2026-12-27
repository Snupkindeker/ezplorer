package com.snupkindeker.ezplorer.util

import com.snupkindeker.ezplorer.R
import org.junit.Assert.assertEquals
import org.junit.Test

class FileTypeFormatterTest {

    private val provider = StringProvider { resId, args ->
        when (resId) {
            R.string.type_image -> "Изображение ${args[0]}"
            R.string.type_image_no_ext -> "Изображение"
            R.string.type_video -> "Видео ${args[0]}"
            R.string.type_video_no_ext -> "Видео"
            R.string.type_audio -> "Аудио ${args[0]}"
            R.string.type_audio_no_ext -> "Аудио"
            R.string.type_document_pdf -> "Документ PDF"
            R.string.type_archive -> "Архив ${args[0]}"
            R.string.type_archive_no_ext -> "Архив"
            R.string.type_apk -> "Приложение APK"
            R.string.type_docx -> "Документ DOCX"
            R.string.type_xlsx -> "Таблица XLSX"
            R.string.type_pptx -> "Презентация PPTX"
            R.string.type_text -> "Текст ${args[0]}"
            R.string.type_text_no_ext -> "Текст"
            R.string.type_json -> "Документ JSON"
            R.string.type_file -> "Файл ${args[0]}"
            R.string.type_file_no_ext -> "Файл"
            else -> "Файл"
        }
    }

    private fun fmt(mime: String?, name: String): String =
        FileTypeFormatter.format(mime, name, provider)

    @Test fun imageMimeType_returnsImageLabel() {
        assertEquals("Изображение JPG", fmt("image/jpeg", "photo.jpg"))
    }

    @Test fun imageMimeType_withoutExtension() {
        assertEquals("Изображение", fmt("image/png", "photo"))
    }

    @Test fun videoMimeType_returnsVideoLabel() {
        assertEquals("Видео MP4", fmt("video/mp4", "movie.mp4"))
    }

    @Test fun audioMimeType_returnsAudioLabel() {
        assertEquals("Аудио MP3", fmt("audio/mpeg", "song.mp3"))
    }

    @Test fun audioMimeType_withoutExtension() {
        assertEquals("Аудио", fmt("audio/mpeg", "song"))
    }

    @Test fun archiveMimeType_zip() {
        assertEquals("Архив ZIP", fmt("application/zip", "backup.zip"))
    }

    @Test fun archiveMimeType_rar() {
        assertEquals("Архив RAR", fmt("application/x-rar-compressed", "arch.rar"))
    }

    @Test fun archiveMimeType_7z() {
        assertEquals("Архив 7Z", fmt("application/x-7z-compressed", "arch.7z"))
    }

    @Test fun archiveMimeType_gzip() {
        assertEquals("Архив GZ", fmt("application/gzip", "arch.gz"))
    }

    @Test fun pdfMimeType_returnsPdfLabel() {
        assertEquals("Документ PDF", fmt("application/pdf", "doc.pdf"))
    }

    @Test fun pdfMimeType_evenWithoutExtension() {
        assertEquals("Документ PDF", fmt("application/pdf", "doc"))
    }

    @Test fun docxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        assertEquals("Документ DOCX", fmt(mime, "doc.docx"))
    }

    @Test fun xlsxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        assertEquals("Таблица XLSX", fmt(mime, "table.xlsx"))
    }

    @Test fun pptxMimeType() {
        val mime = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        assertEquals("Презентация PPTX", fmt(mime, "slides.pptx"))
    }

    @Test fun apkMimeType_returnsApkLabel() {
        assertEquals(
            "Приложение APK",
            fmt("application/vnd.android.package-archive", "app.apk")
        )
    }

    @Test fun textMimeType() {
        assertEquals("Текст TXT", fmt("text/plain", "notes.txt"))
    }

    @Test fun textMimeType_withoutExtension() {
        assertEquals("Текст", fmt("text/plain", "notes"))
    }

    @Test fun nullMimeType_fallsBackToExtension() {
        assertEquals("Текст TXT", fmt(null, "notes.txt"))
        assertEquals("Аудио MP3", fmt(null, "track.mp3"))
        assertEquals("Изображение PNG", fmt(null, "img.png"))
        assertEquals("Архив RAR", fmt(null, "data.rar"))
    }

    @Test fun nullMimeType_tarGz() {
        assertEquals("Архив GZ", fmt(null, "archive.tar.gz"))
    }

    @Test fun unknownExtension_returnsGenericFileLabel() {
        assertEquals("Файл XYZ", fmt(null, "file.xyz"))
    }

    @Test fun noExtension_returnsFile() {
        assertEquals("Файл", fmt(null, "README"))
    }

    @Test fun trailingDot_returnsFile() {
        assertEquals("Файл", fmt(null, "file."))
    }
}
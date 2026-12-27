package com.snupkindeker.ezplorer.util

import android.content.Context
import com.github.junrar.Archive
import net.sf.sevenzipjbinding.*
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import com.snupkindeker.ezplorer.data.FileItem
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import com.snupkindeker.ezplorer.R
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.IArchiveOpenCallback
import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItem7z
import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.ISequentialOutStream
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream

sealed class ArchiveOpenResult {
    data class Success(val entries: List<ArchiveEntry>) : ArchiveOpenResult()
    data class PasswordRequired(val wrong: Boolean = false) : ArchiveOpenResult()
    data class Error(val message: String) : ArchiveOpenResult()
}

data class ArchiveEntry(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val encrypted: Boolean
)

enum class CreateArchiveFormat(val label: String, val extension: String) {
    ZIP("ZIP", "zip"),
    SEVEN_ZIP("7z", "7z"),
    TAR("TAR", "tar"),
    TAR_GZ("TAR.GZ", "tar.gz"),
    TAR_XZ("TAR.XZ", "tar.xz");
}

object ArchiveManager {

    private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "xz", "tgz", "txz")
    const val ERR_PASSWORD_REQUIRED = "PASSWORD_REQUIRED"

    fun isArchive(file: FileItem): Boolean {
        if (file.isDirectory) return false
        val lower = file.name.lowercase()
        if (lower.endsWith(".tar.gz") || lower.endsWith(".tar.xz") || lower.endsWith(".tar")) return true
        return lower.substringAfterLast('.', "") in archiveExtensions
    }

    fun formatOf(fileName: String): CreateArchiveFormat? {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".tar.gz") -> CreateArchiveFormat.TAR_GZ
            lower.endsWith(".tar.xz") -> CreateArchiveFormat.TAR_XZ
            lower.endsWith(".tar")    -> CreateArchiveFormat.TAR
            lower.endsWith(".zip")    -> CreateArchiveFormat.ZIP
            lower.endsWith(".7z")     -> CreateArchiveFormat.SEVEN_ZIP
            else -> null
        }
    }

    // ---------- ЧТЕНИЕ ----------

    suspend fun openArchive(
        context: Context,
        file: File,
        password: String? = null
    ): ArchiveOpenResult {
        val lower = file.name.lowercase()
        return when {
            lower.endsWith(".rar") -> openRar(context, file, password)
            lower.endsWith(".7z")  -> open7z(context, file, password)
            else -> openZipOrTar(context, file, password)
        }
    }

    private fun openZipOrTar(
        context: Context,
        file: File,
        password: String?
    ): ArchiveOpenResult {
        return try {
            val lower = file.name.lowercase()
            val entries = when {
                lower.endsWith(".zip") -> listZip(context, file, password)
                lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ->
                    listTar(file, gzip = true, xz = false)
                lower.endsWith(".tar.xz") || lower.endsWith(".txz") ->
                    listTar(file, gzip = false, xz = true)
                else -> listTar(file, gzip = false, xz = false)
            }
            ArchiveOpenResult.Success(entries)
        } catch (e: ZipException) {
            val msg = e.message.orEmpty()
            if (msg.contains("password", true) || msg.contains("encrypted", true)) {
                ArchiveOpenResult.PasswordRequired(wrong = password != null)
            } else {
                ArchiveOpenResult.Error(msg.ifEmpty { context.getString(R.string.archive_error_zip) })
            }
        } catch (e: Exception) {
            ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_open))
        }
    }

    private fun listZip(context: Context, file: File, password: String?): List<ArchiveEntry> {
        val zip = ZipFile(file)
        if (zip.isEncrypted && password != null) zip.setPassword(password.toCharArray())
        return zip.fileHeaders.map { h ->
            ArchiveEntry(h.fileName, h.isDirectory, h.uncompressedSize, h.isEncrypted)
        }
    }

    private fun listTar(file: File, gzip: Boolean, xz: Boolean): List<ArchiveEntry> {
        val raw = FileInputStream(file)
        val decompressed: InputStream = when {
            gzip -> GzipCompressorInputStream(raw)
            xz   -> XZCompressorInputStream(raw)
            else -> raw
        }
        val result = mutableListOf<ArchiveEntry>()
        TarArchiveInputStream(decompressed).use { tis ->
            var entry = tis.nextEntry
            while (entry != null) {
                result += ArchiveEntry(entry.name, entry.isDirectory, entry.size, false)
                entry = tis.nextEntry
            }
        }
        return result
    }

    private fun openRar(
        context: Context,
        file: File,
        password: String?
    ): ArchiveOpenResult {
        return try {
            val archive = Archive(file)
            if (password != null) archive.setPassword(password)
            val entries = archive.fileHeaders.map { h ->
                ArchiveEntry(h.fileName, h.isDirectory(), h.fullUnpackSize, h.isEncrypted())
            }
            archive.close()
            ArchiveOpenResult.Success(entries)
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("password", true) || msg.contains("encrypted", true)) {
                ArchiveOpenResult.PasswordRequired(wrong = password != null)
            } else {
                ArchiveOpenResult.Error(msg.ifEmpty { context.getString(R.string.archive_error_rar) })
            }
        }
    }

    private fun open7z(context: Context, file: File, password: String?): ArchiveOpenResult {
        val raf = RandomAccessFile(file, "r")
        val inStream = RandomAccessFileInStream(raf)
        var passwordWasRequested = false

        val openCallback = object : IArchiveOpenCallback, ICryptoGetTextPassword {
            override fun setTotal(files: Long?, bytes: Long?) {}
            override fun setCompleted(files: Long?, bytes: Long?) {}
            override fun cryptoGetTextPassword(): String? {
                passwordWasRequested = true
                return password
            }
        }

        return try {
            val archive = SevenZip.openInArchive(null, inStream, openCallback)
            val entries = (0 until archive.numberOfItems).map { i ->
                val item = archive.getSimpleInterface().getArchiveItem(i)
                ArchiveEntry(item.path ?: "", item.isFolder, item.size, item.isEncrypted())
            }
            archive.close()
            raf.close()
            ArchiveOpenResult.Success(entries)
        } catch (e: SevenZipException) {
            raf.close()
            if (passwordWasRequested) {
                ArchiveOpenResult.PasswordRequired(wrong = password != null)
            } else {
                ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_7z))
            }
        } catch (e: Exception) {
            raf.close()
            ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_7z))
        }
    }

    // ---------- ИЗВЛЕЧЕНИЕ ----------

    suspend fun extractArchive(
        context: Context,
        file: File,
        destination: File,
        password: String? = null
    ): Result<Unit> {
        return try {
            val lower = file.name.lowercase()
            when {
                lower.endsWith(".zip") -> extractZip(context, file, destination, password)
                lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ->
                    extractTar(file, destination, gzip = true, xz = false)
                lower.endsWith(".tar.xz") || lower.endsWith(".txz") ->
                    extractTar(file, destination, gzip = false, xz = true)
                lower.endsWith(".tar") ->
                    extractTar(file, destination, gzip = false, xz = false)
                lower.endsWith(".rar") -> extractRar(context, file, destination, password)
                lower.endsWith(".7z") -> extract7z(context, file, destination, password)
                else -> Result.failure(Exception(context.getString(R.string.archive_error_unsupported)))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_extract)))
        }
    }

    private fun extractZip(
        context: Context,
        file: File,
        dest: File,
        password: String?
    ): Result<Unit> {
        return try {
            val zip = ZipFile(file)
            if (zip.isEncrypted && password != null) {
                zip.setPassword(password.toCharArray())
            }
            zip.extractAll(dest.absolutePath)
            Result.success(Unit)
        } catch (e: ZipException) {
            val msg = e.message.orEmpty()
            if (msg.contains("password", true) || msg.contains("encrypted", true)) {
                Result.failure(Exception(ERR_PASSWORD_REQUIRED))
            } else {
                Result.failure(Exception(msg.ifEmpty { context.getString(R.string.archive_error_zip) }))
            }
        }
    }

    private fun extractTar(file: File, dest: File, gzip: Boolean, xz: Boolean): Result<Unit> {
        val raw = FileInputStream(file)
        val decompressed: InputStream = when {
            gzip -> GzipCompressorInputStream(raw)
            xz   -> XZCompressorInputStream(raw)
            else -> raw
        }
        TarArchiveInputStream(decompressed).use { tis ->
            var entry = tis.nextEntry
            while (entry != null) {
                val target = File(dest, entry.name)
                if (entry.isDirectory) target.mkdirs()
                else {
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { out -> tis.copyTo(out) }
                }
                entry = tis.nextEntry
            }
        }
        return Result.success(Unit)
    }

    private fun extractRar(context: Context, file: File, dest: File, password: String?): Result<Unit> {
        return try {
            val archive = Archive(file)
            if (password != null) archive.password = password
            archive.fileHeaders.forEach { h ->
                val target = File(dest, h.fileName)
                if (h.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { out ->
                        archive.extractFile(h, out)
                    }
                    if (target.length() == 0L && h.fullUnpackSize > 0) {
                        throw Exception(ERR_PASSWORD_REQUIRED)
                    }
                }
            }
            archive.close()
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (e is net.lingala.zip4j.exception.ZipException ||
                msg.contains("password", true) || msg.contains("encrypted", true)
            ) {
                Result.failure(Exception(ERR_PASSWORD_REQUIRED))
            } else {
                Result.failure(Exception(msg.ifEmpty { context.getString(R.string.archive_error_rar) }))
            }
        }
    }

    private fun extract7z(context: Context, file: File, dest: File, password: String?): Result<Unit> {
        val raf = RandomAccessFile(file, "r")
        val inStream = RandomAccessFileInStream(raf)
        val archive = SevenZip.openInArchive(null, inStream)

        var wrongPassword = false
        var dataError = false

        try {
            archive.extract(
                null,
                false,
                object : IArchiveExtractCallback, ICryptoGetTextPassword {
                    override fun setTotal(total: Long) {}
                    override fun setCompleted(complete: Long) {}
                    override fun prepareOperation(askMode: ExtractAskMode) {}
                    override fun cryptoGetTextPassword(): String? = password

                    override fun setOperationResult(result: ExtractOperationResult) {
                        if (result == ExtractOperationResult.WRONG_PASSWORD) {
                            wrongPassword = true
                        } else if (result == ExtractOperationResult.DATAERROR) {
                            dataError = true
                        }
                    }

                    override fun getStream(index: Int, mode: ExtractAskMode): ISequentialOutStream? {
                        if (mode != ExtractAskMode.EXTRACT) return null
                        val item = archive.getSimpleInterface().getArchiveItem(index)
                        val target = File(dest, item.path)
                        if (item.isFolder) {
                            target.mkdirs()
                            return null
                        }
                        target.parentFile?.mkdirs()
                        return object : ISequentialOutStream {
                            override fun write(data: ByteArray): Int {
                                target.appendBytes(data)
                                return data.size
                            }
                        }
                    }
                }
            )

            archive.close()
            raf.close()

            return when {
                wrongPassword -> Result.failure(Exception(ERR_PASSWORD_REQUIRED))
                dataError -> Result.failure(Exception(ERR_PASSWORD_REQUIRED)) // 7z без header encryption
                else -> Result.success(Unit)
            }
        } catch (e: SevenZipException) {
            archive.close()
            raf.close()
            val msg = e.message.orEmpty()
            return if (msg.contains("password", true) || msg.contains("encrypted", true)) {
                Result.failure(Exception(ERR_PASSWORD_REQUIRED))
            } else {
                Result.failure(Exception(msg.ifEmpty { context.getString(R.string.archive_error_7z) }))
            }
        }
    }

    // ---------- СОЗДАНИЕ ----------

    suspend fun createArchive(
        context: Context,
        sources: List<File>,
        destination: File,
        format: CreateArchiveFormat,
        password: String? = null
    ): Result<Unit> {
        return try {
            when (format) {
                CreateArchiveFormat.ZIP -> createZip(context, sources, destination, password)
                CreateArchiveFormat.SEVEN_ZIP -> create7z(context, sources, destination, password)
                CreateArchiveFormat.TAR -> createTar(sources, destination, gzip = false, xz = false)
                CreateArchiveFormat.TAR_GZ -> createTar(sources, destination, gzip = true, xz = false)
                CreateArchiveFormat.TAR_XZ -> createTar(sources, destination, gzip = false, xz = true)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_create)))
        }
    }

    private fun createZip(
        context: Context,
        sources: List<File>,
        dest: File,
        password: String?
    ): Result<Unit> {
        return try {
            val zip = if (password != null) ZipFile(dest, password.toCharArray()) else ZipFile(dest)
            val params = ZipParameters().apply {
                compressionMethod = CompressionMethod.DEFLATE
                if (password != null) {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                    var isEncryptCentralDirectory = true
                }
            }
            sources.forEach { f ->
                if (f.isDirectory) zip.addFolder(f, params) else zip.addFile(f, params)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_create)))
        }
    }

    private fun addToZip(out: ZipOutputStream, file: File, prefix: String) {
        val name = if (prefix.isEmpty()) file.name else "$prefix/${file.name}"
        if (file.isDirectory) {
            out.putNextEntry(ZipEntry("$name/"))
            out.closeEntry()
            file.listFiles()?.forEach { addToZip(out, it, name) }
        } else {
            out.putNextEntry(ZipEntry(name))
            FileInputStream(file).use { it.copyTo(out) }
            out.closeEntry()
        }
    }

    private fun create7z(
        context: Context,
        sources: List<File>,
        dest: File,
        password: String?
    ): Result<Unit> {
        return try {
            val raf = RandomAccessFile(dest, "rw")
            val outStream = RandomAccessFileOutStream(raf)
            val outArchive = SevenZip.openOutArchive7z()
            if (password != null) outArchive.setHeaderEncryption(true)
            outArchive.setSolid(true)

            outArchive.createArchive(
                outStream,
                sources.size,
                object : IOutCreateCallback<IOutItem7z>, ICryptoGetTextPassword {
                    override fun setTotal(total: Long) {}
                    override fun setCompleted(complete: Long) {}
                    override fun setOperationResult(ok: Boolean) {}
                    override fun cryptoGetTextPassword(): String? = password

                    override fun getItemInformation(
                        index: Int,
                        outItemFactory: OutItemFactory<IOutItem7z>
                    ): IOutItem7z {
                        val item = outItemFactory.createOutItem()
                        val file = sources[index]
                        item.setPropertyPath(file.name)
                        item.setPropertyIsDir(file.isDirectory)
                        return item
                    }

                    override fun getStream(index: Int): ISequentialInStream? {
                        val file = sources[index]
                        if (file.isDirectory) return null
                        return object : ISequentialInStream {
                            override fun read(data: ByteArray): Int =
                                FileInputStream(file).use { it.read(data) }

                            override fun close() {
                                TODO("Not yet implemented")
                            }
                        }
                    }
                }
            )
            outArchive.close()
            raf.close()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_create)))
        }
    }

    private fun createTar(sources: List<File>, dest: File, gzip: Boolean, xz: Boolean) {
        val fos = FileOutputStream(dest)
        val compressed: OutputStream = when {
            gzip -> GzipCompressorOutputStream(fos)
            xz   -> XZCompressorOutputStream(fos)
            else -> fos
        }
        TarArchiveOutputStream(compressed).use { tos ->
            sources.forEach { addToTar(tos, it, "") }
            tos.finish()
        }
    }

    private fun addToTar(out: TarArchiveOutputStream, file: File, prefix: String) {
        val name = if (prefix.isEmpty()) file.name else "$prefix/${file.name}"
        val entry = TarArchiveEntry(file, name)
        out.putArchiveEntry(entry)
        if (file.isFile) FileInputStream(file).use { it.copyTo(out) }
        out.closeArchiveEntry()
        if (file.isDirectory) {
            file.listFiles()?.forEach { addToTar(out, it, name) }
        }
    }
}
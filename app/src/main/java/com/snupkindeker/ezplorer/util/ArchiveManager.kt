package com.snupkindeker.ezplorer.util

import android.content.Context
import androidx.compose.ui.res.stringResource
import com.github.junrar.Archive
import net.sf.sevenzipjbinding.*
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import com.snupkindeker.ezplorer.data.FileItem
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.ISequentialOutStream
import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.IOutItem7z
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import com.snupkindeker.ezplorer.R
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import net.lingala.zip4j.model.enums.CompressionMethod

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

    suspend fun openArchive(context: Context, file: File, password: String? = null): ArchiveOpenResult {
        val lower = file.name.lowercase()
        return when {
            lower.endsWith(".rar") -> openRar(context, file, password)
            lower.endsWith(".7z")  -> open7z(context, file, password)
            else -> openZipOrTar(context, file, password)
        }
    }

    private fun openZipOrTar(context: Context, file: File, password: String?): ArchiveOpenResult {
        return try {
            val lower = file.name.lowercase()
            val entries = when {
                lower.endsWith(".zip") -> listZip(file, password)
                lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> listTar(file, gzip = true, xz = false)
                lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> listTar(file, gzip = false, xz = true)
                else -> listTar(file, gzip = false, xz = false)
            }
            ArchiveOpenResult.Success(entries)
        } catch (e: ZipException) {
            if (e.message?.contains("password", ignoreCase = true) == true ||
                e.message?.contains("encrypted", ignoreCase = true) == true
            ) {
                ArchiveOpenResult.PasswordRequired(wrong = password != null)
            } else {
                ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_zip))
            }
        } catch (e: Exception) {
            ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_open))
        }
    }

    private fun listZip(file: File, password: String?): List<ArchiveEntry> {
        val zipFile = ZipFile(file)
        if (zipFile.isEncrypted && password != null) {
            zipFile.setPassword(password.toCharArray())
        }
        return zipFile.fileHeaders.map { header ->
            ArchiveEntry(
                name = header.fileName,
                isDirectory = header.isDirectory,
                size = header.uncompressedSize,
                encrypted = header.isEncrypted
            )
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

    private fun openRar(context: Context, file: File, password: String?): ArchiveOpenResult {
        return try {
            val archive = Archive(file)
            val entries = archive.fileHeaders.map { header ->
                ArchiveEntry(
                    name = header.fileName,
                    isDirectory = header.isDirectory,
                    size = header.fullUnpackSize,
                    encrypted = header.isEncrypted
                )
            }
            archive.close()
            ArchiveOpenResult.Success(entries)
        } catch (e: Exception) {
            ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_rar))
        }
    }

    private fun open7z(context: Context, file: File, password: String?): ArchiveOpenResult {
        return try {
            val raf = RandomAccessFile(file, "r")
            val inStream = RandomAccessFileInStream(raf)
            val archive = SevenZip.openInArchive(null, inStream)
            val entries = (0 until archive.numberOfItems).map { i ->
                val item = archive.getSimpleInterface().getArchiveItem(i)
                ArchiveEntry(item.path ?: "", item.isFolder, item.size, item.isEncrypted)
            }
            archive.close()
            raf.close()
            ArchiveOpenResult.Success(entries)
        } catch (e: SevenZipException) {
            if (e.message?.contains("password", true) == true) {
                ArchiveOpenResult.PasswordRequired(wrong = password != null)
            } else {
                ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_7z))
            }
        } catch (e: Exception) {
            ArchiveOpenResult.Error(e.message ?: context.getString(R.string.archive_error_7z))
        }
    }

    // ---------- ИЗВЛЕЧЕНИЕ ----------

    suspend fun extractArchive(context: Context, file: File, destination: File, password: String? = null): Result<Unit> {
        return try {
            val lower = file.name.lowercase()
            when {
                lower.endsWith(".zip") -> extractZip(context, file, destination, password)
                lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> extractTar(file, destination, gzip = true, xz = false)
                lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> extractTar(file, destination, gzip = false, xz = true)
                lower.endsWith(".tar") -> extractTar(file, destination, gzip = false, xz = false)
                lower.endsWith(".rar") -> extractRar(file, destination, password)
                lower.endsWith(".7z") -> extract7z(file, destination, password)
                else -> Result.failure(Exception(context.getString(R.string.archive_error_unsupported)))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_extract)))
        }
    }

    private fun extractZip(context: Context, file: File, destination: File, password: String?): Result<Unit> {
        return try {
            val zipFile = ZipFile(file)
            if (zipFile.isEncrypted && password != null) {
                zipFile.setPassword(password.toCharArray())
            }
            zipFile.extractAll(destination.absolutePath)
            Result.success(Unit)
        } catch (e: ZipException) {
            if (e.message?.contains("password", ignoreCase = true) == true ||
                e.message?.contains("encrypted", ignoreCase = true) == true
            ) {
                Result.failure(Exception(context.getString(R.string.archive_error_password)))
            } else {
                Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_extract)))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: context.getString(R.string.archive_error_extract)))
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

    private fun extractRar(file: File, dest: File, password: String?): Result<Unit> {
        val archive = Archive(file)
        archive.fileHeaders.forEach { header ->
            val target = File(dest, header.fileName)
            if (header.isDirectory) target.mkdirs()
            else {
                target.parentFile?.mkdirs()
                FileOutputStream(target).use { out ->
                    archive.extractFile(header, out)
                }
            }
        }
        archive.close()
        return Result.success(Unit)
    }

    private fun extract7z(file: File, dest: File, password: String?): Result<Unit> {
        val raf = RandomAccessFile(file, "r")
        val inStream = RandomAccessFileInStream(raf)
        val archive = SevenZip.openInArchive(null, inStream)

        archive.extract(
            null,
            false,
            object : IArchiveExtractCallback {
                override fun setTotal(total: Long) {}
                override fun setCompleted(complete: Long) {}
                override fun prepareOperation(askMode: ExtractAskMode) {}
                override fun setOperationResult(operationResult: ExtractOperationResult) {}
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
        return Result.success(Unit)
    }

    // ---------- СОЗДАНИЕ ----------

    suspend fun createArchive(
        context: Context,
        sources: List<File>,
        destination: File,
        format: CreateArchiveFormat,
        password: String?
    ): Result<Unit> {
        return try {
            when (format) {
                CreateArchiveFormat.ZIP -> createZip(context, sources, destination, password)
                CreateArchiveFormat.SEVEN_ZIP -> create7z(sources, destination, password)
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
        destination: File,
        password: String?
    ): Result<Unit> {
        return try {
            val zipFile = if (password != null) {
                ZipFile(destination, password.toCharArray())
            } else {
                ZipFile(destination)
            }

            val params = ZipParameters().apply {
                compressionMethod = CompressionMethod.DEFLATE
                if (password != null) {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                }
            }

            sources.forEach { source ->
                if (source.isDirectory) {
                    zipFile.addFolder(source, params)
                } else {
                    zipFile.addFile(source, params)
                }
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

    private fun create7z(sources: List<File>, dest: File, password: String?) {
        val raf = RandomAccessFile(dest, "rw")
        val outStream = RandomAccessFileOutStream(raf)
        val outArchive = SevenZip.openOutArchive7z()
        password?.let { outArchive.setHeaderEncryption(true) }

        outArchive.createArchive(
            outStream,
            sources.size,
            object : IOutCreateCallback<IOutItem7z>, ICryptoGetTextPassword {
                override fun setTotal(total: Long) {}
                override fun setCompleted(complete: Long) {}
                override fun setOperationResult(operationResultOk: Boolean) {}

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

                override fun cryptoGetTextPassword(): String? = password
            }
        )
        outArchive.close()
        raf.close()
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
package com.snupkindeker.ezplorer.util

import android.content.Context
import android.util.Log
import com.github.junrar.Archive
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.IArchiveOpenCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItem7z
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.ISequentialOutStream
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.coroutines.coroutineContext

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

class ArchivePasswordRequiredException(val wrong: Boolean) : Exception(ArchiveManager.ERR_PASSWORD_REQUIRED)

enum class CreateArchiveFormat(val label: String, val extension: String) {
    ZIP("ZIP", "zip"),
    SEVEN_ZIP("7z", "7z"),
    TAR("TAR", "tar"),
    TAR_GZ("TAR.GZ", "tar.gz"),
    TAR_XZ("TAR.XZ", "tar.xz");
}

object ArchiveManager {

    private const val TAG = "ArchiveManager"
    const val ERR_PASSWORD_REQUIRED = "PASSWORD_REQUIRED"

    private val archiveExtensions = setOf(
        "zip", "rar", "7z", "tar", "gz", "xz", "bz2", "tgz", "txz", "tbz", "tbz2"
    )

    fun isArchive(file: FileItem): Boolean {
        if (file.isDirectory) return false
        val lower = file.name.lowercase(Locale.ROOT)
        if (lower.endsWith(".tar.gz") || lower.endsWith(".tar.xz") || lower.endsWith(".tar.bz2")) return true
        return lower.substringAfterLast('.', "") in archiveExtensions
    }

    fun formatOf(fileName: String): CreateArchiveFormat? {
        val lower = fileName.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> CreateArchiveFormat.TAR_GZ
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> CreateArchiveFormat.TAR_XZ
            lower.endsWith(".tar") -> CreateArchiveFormat.TAR
            lower.endsWith(".zip") -> CreateArchiveFormat.ZIP
            lower.endsWith(".7z") -> CreateArchiveFormat.SEVEN_ZIP
            else -> null
        }
    }

//    fun supportsEncryption(format: CreateArchiveFormat): Boolean =
//        format == CreateArchiveFormat.ZIP || format == CreateArchiveFormat.SEVEN_ZIP


    @Volatile
    private var nativeInitTried = false

    /** Идемпотентная best-effort инициализация 7-Zip-JBinding. Ошибка не фатальна: проверим при работе. */
    private fun ensureNativeLoaded() {
        if (nativeInitTried) return
        synchronized(this) {
            if (nativeInitTried) return
            val r = runCatching { SevenZip.initSevenZipFromPlatformJAR() }
            if (r.isFailure) {
                Log.w(TAG, "initSevenZipFromPlatformJAR() failed, пробуем System.loadLibrary", r.exceptionOrNull())
                runCatching { System.loadLibrary("7-Zip-JBinding") }
                    .onFailure { Log.e(TAG, "loadLibrary failed", it) }
            }
            nativeInitTried = true
        }
    }


    private enum class Kind { ZIP, RAR4, RAR5, SEVEN_Z, TAR, TAR_GZ, TAR_XZ, TAR_BZ2, GZ, XZ, BZ2, UNKNOWN }

    private class PasswordSignal(val wrong: Boolean) : Exception()
    private class UnsafePathException(val entry: String) : IOException(entry)
    private class CorruptedArchiveException(message: String) : IOException(message)
    private class DestInsideSourceException : IOException()

    private fun sig(read: Int, b: ByteArray, vararg magic: Int): Boolean {
        if (read < magic.size) return false
        for (i in magic.indices) if ((b[i].toInt() and 0xFF) != magic[i]) return false
        return true
    }

    private fun detectKind(file: File): Kind {
        val head = ByteArray(16)
        val n = FileInputStream(file).use { ins ->
            var total = 0
            while (total < head.size) {
                val r = ins.read(head, total, head.size - total)
                if (r <= 0) break
                total += r
            }
            total
        }
        val name = file.name.lowercase(Locale.ROOT)
        return when {
            sig(n, head, 0x50, 0x4B, 0x03, 0x04) ||
                    sig(n, head, 0x50, 0x4B, 0x05, 0x06) ||
                    sig(n, head, 0x50, 0x4B, 0x07, 0x08) -> Kind.ZIP

            sig(n, head, 0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) -> Kind.SEVEN_Z

            sig(n, head, 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) ->
                if (n >= 8 && head[6] == 0x01.toByte()) Kind.RAR5 else Kind.RAR4

            sig(n, head, 0x1F, 0x8B) -> refineCompressed(file, Kind.GZ, Kind.TAR_GZ, name)
            sig(n, head, 0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00) -> refineCompressed(file, Kind.XZ, Kind.TAR_XZ, name)
            sig(n, head, 0x42, 0x5A, 0x68) -> refineCompressed(file, Kind.BZ2, Kind.TAR_BZ2, name)

            name.endsWith(".tar") || looksLikeTarFile(file) -> Kind.TAR
            else -> Kind.UNKNOWN
        }
    }

    private fun refineCompressed(file: File, single: Kind, tar: Kind, name: String): Kind {
        if (name.endsWith(".tar.gz") || name.endsWith(".tgz") ||
            name.endsWith(".tar.xz") || name.endsWith(".txz") ||
            name.endsWith(".tar.bz2") || name.endsWith(".tbz2") || name.endsWith(".tbz")
        ) return tar
        return try {
            FileInputStream(file).use { raw ->
                decompress(raw, single).use { if (looksLikeTar(it)) tar else single }
            }
        } catch (_: Throwable) {
            single
        }
    }

    private fun looksLikeTarFile(file: File): Boolean =
        try { FileInputStream(file).use { looksLikeTar(it) } } catch (_: Throwable) { false }

    private fun looksLikeTar(input: InputStream): Boolean {
        val h = ByteArray(512)
        var read = 0
        while (read < h.size) {
            val r = input.read(h, read, h.size - read)
            if (r <= 0) break
            read += r
        }
        if (read < 512) return false
        return h[257] == 'u'.code.toByte() && h[258] == 's'.code.toByte() &&
                h[259] == 't'.code.toByte() && h[260] == 'a'.code.toByte() && h[261] == 'r'.code.toByte()
    }

    private fun decompress(raw: InputStream, kind: Kind): InputStream = when (kind) {
        Kind.GZ, Kind.TAR_GZ -> GzipCompressorInputStream.builder()
            .setInputStream(raw)
            .setDecompressConcatenated(true)
            .get()
        Kind.XZ, Kind.TAR_XZ -> XZCompressorInputStream.builder()
            .setInputStream(raw)
            .setDecompressConcatenated(true)
            .get()
        Kind.BZ2, Kind.TAR_BZ2 -> BZip2CompressorInputStream(raw, true)
        else -> raw
    }

    private fun singleEntryName(file: File): String {
        val stripped = file.name.substringBeforeLast('.', file.name)
        return stripped.ifBlank { file.name + ".out" }
    }

    private fun safeTarget(dest: File, name: String): File {
        val cleaned = name.replace('\\', '/').trimStart('/')
        if (cleaned.isBlank()) throw UnsafePathException(name)
        val root = dest.canonicalFile
        val target = File(root, cleaned).canonicalFile
        if (target.path != root.path && !target.path.startsWith(root.path + File.separator)) {
            throw UnsafePathException(name)
        }
        return target
    }

    private class CountingInputStream(src: InputStream) : FilterInputStream(src) {
        var count: Long = 0L
            private set

        override fun read(): Int = super.read().also { if (it >= 0) count++ }

        override fun read(b: ByteArray, off: Int, len: Int): Int =
            super.read(b, off, len).also { if (it > 0) count += it }
    }


    suspend fun openArchive(
        context: Context,
        file: File,
        password: String? = null
    ): ArchiveOpenResult = withContext(Dispatchers.IO) {
        try {
            val entries = when (val kind = detectKind(file)) {
                Kind.ZIP -> listZip(file, password)
                Kind.RAR4 -> listRar(file, password)
                Kind.RAR5, Kind.SEVEN_Z -> list7z(file, password)
                Kind.TAR, Kind.TAR_GZ, Kind.TAR_XZ, Kind.TAR_BZ2 -> listTar(file, kind)
                Kind.GZ, Kind.XZ, Kind.BZ2 ->
                    listOf(ArchiveEntry(singleEntryName(file), false, file.length(), false))
                Kind.UNKNOWN -> return@withContext ArchiveOpenResult.Error(
                    context.getString(R.string.archive_error_unsupported)
                )
            }
            ArchiveOpenResult.Success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PasswordSignal) {
            ArchiveOpenResult.PasswordRequired(e.wrong)
        } catch (t: Throwable) {
            Log.e(TAG, "open failed: ${file.name}", t)
            ArchiveOpenResult.Error(readableMessage(context, t, R.string.archive_error_open))
        }
    }

    private fun listZip(file: File, password: String?): List<ArchiveEntry> {
        val zip = ZipFile(file)
        if (password != null) zip.setPassword(password.toCharArray())
        val headers = try {
            zip.fileHeaders
        } catch (e: ZipException) {
            if (isZipPasswordError(e, true)) throw PasswordSignal(password != null) else throw e
        }
        if (password != null && headers.any { it.isEncrypted }) verifyZipPassword(zip, wrong = true)
        return headers.map { ArchiveEntry(it.fileName, it.isDirectory, it.uncompressedSize, it.isEncrypted) }
    }

    private fun verifyZipPassword(zip: ZipFile, wrong: Boolean) {
        val h = zip.fileHeaders.firstOrNull { it.isEncrypted && !it.isDirectory } ?: return
        try {
            zip.getInputStream(h).use { it.read() }
        } catch (e: ZipException) {
            if (isZipPasswordError(e, true)) throw PasswordSignal(wrong)
        } catch (_: IOException) {
        }
    }

    private fun listRar(file: File, password: String?): List<ArchiveEntry> {
        var archive: Archive? = null
        try {
            val ar = if (password != null) Archive(file, password) else Archive(file)
            archive = ar
            return ar.fileHeaders.map { h ->
                ArchiveEntry(h.fileName, h.isDirectory, h.fullUnpackSize, h.isEncrypted)
            }
        } catch (e: Exception) {
            if (isRarPasswordError(e, false)) throw PasswordSignal(password != null)
            throw e
        } finally {
            runCatching { archive?.close() }
        }
    }

    private fun listTar(file: File, kind: Kind): List<ArchiveEntry> {
        val result = ArrayList<ArchiveEntry>()
        FileInputStream(file).use { raw ->
            decompress(raw, kind).use { dec ->
                TarArchiveInputStream(dec).use { tis ->
                    var entry = tis.nextEntry
                    while (entry != null) {
                        result += ArchiveEntry(entry.name, entry.isDirectory, entry.size, false)
                        entry = tis.nextEntry
                    }
                }
            }
        }
        return result
    }

    private fun list7z(file: File, password: String?): List<ArchiveEntry> {
        ensureNativeLoaded()
        var asked = false
        val openCallback = object : IArchiveOpenCallback, ICryptoGetTextPassword {
            override fun setTotal(files: Long?, bytes: Long?) {}
            override fun setCompleted(files: Long?, bytes: Long?) {}
            override fun cryptoGetTextPassword(): String? {
                asked = true
                return password
            }
        }
        RandomAccessFile(file, "r").use { raf ->
            val archive = try {
                SevenZip.openInArchive(null, RandomAccessFileInStream(raf), openCallback)
            } catch (t: Throwable) {
                if (asked || isNativePasswordError(t)) throw PasswordSignal(password != null)
                throw t
            }
            try {
                val simple = archive.simpleInterface
                return (0 until archive.numberOfItems).map { i ->
                    val item = simple.getArchiveItem(i)
                    ArchiveEntry(
                        item.path ?: "",
                        item.isFolder,
                        item.size ?: 0L,
                        runCatching { item.isEncrypted() }.getOrDefault(false)
                    )
                }
            } finally {
                runCatching { archive.close() }
            }
        }
    }

    suspend fun extractArchive(
        context: Context,
        file: File,
        destination: File,
        password: String? = null,
        onProgress: ((Float) -> Unit)? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            destination.mkdirs()
            if (!destination.isDirectory || !destination.canWrite()) {
                throw IOException(context.getString(R.string.archive_error_dest_not_writable))
            }
            when (val kind = detectKind(file)) {
                Kind.ZIP -> extractZip(file, destination, password)
                Kind.RAR4 -> extractRar(file, destination, password, onProgress)
                Kind.RAR5, Kind.SEVEN_Z -> extract7z(context, file, destination, password, onProgress)
                Kind.TAR, Kind.TAR_GZ, Kind.TAR_XZ, Kind.TAR_BZ2 ->
                    extractTar(file, destination, kind, onProgress)
                Kind.GZ, Kind.XZ, Kind.BZ2 -> extractSingle(file, destination, kind)
                Kind.UNKNOWN -> throw IOException(context.getString(R.string.archive_error_unsupported))
            }
            onProgress?.invoke(1f)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PasswordSignal) {
            Result.failure(ArchivePasswordRequiredException(e.wrong))
        } catch (t: Throwable) {
            Log.e(TAG, "extract failed: ${file.name}", t)
            Result.failure(Exception(readableMessage(context, t, R.string.archive_error_extract), t))
        }
    }

    private fun extractZip(file: File, dest: File, password: String?) {
        val zip = ZipFile(file)
        if (password != null) zip.setPassword(password.toCharArray())
        val encrypted = try {
            zip.isEncrypted
        } catch (e: ZipException) {
            if (isZipPasswordError(e, true)) throw PasswordSignal(password != null) else throw e
        }
        try {
            if (encrypted && password == null) throw PasswordSignal(false)
            if (encrypted) verifyZipPassword(zip, wrong = true)
            zip.extractAll(dest.absolutePath)
        } catch (e: ZipException) {
            if (isZipPasswordError(e, encrypted)) throw PasswordSignal(password != null)
            throw e
        }
    }

    private suspend fun extractTar(file: File, dest: File, kind: Kind, onProgress: ((Float) -> Unit)?) {
        val total = file.length().coerceAtLeast(1L)
        withContext(Dispatchers.IO) {
            FileInputStream(file).use { raw ->
                val counting = CountingInputStream(raw)
                decompress(counting, kind).use { dec ->
                    TarArchiveInputStream(dec).use { tis ->
                        var entry = tis.nextEntry
                        while (entry != null) {
                            currentCoroutineContext().ensureActive()
                            val target = safeTarget(dest, entry.name)
                            when {
                                entry.isDirectory -> target.mkdirs()
                                entry.isSymbolicLink || entry.isLink -> Unit
                                else -> {
                                    target.parentFile?.mkdirs()
                                    FileOutputStream(target).use { out -> tis.copyTo(out) }
                                }
                            }
                            onProgress?.invoke((counting.count.toFloat() / total).coerceIn(0f, 1f))
                            entry = tis.nextEntry
                        }
                    }
                }
            }
        }
    }

    private fun extractSingle(file: File, dest: File, kind: Kind) {
        val target = safeTarget(dest, singleEntryName(file))
        target.parentFile?.mkdirs()
        FileInputStream(file).use { raw ->
            decompress(raw, kind).use { dec ->
                FileOutputStream(target).use { out -> dec.copyTo(out) }
            }
        }
    }

    private suspend fun extractRar(
        file: File,
        dest: File,
        password: String?,
        onProgress: ((Float) -> Unit)?
    ) {
        var archive: Archive? = null
        var hasEncrypted = false
        try {
            val ar = if (password != null) Archive(file, password) else Archive(file)
            archive = ar
            val headers = ar.fileHeaders.toList()
            hasEncrypted = headers.any { it.isEncrypted }

            headers.filter { it.isDirectory }.forEach { safeTarget(dest, it.fileName).mkdirs() }

            val files = headers.filter { !it.isDirectory }
            val total = files.sumOf { it.fullUnpackSize }.coerceAtLeast(1L)
            var done = 0L

            files.forEach { h ->
                currentCoroutineContext().ensureActive()
                val target = safeTarget(dest, h.fileName)
                target.parentFile?.mkdirs()
                var ok = false
                try {
                    FileOutputStream(target).use { out -> ar.extractFile(h, out) }
                    ok = true
                } finally {
                    if (!ok) runCatching { target.delete() }
                }
                if (h.isEncrypted && h.fullUnpackSize > 0 && target.length() == 0L) {
                    throw PasswordSignal(password != null)
                }
                done += h.fullUnpackSize
                onProgress?.invoke((done.toFloat() / total).coerceIn(0f, 1f))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PasswordSignal) {
            throw e
        } catch (e: Exception) {
            if (isRarPasswordError(e, hasEncrypted)) throw PasswordSignal(password != null)
            throw e
        } finally {
            runCatching { archive?.close() }
        }
    }

    private fun extract7z(
        context: Context,
        file: File,
        dest: File,
        password: String?,
        onProgress: ((Float) -> Unit)?
    ) {
        ensureNativeLoaded()
        var asked = false
        var wrongPassword = false
        var otherError = false
        var total = 0L
        val opened = ArrayList<RandomAccessFile>()

        try {
            RandomAccessFile(file, "r").use { raf ->
                val archive = SevenZip.openInArchive(
                    null,
                    RandomAccessFileInStream(raf),
                    object : IArchiveOpenCallback, ICryptoGetTextPassword {
                        override fun setTotal(files: Long?, bytes: Long?) {}
                        override fun setCompleted(files: Long?, bytes: Long?) {}
                        override fun cryptoGetTextPassword(): String? {
                            asked = true
                            return password
                        }
                    }
                )
                try {
                    val simple = archive.simpleInterface
                    val hasEncrypted = (0 until archive.numberOfItems).any {
                        runCatching { simple.getArchiveItem(it).isEncrypted() }.getOrDefault(false)
                    }

                    archive.extract(null, false, object : IArchiveExtractCallback, ICryptoGetTextPassword {
                        override fun setTotal(t: Long) { total = t }
                        override fun setCompleted(complete: Long) {
                            if (total > 0) onProgress?.invoke((complete.toFloat() / total).coerceIn(0f, 1f))
                        }
                        override fun prepareOperation(askMode: ExtractAskMode) {}
                        override fun cryptoGetTextPassword(): String? {
                            asked = true
                            return password
                        }

                        override fun setOperationResult(result: ExtractOperationResult) {
                            when (result) {
                                ExtractOperationResult.OK -> Unit
                                ExtractOperationResult.WRONG_PASSWORD -> wrongPassword = true
                                else -> otherError = true
                            }
                        }

                        override fun getStream(index: Int, mode: ExtractAskMode): ISequentialOutStream? {
                            if (mode != ExtractAskMode.EXTRACT) return null
                            val item = simple.getArchiveItem(index)
                            val name = item.path
                            if (name.isNullOrBlank()) return null
                            val target = safeTarget(dest, name)
                            if (item.isFolder) {
                                target.mkdirs()
                                return null
                            }
                            target.parentFile?.mkdirs()
                            val out = RandomAccessFile(target, "rw").apply { setLength(0) }
                            opened += out
                            return RandomAccessFileOutStream(out)
                        }
                    })

                    when {
                        wrongPassword || (otherError && hasEncrypted) -> throw PasswordSignal(password != null)
                        otherError -> throw CorruptedArchiveException(
                            context.getString(R.string.archive_error_corrupted)
                        )
                    }
                } finally {
                    opened.forEach { runCatching { it.close() } }
                    opened.clear()
                    runCatching { archive.close() }
                }
            }
        } catch (e: PasswordSignal) {
            throw e
        } catch (t: Throwable) {
            if (asked || isNativePasswordError(t)) throw PasswordSignal(password != null)
            throw t
        } finally {
            opened.forEach { runCatching { it.close() } }
        }
    }


    suspend fun createArchive(
        context: Context,
        sources: List<File>,
        destination: File,
        format: CreateArchiveFormat,
        password: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(sources.isNotEmpty()) { context.getString(R.string.archive_error_create) }
            when (format) {
                CreateArchiveFormat.ZIP -> createZip(context, sources, destination, password)
                CreateArchiveFormat.SEVEN_ZIP -> create7z(context, sources, destination, password)
                CreateArchiveFormat.TAR -> createTar(context, sources, destination, gzip = false, xz = false)
                CreateArchiveFormat.TAR_GZ -> createTar(context, sources, destination, gzip = true, xz = false)
                CreateArchiveFormat.TAR_XZ -> createTar(context, sources, destination, gzip = false, xz = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e(TAG, "create failed: ${destination.name}", t)
            runCatching { if (destination.exists()) destination.delete() }
            Result.failure(Exception(readableMessage(context, t, R.string.archive_error_create), t))
        }
    }

    private fun prepareDestination(context: Context, dest: File, sources: List<File>) {
        val d = dest.canonicalFile
        sources.forEach { s ->
            val sc = s.canonicalFile
            if (d.path == sc.path || d.path.startsWith(sc.path + File.separator)) {
                throw DestInsideSourceException()
            }
        }
        d.parentFile?.mkdirs()
        if (d.exists() && !d.delete()) {
            throw IOException(context.getString(R.string.archive_error_dest_not_writable))
        }
    }

    private fun zipParams(password: String?) = ZipParameters().apply {
        compressionMethod = CompressionMethod.DEFLATE
        if (password != null) {
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            // isEncryptCentralDirectory = true
        }
    }

    private fun createZip(context: Context, sources: List<File>, dest: File, password: String?) {
        prepareDestination(context, dest, sources)
        val zip = if (password != null) ZipFile(dest, password.toCharArray()) else ZipFile(dest)
        sources.forEach { f ->
            val params = zipParams(password) // отдельный экземпляр: zip4j мутирует параметры
            if (f.isDirectory) zip.addFolder(f, params) else zip.addFile(f, params)
        }
    }

    private data class SourceEntry(val file: File, val path: String)

    private fun flatten(sources: List<File>): List<SourceEntry> {
        val out = ArrayList<SourceEntry>()
        fun walk(f: File, prefix: String) {
            val path = if (prefix.isEmpty()) f.name else "$prefix/${f.name}"
            out += SourceEntry(f, path)
            if (f.isDirectory) {
                f.listFiles()?.sortedBy { it.name.lowercase(Locale.ROOT) }?.forEach { walk(it, path) }
            }
        }
        sources.forEach { walk(it, "") }
        return out
    }

    private fun create7z(context: Context, sources: List<File>, dest: File, password: String?) {
        ensureNativeLoaded()
        prepareDestination(context, dest, sources)
        val items = flatten(sources)

        RandomAccessFile(dest, "rw").use { raf ->
            raf.setLength(0)
            val outArchive = SevenZip.openOutArchive7z()
            try {
                outArchive.setSolid(true)
                if (password != null) outArchive.setHeaderEncryption(true)
                outArchive.createArchive(
                    RandomAccessFileOutStream(raf),
                    items.size,
                    object : IOutCreateCallback<IOutItem7z>, ICryptoGetTextPassword {
                        override fun setTotal(total: Long) {}
                        override fun setCompleted(complete: Long) {}
                        override fun setOperationResult(ok: Boolean) {
                            if (!ok) throw SevenZipException(context.getString(R.string.archive_error_create))
                        }
                        override fun cryptoGetTextPassword(): String? = password

                        override fun getItemInformation(
                            index: Int,
                            outItemFactory: OutItemFactory<IOutItem7z>
                        ): IOutItem7z {
                            val src = items[index]
                            return outItemFactory.createOutItem().apply {
                                setPropertyPath(src.path)
                                setPropertyIsDir(src.file.isDirectory)
                                if (!src.file.isDirectory) dataSize = src.file.length()
                            }
                        }

                        override fun getStream(index: Int): ISequentialInStream? {
                            val src = items[index]
                            if (src.file.isDirectory) return null
                            return RandomAccessFileInStream(RandomAccessFile(src.file, "r"))
                        }
                    }
                )
            } finally {
                runCatching { outArchive.close() }
            }
        }
    }

    private fun createTar(context: Context, sources: List<File>, dest: File, gzip: Boolean, xz: Boolean) {
        prepareDestination(context, dest, sources)
        FileOutputStream(dest).use { fos ->
            val compressed: OutputStream = when {
                gzip -> GzipCompressorOutputStream(fos)
                xz -> XZCompressorOutputStream(fos)
                else -> fos
            }
            TarArchiveOutputStream(compressed).use { tos ->
                tos.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                tos.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX)
                sources.forEach { addToTar(tos, it, "") }
                tos.finish()
            }
        }
    }

    private fun addToTar(out: TarArchiveOutputStream, file: File, prefix: String) {
        if (!file.canRead()) return
        val name = if (prefix.isEmpty()) file.name else "$prefix/${file.name}"
        out.putArchiveEntry(TarArchiveEntry(file, name))
        if (file.isFile) FileInputStream(file).use { it.copyTo(out) }
        out.closeArchiveEntry()
        if (file.isDirectory) {
            file.listFiles()?.sortedBy { it.name.lowercase(Locale.ROOT) }?.forEach { addToTar(out, it, name) }
        }
    }

    private fun isZipPasswordError(e: ZipException, encrypted: Boolean): Boolean {
        val type = e.type?.name.orEmpty()
        if (type == "WRONG_PASSWORD") return true
        if (encrypted && type == "CHECKSUM_MISMATCH") return true
        val m = e.message.orEmpty().lowercase(Locale.ROOT)
        if (m.contains("password")) return true
        return encrypted && (m.contains("crc") || m.contains("mac") || m.contains("checksum"))
    }

    private fun isRarPasswordError(e: Throwable, encrypted: Boolean): Boolean {
        val cls = e::class.java.simpleName.lowercase(Locale.ROOT)
        val m = e.message.orEmpty().lowercase(Locale.ROOT)
        if (cls.contains("encrypted") || cls.contains("password")) return true
        if (m.contains("password") || m.contains("encrypted")) return true
        return encrypted && (cls.contains("crc") || cls.contains("checksum") ||
                m.contains("crc") || m.contains("checksum"))
    }

    private fun isNativePasswordError(t: Throwable): Boolean {
        val m = t.message.orEmpty().lowercase(Locale.ROOT)
        return m.contains("password") || m.contains("encrypted")
    }

    private fun readableMessage(context: Context, t: Throwable, fallbackRes: Int): String {
        val cls = t::class.java.simpleName
        val msg = t.message.orEmpty()
        return when {
            t is CorruptedArchiveException -> msg.ifBlank { context.getString(R.string.archive_error_corrupted) }
            t is UnsafePathException -> context.getString(R.string.archive_error_unsafe_path, t.entry)
            t is DestInsideSourceException -> context.getString(R.string.archive_error_dest_inside_source)
            t is UnsatisfiedLinkError || cls.contains("NativeInitialization") ->
                context.getString(R.string.archive_error_native)
            msg.contains("EACCES", true) || msg.contains("permission denied", true) ||
                    (t is FileNotFoundException && msg.contains("open failed", true)) ->
                context.getString(R.string.archive_error_dest_not_writable)
            msg.isNotBlank() -> msg
            else -> context.getString(fallbackRes)
        }
    }
}
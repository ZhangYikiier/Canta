package io.github.samolego.canta.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * [AppBlobStorage] backed by a single file, on JVM targets (Android, desktop).
 * Writes go to a temporary file that is then atomically moved over the
 * target, so a crash mid-write never leaves a truncated file behind.
 *
 * When [compress] is true, writes are GZIP-compressed transparently while
 * reads auto-detect the GZIP header so legacy uncompressed files still load.
 */
class FileAppStorage(
    private val file: File,
    private val compress: Boolean = false,
) : AppBlobStorage {

    override fun read(): ByteArray? {
        if (!file.exists()) return null
        val raw = file.readBytes()
        return if (raw.size >= 2 && raw[0] == GZIP_MAGIC_0 && raw[1] == GZIP_MAGIC_1) {
            GZIPInputStream(ByteArrayInputStream(raw)).use { it.readBytes() }
        } else {
            raw
        }
    }

    override suspend fun write(content: ByteArray) {
        withContext(Dispatchers.IO) {
            val payload = if (compress) {
                ByteArrayOutputStream().use { baos ->
                    GZIPOutputStream(baos).use { it.write(content) }
                    baos.toByteArray()
                }
            } else {
                content
            }
            // The temp file must be on the same filesystem for the atomic move.
            val directory = checkNotNull(file.absoluteFile.parentFile) { "$file has no parent directory" }
                .apply { mkdirs() }
            // A fresh temp file per write, so concurrent writers never share one.
            val tmp = File.createTempFile(file.name, ".tmp", directory)
            try {
                tmp.writeBytes(payload)
                try {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                if (tmp.exists()) {
                    tmp.delete()
                }
            }
        }
    }

    private companion object {
        const val GZIP_MAGIC_0: Byte = 0x1F.toByte()
        const val GZIP_MAGIC_1: Byte = 0x8B.toByte()
    }
}

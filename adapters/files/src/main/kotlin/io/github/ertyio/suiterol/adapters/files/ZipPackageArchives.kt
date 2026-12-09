// SPDX-License-Identifier: AGPL-3.0-or-later
// Offsets and masks of the ZIP format; I/O failures become the port's own errors, so they are not rethrown as such.
@file:Suppress("MagicNumber", "SwallowedException", "ReturnCount", "NestedBlockDepth")

package io.github.ertyio.suiterol.adapters.files

import io.github.ertyio.suiterol.features.portability.application.BuiltPackage
import io.github.ertyio.suiterol.features.portability.application.DamagedPackage
import io.github.ertyio.suiterol.features.portability.application.EntryTooLarge
import io.github.ertyio.suiterol.features.portability.application.PackageArchives
import io.github.ertyio.suiterol.features.portability.application.PackageBuilder
import io.github.ertyio.suiterol.features.portability.application.PackageEntry
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.features.portability.application.PackageOutput
import io.github.ertyio.suiterol.features.portability.application.PackageTooLarge
import io.github.ertyio.suiterol.features.portability.application.ReceivedPackage
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * [PackageArchives] over `java.util.zip` (spec 013 plan 2.4). A received package is copied to a temporary file under
 * [tempFolder] and read entry by entry from it; nothing is ever extracted to disk (NFR-003). A package is written to a
 * temporary file too, with every entry given the same fixed time so that equal contents give equal bytes (FR-011).
 */
class ZipPackageArchives(
    private val tempFolder: Path,
) : PackageArchives {
    init {
        // Nothing of an earlier run survives a restart (spec 013 plan 2.7, NFR-003).
        if (Files.isDirectory(tempFolder)) {
            Files.walk(tempFolder).use { paths ->
                paths.sorted(Comparator.reverseOrder()).filter { it != tempFolder }.forEach { Files.deleteIfExists(it) }
            }
        }
        Files.createDirectories(tempFolder)
    }

    override fun receive(
        input: PackageInput,
        limit: Long,
    ): ReceivedPackage {
        Files.createDirectories(tempFolder)
        val file = Files.createTempFile(tempFolder, "import-", ".zip")
        try {
            Files.newOutputStream(file).use { out ->
                val buffer = ByteArray(BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > limit) throw PackageTooLarge(limit)
                    out.write(buffer, 0, read)
                }
            }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Throwable,
        ) {
            // Any failure of the upload (too large, the client gone, a bug) leaves no temporary file (NFR-003).
            Files.deleteIfExists(file)
            throw e
        }
        return ZipReceivedPackage(file)
    }

    override fun newPackage(): PackageBuilder {
        Files.createDirectories(tempFolder)
        return ZipPackageBuilder(Files.createTempFile(tempFolder, "export-", ".zip"))
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

private const val MAX_ENTRIES = 20_000
private const val MAX_UNCOMPRESSED = 2L * 1024 * 1024 * 1024
private const val MAX_TEXT = 10L * 1024 * 1024
private const val BYTE_ORDER_MARK = '\uFEFF'
private const val DAMAGED = "El fichero no es un .zip válido o está dañado"

private class ZipReceivedPackage(
    private val file: Path,
) : ReceivedPackage {
    private var zip: ZipFile? = null

    private fun open(): ZipFile =
        zip ?: try {
            ZipFile(file.toFile()).also { zip = it }
        } catch (e: IOException) {
            throw DamagedPackage(DAMAGED)
        }

    override fun entries(): List<PackageEntry> {
        val archive = open()
        val links = symbolicLinks(file)
        val result = ArrayList<PackageEntry>()
        var declared = 0L
        try {
            for (entry in archive.entries()) {
                if (result.size >= MAX_ENTRIES) throw DamagedPackage("El paquete tiene más de $MAX_ENTRIES ficheros")
                declared += maxOf(entry.size, 0L)
                if (declared > MAX_UNCOMPRESSED) throw DamagedPackage("El paquete ocupa más de 2 GB descomprimido")
                result +=
                    PackageEntry(entry.name, entry.isDirectory, entry.size, isUnsafe(entry.name) || entry.name in links)
            }
        } catch (e: IOException) {
            throw DamagedPackage(DAMAGED)
        } catch (e: IllegalArgumentException) {
            throw DamagedPackage(DAMAGED)
        }
        return result
    }

    override fun text(path: String): String {
        val bytes = read(path, MAX_TEXT)
        if (bytes.size > MAX_TEXT) throw EntryTooLarge(path, MAX_TEXT)
        val decoder =
            Charsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes)).toString().removePrefix(BYTE_ORDER_MARK.toString())
        } catch (e: CharacterCodingException) {
            throw DamagedPackage("«$path» no está escrito en UTF-8")
        }
    }

    override fun bytes(
        path: String,
        limit: Long,
    ): ByteArray = read(path, limit)

    /** At most `limit + 1` bytes of the entry, so the caller can tell it is too big without reading all of it. */
    private fun read(
        path: String,
        limit: Long,
    ): ByteArray {
        val archive = open()
        val entry = archive.getEntry(path) ?: throw DamagedPackage("No se encuentra «$path» en el paquete")
        try {
            archive.getInputStream(entry).use { stream ->
                return stream.readNBytes((limit + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            }
        } catch (e: IOException) {
            throw DamagedPackage("«$path» está dañado dentro del paquete")
        }
    }

    override fun close() {
        try {
            zip?.close()
        } finally {
            Files.deleteIfExists(file)
        }
    }
}

/** Whether [name] could write outside a folder: `..`, absolute paths, drive letters, backslashes, NUL. */
private fun isUnsafe(name: String): Boolean =
    name.isEmpty() ||
        name.startsWith("/") ||
        '\\' in name ||
        '\u0000' in name ||
        (name.length >= 2 && name[1] == ':' && name[0].isLetter()) ||
        name.split('/').any { it == ".." }

private const val EOCD_SIGNATURE = 0x06054b50
private const val CENTRAL_SIGNATURE = 0x02014b50
private const val EOCD_SIZE = 22
private const val MAX_COMMENT = 65_535
private const val CENTRAL_HEADER_SIZE = 46
private const val UNIX_HOST = 3
private const val SYMLINK_TYPE = 0xA000
private const val TYPE_MASK = 0xF000

/**
 * The names of the entries the central directory marks as symbolic links (Unix mode in the external attributes).
 * Anything unreadable gives an empty set: the zip reader then rejects the file if it is really damaged.
 */
private fun symbolicLinks(file: Path): Set<String> =
    try {
        FileChannel.open(file, StandardOpenOption.READ).use { channel -> centralDirectory(channel) }
    } catch (e: IOException) {
        emptySet()
    }

private fun centralDirectory(channel: FileChannel): Set<String> {
    val size = channel.size()
    val tail =
        ByteBuffer
            .allocate(
                minOf(size, (EOCD_SIZE + MAX_COMMENT).toLong()).toInt(),
            ).order(ByteOrder.LITTLE_ENDIAN)
    channel.read(tail, size - tail.capacity())
    val eocd =
        (tail.capacity() - EOCD_SIZE downTo 0).firstOrNull { tail.getInt(it) == EOCD_SIGNATURE } ?: return emptySet()
    val count = tail.getShort(eocd + 10).toInt() and 0xFFFF
    val length = tail.getInt(eocd + 12).toLong() and 0xFFFFFFFFL
    val offset = tail.getInt(eocd + 16).toLong() and 0xFFFFFFFFL
    if (length > MAX_DIRECTORY || offset + length > size) return emptySet()
    val directory = ByteBuffer.allocate(length.toInt()).order(ByteOrder.LITTLE_ENDIAN)
    channel.read(directory, offset)
    return links(directory, count)
}

private const val MAX_DIRECTORY = 16L * 1024 * 1024

private fun links(
    directory: ByteBuffer,
    count: Int,
): Set<String> {
    val result = HashSet<String>()
    var position = 0
    repeat(count) {
        if (position + CENTRAL_HEADER_SIZE > directory.capacity() ||
            directory.getInt(position) != CENTRAL_SIGNATURE
        ) {
            return result
        }
        val host = directory.get(position + 5).toInt() and 0xFF
        val attributes = directory.getInt(position + 38)
        val nameLength = directory.getShort(position + 28).toInt() and 0xFFFF
        val extraLength = directory.getShort(position + 30).toInt() and 0xFFFF
        val commentLength = directory.getShort(position + 32).toInt() and 0xFFFF
        if (position + CENTRAL_HEADER_SIZE + nameLength > directory.capacity()) return result
        if (host == UNIX_HOST && ((attributes ushr 16) and TYPE_MASK) == SYMLINK_TYPE) {
            val name = ByteArray(nameLength)
            directory.get(position + CENTRAL_HEADER_SIZE, name)
            result += String(name, Charsets.UTF_8)
        }
        position += CENTRAL_HEADER_SIZE + nameLength + extraLength + commentLength
    }
    return result
}

private class ZipPackageBuilder(
    private val file: Path,
) : PackageBuilder {
    private val zip = ZipOutputStream(Files.newOutputStream(file).buffered())
    private var finished = false

    override fun text(
        path: String,
        content: String,
    ) = bytes(path, content.toByteArray(Charsets.UTF_8))

    override fun bytes(
        path: String,
        content: ByteArray,
    ) {
        val entry = ZipEntry(path)
        entry.timeLocal = FIXED_TIME
        zip.putNextEntry(entry)
        zip.write(content)
        zip.closeEntry()
    }

    override fun finish(): BuiltPackage {
        zip.close()
        finished = true
        return FileBuiltPackage(file)
    }

    override fun close() {
        if (finished) return
        try {
            zip.close()
        } catch (e: ZipException) {
            // An archive with no entry cannot be closed; the file is deleted anyway.
        } finally {
            Files.deleteIfExists(file)
        }
    }

    private companion object {
        // 1980-01-01T00:00:00 is the "before 1980" value of the zip format and makes the JDK add an extended
        // timestamp field that depends on the time zone; two seconds later (the DOS resolution) it adds nothing.
        val FIXED_TIME: LocalDateTime = LocalDateTime.of(1980, 1, 1, 0, 0, 2)
    }
}

private class FileBuiltPackage(
    private val file: Path,
) : BuiltPackage {
    override val size: Long = Files.size(file)

    override fun writeTo(output: PackageOutput) {
        Files.newInputStream(file).use { input ->
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
            }
        }
    }

    override fun close() {
        Files.deleteIfExists(file)
    }

    private companion object {
        const val BUFFER = 64 * 1024
    }
}

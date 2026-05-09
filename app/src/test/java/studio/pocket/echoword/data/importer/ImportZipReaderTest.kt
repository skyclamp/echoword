package studio.pocket.echoword.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.zip.CRC32

class ImportZipReaderTest {
    private val reader = VocabularyZipReader()

    @Test
    fun `reads valid vocabulary zip`() {
        val zip = zipBytes(
            "words.csv" to "word,meaning_cn,audio_uri\nabandon,放弃,audio/abandon.mp3\n".toByteArray(),
            "audio/abandon.mp3" to byteArrayOf(1, 2, 3),
        )

        val plan = reader.read(ByteArrayInputStream(zip), DuplicateMode.Update)

        assertTrue(plan.allIssues.isEmpty())
        assertEquals(1, plan.rows.size)
        assertEquals(setOf("audio/abandon.mp3"), plan.audioFiles.keys)
    }

    @Test
    fun `rejects unsafe zip paths`() {
        val zip = zipBytes(
            "words.csv" to "word\nabandon\n".toByteArray(),
            "../evil.txt" to byteArrayOf(0),
            "audio/nested/evil.mp3" to byteArrayOf(0),
            "notes.txt" to byteArrayOf(0),
        )

        val plan = reader.read(ByteArrayInputStream(zip), DuplicateMode.Skip)

        assertTrue(plan.issues.count { it.severity == ImportIssueSeverity.Error } >= 3)
    }

    @Test
    fun `rejects duplicate zip entries`() {
        val zip = localHeaderZipBytes(
            "words.csv" to "word\nabandon\n".toByteArray(),
            "words.csv" to "word\nbrief\n".toByteArray(),
        )

        val plan = reader.read(ByteArrayInputStream(zip), DuplicateMode.Skip)

        assertTrue(plan.issues.any { "重复路径" in it.message })
    }

    private fun zipBytes(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun localHeaderZipBytes(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        entries.forEach { (name, bytes) ->
            val nameBytes = name.toByteArray()
            val crc = CRC32().also { it.update(bytes) }.value
            output.writeIntLe(0x04034b50)
            output.writeShortLe(20)
            output.writeShortLe(0)
            output.writeShortLe(0)
            output.writeShortLe(0)
            output.writeShortLe(0)
            output.writeIntLe(crc.toInt())
            output.writeIntLe(bytes.size)
            output.writeIntLe(bytes.size)
            output.writeShortLe(nameBytes.size)
            output.writeShortLe(0)
            output.write(nameBytes)
            output.write(bytes)
        }
        return output.toByteArray()
    }

    private fun ByteArrayOutputStream.writeShortLe(value: Int) {
        write(value and 0xFF)
        write((value ushr 8) and 0xFF)
    }

    private fun ByteArrayOutputStream.writeIntLe(value: Int) {
        write(value and 0xFF)
        write((value ushr 8) and 0xFF)
        write((value ushr 16) and 0xFF)
        write((value ushr 24) and 0xFF)
    }
}

package studio.pocket.echoword.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.pocket.echoword.scheduler.CardKind

class ImportCsvParserTest {
    private val parser = VocabularyCsvParser()

    @Test
    fun `parses csv edge cases and generates cards`() {
        val csv = "\uFEFFword,phonetic,meaning_cn,meaning_en,example,cloze,audio_uri,tags\r\n" +
            "\"hello, world\",/həˈloʊ/,\"你好, 世界\",\"greeting\",\"She said \"\"hi\"\".\"," +
            "\"Line 1\n{{c2::hello}}\",audio/hello.mp3,\"cet4| phrase\",\r\n" +
            "trail,,,,,,,,\r\n"

        val plan = parser.parse(
            csv = csv,
            duplicateMode = DuplicateMode.Update,
            audioEntries = setOf("audio/hello.mp3"),
            audioFiles = mapOf("audio/hello.mp3" to byteArrayOf(1, 2, 3)),
        )

        assertTrue(plan.issues.isEmpty())
        assertEquals(2, plan.rows.size)
        val row = plan.rows.first()
        assertEquals("hello, world", row.word)
        assertEquals("你好, 世界", row.meaningCn)
        assertEquals("She said \"hi\".", row.example?.trim())
        assertEquals(listOf("cet4", "phrase"), row.tags)
        assertEquals("audio/hello.mp3", row.audioEntryName)
        assertTrue(ImportCardKey(CardKind.WordToMeaning) in row.cardKeys)
        assertTrue(ImportCardKey(CardKind.MeaningToWord) in row.cardKeys)
        assertTrue(ImportCardKey(CardKind.AudioToWord) in row.cardKeys)
        assertTrue(ImportCardKey(CardKind.ClozeExample, clozeOrdinal = 2) in row.cardKeys)

        val trailing = plan.rows[1]
        assertEquals("trail", trailing.word)
        assertTrue(trailing.cardKeys.isEmpty())
        assertTrue(trailing.issues.any { it.severity == ImportIssueSeverity.Warning })
    }

    @Test
    fun `missing audio reference drops audio card and warns`() {
        val csv = "word,meaning_cn,audio_uri\nabandon,放弃,audio/missing.mp3\n"

        val plan = parser.parse(csv, DuplicateMode.Skip, audioEntries = emptySet())
        val row = plan.rows.single()

        assertEquals(null, row.audioEntryName)
        assertFalse(ImportCardKey(CardKind.AudioToWord) in row.cardKeys)
        assertTrue(row.issues.any { it.field == "audio_uri" && it.severity == ImportIssueSeverity.Warning })
    }
}

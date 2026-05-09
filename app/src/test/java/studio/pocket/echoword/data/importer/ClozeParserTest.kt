package studio.pocket.echoword.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClozeParserTest {
    @Test
    fun `extracts unique sorted cloze ordinals`() {
        val result = ClozeParser.parse("{{c2::beta}} and {{c1::alpha}} and {{c2::again}}")

        assertEquals(setOf(1, 2), result.ordinals)
        assertTrue(result.issues.isEmpty())
    }

    @Test
    fun `hint cloze is skipped with warning`() {
        val result = ClozeParser.parse("{{c1::word::hint}}")

        assertTrue(result.ordinals.isEmpty())
        assertTrue(result.issues.any { it.severity == ImportIssueSeverity.Warning })
    }
}

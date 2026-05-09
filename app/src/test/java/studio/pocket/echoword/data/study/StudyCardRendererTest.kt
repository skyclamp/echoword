package studio.pocket.echoword.data.study

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.pocket.echoword.scheduler.CardKind

class StudyCardRendererTest {
    private val renderer = StudyCardRenderer()
    private val word = StudyWord(
        id = 1,
        word = "abandon",
        phonetic = "/əˈbændən/",
        meaningCn = "放弃",
        meaningEn = "leave behind",
        example = "She would never abandon her team.",
        cloze = "A {{c10::brief::hint}} pause and {{c1::abandon}} plan.",
        audioUri = "/tmp/abandon.wav",
    )

    @Test
    fun `renders word to meaning card`() {
        val render = renderer.render(word, CardKind.WordToMeaning, clozeOrdinal = 0)

        assertEquals("abandon", render.prompt)
        assertEquals("放弃\nleave behind", render.answer)
        assertEquals("单词 → 释义", render.cardKindLabel)
    }

    @Test
    fun `renders cloze selected ordinal hidden and others revealed`() {
        val render = renderer.render(word, CardKind.ClozeExample, clozeOrdinal = 1)

        assertEquals("A brief pause and ____ plan.", render.prompt)
        assertEquals("A brief pause and abandon plan.", render.answer)
    }

    @Test
    fun `renders two digit cloze ordinal`() {
        val render = renderer.render(word, CardKind.ClozeExample, clozeOrdinal = 10)

        assertEquals("A ____ pause and abandon plan.", render.prompt)
    }
}

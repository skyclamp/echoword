package studio.pocket.echoword.data.study

import studio.pocket.echoword.scheduler.CardKind

class StudyCardRenderer {
    fun render(
        word: StudyWord,
        cardKind: CardKind,
        clozeOrdinal: Int,
    ): StudyCardRender = when (cardKind) {
        CardKind.WordToMeaning -> StudyCardRender(
            prompt = word.word,
            answer = word.meaningText(),
            example = word.example,
            audioUri = null,
            cardKindLabel = "单词 → 释义",
        )
        CardKind.MeaningToWord -> StudyCardRender(
            prompt = word.meaningText(),
            answer = word.word,
            example = word.example,
            audioUri = null,
            cardKindLabel = "释义 → 单词",
        )
        CardKind.AudioToWord -> StudyCardRender(
            prompt = "听音辨词",
            answer = word.word,
            example = word.example,
            audioUri = requireNotNull(word.audioUri) { "audio cards require audioUri" },
            cardKindLabel = "音频 → 单词",
        )
        CardKind.ClozeExample -> {
            val cloze = requireNotNull(word.cloze) { "cloze cards require cloze text" }
            StudyCardRender(
                prompt = cloze.hideClozeOrdinal(clozeOrdinal),
                answer = cloze.revealClozeText(),
                example = word.example,
                audioUri = null,
                cardKindLabel = "例句填空 c$clozeOrdinal",
            )
        }
    }

    private fun StudyWord.meaningText(): String =
        listOfNotNull(meaningCn, meaningEn).joinToString("\n")

    private fun String.hideClozeOrdinal(ordinal: Int): String =
        ClozePattern.replace(this) { match ->
            val matchOrdinal = match.groupValues[1].toInt()
            val text = match.groupValues[2]
            if (matchOrdinal == ordinal) "____" else text
        }

    private fun String.revealClozeText(): String =
        ClozePattern.replace(this) { match -> match.groupValues[2] }

    private companion object {
        private val ClozePattern = Regex("""\{\{c(\d+)::(.*?)(?:::[^}]*)?\}\}""")
    }
}

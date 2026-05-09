package studio.pocket.echoword.data.study

import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.Rating
import studio.pocket.echoword.scheduler.SchedulerCard

data class StudyWord(
    val id: Long,
    val word: String,
    val phonetic: String?,
    val meaningCn: String?,
    val meaningEn: String?,
    val example: String?,
    val cloze: String?,
    val audioUri: String?,
)

data class StudyQueueItem(
    val card: SchedulerCard,
    val word: StudyWord,
    val cardKind: CardKind,
    val clozeOrdinal: Int,
    val render: StudyCardRender,
)

data class StudyCardRender(
    val prompt: String,
    val answer: String,
    val example: String?,
    val audioUri: String?,
    val cardKindLabel: String,
)

data class StudyAnswerButton(
    val rating: Rating,
    val label: String,
    val intervalLabel: String,
)

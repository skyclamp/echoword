package studio.pocket.echoword.data.repository

import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.SchedulerCard

data class WordDraft(
    val word: String,
    val phonetic: String?,
    val meaningCn: String?,
    val meaningEn: String?,
    val example: String?,
    val cloze: String?,
    val audioUri: String?,
    val tags: String?,
)

data class WordListItem(
    val id: Long,
    val word: String,
    val subtitle: String,
    val activeCardCount: Int,
    val nextDue: Long?,
)

data class CardInsertDraft(
    val wordId: Long,
    val cardKind: CardKind,
    val due: Long,
    val desiredRetention: Double,
    val clozeOrdinal: Int?,
    val isActive: Boolean = true,
)

data class QueuedCard(
    val card: SchedulerCard,
    val wordId: Long,
    val cardKind: CardKind,
    val clozeOrdinal: Int,
)

package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.CardEntity
import studio.pocket.echoword.data.db.RevlogEntity
import studio.pocket.echoword.data.db.WordEntity
import studio.pocket.echoword.data.db.WordListRow
import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.CardType
import studio.pocket.echoword.scheduler.MemoryState
import studio.pocket.echoword.scheduler.RevlogDraft
import studio.pocket.echoword.scheduler.ReviewKind
import studio.pocket.echoword.scheduler.SchedulerCard

internal fun WordDraft.toEntity(
    nowEpochSeconds: Long,
): WordEntity = WordEntity(
    word = word,
    phonetic = phonetic,
    meaningCn = meaningCn,
    meaningEn = meaningEn,
    example = example,
    cloze = cloze,
    audioUri = audioUri,
    tags = tags,
    createdAtEpochSeconds = nowEpochSeconds,
    updatedAtEpochSeconds = nowEpochSeconds,
)

internal fun WordListRow.toWordListItem(): WordListItem = WordListItem(
    id = id,
    word = word,
    subtitle = meaningCn ?: meaningEn ?: phonetic.orEmpty(),
    activeCardCount = activeCardCount,
    nextDue = nextDue,
)

internal fun CardInsertDraft.toEntity(): CardEntity = CardEntity(
    wordId = wordId,
    cardKind = cardKind.toStoredValue(),
    typeCode = CardType.New.code,
    queueCode = CardQueue.New.code,
    due = due,
    intervalDays = 0,
    easeFactor = 2_500,
    reps = 0,
    lapses = 0,
    remainingSteps = 0,
    stability = null,
    difficulty = null,
    desiredRetention = desiredRetention,
    decay = DEFAULT_DECAY,
    lastReviewTime = null,
    lastReviewDay = null,
    customData = null,
    isActive = isActive,
    clozeOrdinal = clozeOrdinal ?: 0,
)

internal fun CardEntity.toSchedulerCard(): SchedulerCard = SchedulerCard(
    id = id,
    type = typeCode.toCardType(),
    queue = queueCode.toCardQueue(),
    due = due,
    intervalDays = intervalDays,
    easeFactor = easeFactor,
    reps = reps,
    lapses = lapses,
    remainingSteps = remainingSteps,
    memoryState = if (stability != null && difficulty != null) {
        MemoryState(stability = stability, difficulty = difficulty)
    } else {
        null
    },
    lastReviewDay = lastReviewDay,
    lastReviewAtEpochSeconds = lastReviewTime,
)

internal fun CardEntity.toQueuedCard(): QueuedCard = QueuedCard(
    card = toSchedulerCard(),
    wordId = wordId,
    cardKind = cardKind.toCardKind(),
    clozeOrdinal = clozeOrdinal,
)

internal fun RevlogDraft.toEntity(): RevlogEntity = RevlogEntity(
    cardId = cardId,
    reviewedAtEpochSeconds = answeredAtEpochSeconds,
    rating = rating.number,
    interval = interval,
    lastInterval = lastInterval,
    factor = easeFactor,
    takenMillis = takenMillis,
    reviewKind = reviewKind.code,
)

internal fun CardKind.toStoredValue(): String = name

internal fun String.toCardKind(): CardKind =
    CardKind.entries.firstOrNull { it.name == this } ?: error("Unknown card kind: $this")

private fun Int.toCardType(): CardType =
    CardType.entries.firstOrNull { it.code == this } ?: error("Unknown card type code: $this")

private fun Int.toCardQueue(): CardQueue =
    CardQueue.entries.firstOrNull { it.code == this } ?: error("Unknown card queue code: $this")

private const val DEFAULT_DECAY = 0.1542

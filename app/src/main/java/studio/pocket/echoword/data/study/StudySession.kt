package studio.pocket.echoword.data.study

import studio.pocket.echoword.scheduler.AnswerOutcome
import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.Rating
import studio.pocket.echoword.scheduler.RevlogDraft
import studio.pocket.echoword.scheduler.SchedulerCardPatch
import studio.pocket.echoword.scheduler.SchedulerConfig
import studio.pocket.echoword.scheduler.SchedulerTiming
import studio.pocket.echoword.scheduler.SchedulingStateMachine

fun interface AnswerRecorder {
    suspend fun recordAnswer(
        cardId: Long,
        patch: SchedulerCardPatch,
        revlog: RevlogDraft,
    )
}

class StudySession(
    private val config: SchedulerConfig,
    private val stateMachine: SchedulingStateMachine,
    private val answerRecorder: AnswerRecorder,
    initialItems: List<StudyQueueItem>,
) {
    private val queue = initialItems.toMutableList()

    fun items(): List<StudyQueueItem> = queue.toList()

    fun currentItem(): StudyQueueItem? = queue.firstOrNull()

    fun answerButtons(
        item: StudyQueueItem,
        timing: SchedulerTiming,
    ): List<StudyAnswerButton> =
        stateMachine.previewAnswers(item.card, config, timing)
            .values
            .sortedBy { it.rating.number }
            .map { preview ->
                StudyAnswerButton(
                    rating = preview.rating,
                    label = preview.rating.toDisplayLabel(),
                    intervalLabel = preview.intervalLabel,
                )
            }

    suspend fun answerCurrent(
        rating: Rating,
        timing: SchedulerTiming,
        takenMillis: Long,
    ): AnswerOutcome {
        val item = requireNotNull(currentItem()) { "No current study item" }
        queue.removeAt(0)
        val outcome = stateMachine.answer(
            card = item.card,
            rating = rating,
            config = config,
            timing = timing,
            takenMillis = takenMillis,
        )
        answerRecorder.recordAnswer(
            cardId = outcome.cardId,
            patch = outcome.patch,
            revlog = outcome.revlog,
        )
        maybeReinsert(item, outcome, timing)
        return outcome
    }

    private fun maybeReinsert(
        item: StudyQueueItem,
        outcome: AnswerOutcome,
        timing: SchedulerTiming,
    ) {
        val patch = outcome.patch
        val shouldReinsert = when (patch.queue) {
            CardQueue.Learn -> patch.due <= timing.nowEpochSeconds + config.learnAheadSeconds
            CardQueue.DayLearn -> patch.due <= timing.daysElapsed
            CardQueue.New,
            CardQueue.Review,
            CardQueue.Suspended,
            -> false
        }
        if (!shouldReinsert) {
            return
        }
        val updated = item.copy(card = patch.applyTo(item.card))
        val insertIndex = queue.indexOfFirst { existing ->
            when (patch.queue) {
                CardQueue.Learn -> existing.card.queue != CardQueue.Learn || existing.card.due > patch.due
                CardQueue.DayLearn -> existing.card.queue == CardQueue.Review || existing.card.queue == CardQueue.New
                else -> false
            }
        }.let { index -> if (index == -1) queue.size else index }
        queue.add(insertIndex, updated)
    }
}

private fun Rating.toDisplayLabel(): String = when (this) {
    Rating.Again -> "重来"
    Rating.Hard -> "困难"
    Rating.Good -> "良好"
    Rating.Easy -> "简单"
}

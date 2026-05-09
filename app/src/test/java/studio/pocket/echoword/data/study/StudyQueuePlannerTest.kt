package studio.pocket.echoword.data.study

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.pocket.echoword.data.repository.QueuedCard
import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.CardType
import studio.pocket.echoword.scheduler.SchedulerCard
import studio.pocket.echoword.scheduler.SchedulerConfig

class StudyQueuePlannerTest {
    private val planner = StudyQueuePlanner()
    private val config = SchedulerConfig(
        collectionCreatedAtEpochSeconds = 0,
        collectionTimezoneId = "UTC",
    )

    @Test
    fun `orders queues by learning day learning review then new`() {
        val intraday = queued(id = 1, wordId = 1, queue = CardQueue.Learn, type = CardType.Learn)
        val dayLearn = queued(id = 2, wordId = 2, queue = CardQueue.DayLearn, type = CardType.Learn)
        val review = queued(id = 3, wordId = 3, queue = CardQueue.Review, type = CardType.Review)
        val new = queued(id = 4, wordId = 4, queue = CardQueue.New, type = CardType.New)

        val planned = planner.plan(
            intradayLearning = listOf(intraday),
            dayLearning = listOf(dayLearn),
            reviews = listOf(review),
            newCards = listOf(new),
            config = config,
        )

        assertEquals(listOf(1L, 2L, 3L, 4L), planned.map { it.card.id })
    }

    @Test
    fun `same word bury keeps first priority occurrence`() {
        val intraday = queued(id = 1, wordId = 7, queue = CardQueue.Learn, type = CardType.Learn)
        val reviewSibling = queued(id = 2, wordId = 7, queue = CardQueue.Review, type = CardType.Review)
        val newOther = queued(id = 3, wordId = 8, queue = CardQueue.New, type = CardType.New)

        val planned = planner.plan(
            intradayLearning = listOf(intraday),
            dayLearning = emptyList(),
            reviews = listOf(reviewSibling),
            newCards = listOf(newOther),
            config = config.copy(sameWordBuryEnabled = true),
        )

        assertEquals(listOf(1L, 3L), planned.map { it.card.id })
    }

    @Test
    fun `bury can be disabled`() {
        val first = queued(id = 1, wordId = 7, queue = CardQueue.Review, type = CardType.Review)
        val second = queued(id = 2, wordId = 7, queue = CardQueue.New, type = CardType.New)

        val planned = planner.plan(
            intradayLearning = emptyList(),
            dayLearning = emptyList(),
            reviews = listOf(first),
            newCards = listOf(second),
            config = config.copy(sameWordBuryEnabled = false),
        )

        assertEquals(listOf(1L, 2L), planned.map { it.card.id })
    }

    private fun queued(
        id: Long,
        wordId: Long,
        queue: CardQueue,
        type: CardType,
    ): QueuedCard = QueuedCard(
        card = SchedulerCard(
            id = id,
            type = type,
            queue = queue,
            due = 0,
            intervalDays = if (type == CardType.Review) 1 else 0,
            easeFactor = 2_500,
            reps = if (type == CardType.New) 0 else 1,
            lapses = 0,
            remainingSteps = if (type == CardType.Learn) 1 else 0,
            memoryState = null,
            lastReviewDay = null,
            lastReviewAtEpochSeconds = null,
        ),
        wordId = wordId,
        cardKind = CardKind.WordToMeaning,
        clozeOrdinal = 0,
    )
}

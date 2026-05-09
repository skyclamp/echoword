package studio.pocket.echoword.data.study

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.CardType
import studio.pocket.echoword.scheduler.Rating
import studio.pocket.echoword.scheduler.SchedulerCard
import studio.pocket.echoword.scheduler.SchedulerConfig
import studio.pocket.echoword.scheduler.SchedulerTiming
import studio.pocket.echoword.scheduler.SchedulingStateMachine

class StudySessionTest {
    private val config = SchedulerConfig(
        collectionCreatedAtEpochSeconds = 0,
        collectionTimezoneId = "UTC",
        learnAheadSeconds = 120,
    )
    private val timing = SchedulerTiming(
        nowEpochSeconds = 1_000,
        daysElapsed = 3,
        nextDayAtEpochSeconds = 100_000,
    )

    @Test
    fun `answer current persists revlog and reinserts due learning card`() = runBlocking {
        val recorded = mutableListOf<Long>()
        val session = StudySession(
            config = config,
            stateMachine = SchedulingStateMachine(),
            answerRecorder = AnswerRecorder { cardId, _, revlog ->
                recorded += cardId
                assertEquals(-60, revlog.interval)
            },
            initialItems = listOf(studyItem(newCard())),
        )

        val outcome = session.answerCurrent(
            rating = Rating.Again,
            timing = timing,
            takenMillis = 1_000,
        )

        assertEquals(listOf(1L), recorded)
        assertEquals(CardQueue.Learn, outcome.patch.queue)
        assertNotNull(session.currentItem())
        assertEquals(1L, session.currentItem()?.card?.id)
        assertEquals(CardType.Learn, session.currentItem()?.card?.type)
    }

    @Test
    fun `answer buttons are recomputed from current timing`() {
        val session = StudySession(
            config = config,
            stateMachine = SchedulingStateMachine(),
            answerRecorder = AnswerRecorder { _, _, _ -> },
            initialItems = listOf(studyItem(newCard())),
        )

        val buttons = session.answerButtons(session.currentItem()!!, timing)

        assertEquals(listOf(Rating.Again, Rating.Hard, Rating.Good, Rating.Easy), buttons.map { it.rating })
    }

    private fun newCard(): SchedulerCard = SchedulerCard(
        id = 1,
        type = CardType.New,
        queue = CardQueue.New,
        due = 0,
        intervalDays = 0,
        easeFactor = 2_500,
        reps = 0,
        lapses = 0,
        remainingSteps = 0,
        memoryState = null,
        lastReviewDay = null,
        lastReviewAtEpochSeconds = null,
    )

    private fun studyItem(card: SchedulerCard): StudyQueueItem {
        val word = StudyWord(
            id = 1,
            word = "abandon",
            phonetic = null,
            meaningCn = "放弃",
            meaningEn = null,
            example = null,
            cloze = null,
            audioUri = null,
        )
        return StudyQueueItem(
            card = card,
            word = word,
            cardKind = CardKind.WordToMeaning,
            clozeOrdinal = 0,
            render = StudyCardRenderer().render(word, CardKind.WordToMeaning, clozeOrdinal = 0),
        )
    }
}

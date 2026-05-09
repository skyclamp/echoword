package studio.pocket.echoword.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class SchedulingStateMachineTest {
    private val machine = SchedulingStateMachine()
    private val fsrs = FsrsScheduler()
    private val config = SchedulerConfig(
        collectionCreatedAtEpochSeconds = 0,
        collectionTimezoneId = "UTC",
    )
    private val timing = SchedulerTiming(
        nowEpochSeconds = 1_000,
        daysElapsed = 20,
        nextDayAtEpochSeconds = 100_000,
    )

    @Test
    fun `new card answers produce all next states`() {
        val card = newCard()
        val previews = machine.previewAnswers(card, config, timing)

        assertEquals(Rating.entries.toSet(), previews.keys)
        assertEquals(CardType.Learn, previews.getValue(Rating.Again).patch.type)
        assertEquals(CardQueue.Learn, previews.getValue(Rating.Again).patch.queue)
        assertEquals(1_060, previews.getValue(Rating.Again).patch.due)
        assertEquals(2, previews.getValue(Rating.Again).patch.remainingSteps)
        assertEquals("1m", previews.getValue(Rating.Again).intervalLabel)
        assertEquals(ReviewKind.Learning, previews.getValue(Rating.Again).reviewKind)

        assertEquals(CardType.Learn, previews.getValue(Rating.Good).patch.type)
        assertEquals(1_600, previews.getValue(Rating.Good).patch.due)
        assertEquals(1, previews.getValue(Rating.Good).patch.remainingSteps)
        assertEquals("10m", previews.getValue(Rating.Good).intervalLabel)

        assertEquals(CardType.Review, previews.getValue(Rating.Easy).patch.type)
        assertEquals(CardQueue.Review, previews.getValue(Rating.Easy).patch.queue)
        assertTrue(previews.getValue(Rating.Easy).patch.intervalDays >= 1)
    }

    @Test
    fun `answering new card creates learning revlog draft`() {
        val outcome = machine.answer(
            card = newCard(),
            rating = Rating.Again,
            config = config,
            timing = timing,
            takenMillis = 90_000,
        )

        assertEquals(10L, outcome.cardId)
        assertEquals(CardType.Learn, outcome.patch.type)
        assertEquals(1, outcome.patch.reps)
        assertEquals(0, outcome.patch.lapses)
        assertMemoryEquals(fsrs.step(null, Rating.Again, daysElapsed = 0), outcome.patch.memoryState)
        assertEquals(-60, outcome.revlog.interval)
        assertEquals(0, outcome.revlog.lastInterval)
        assertEquals(60_000, outcome.revlog.takenMillis)
        assertEquals(ReviewKind.Learning, outcome.revlog.reviewKind)
    }

    @Test
    fun `learning good on last step graduates to review`() {
        val initialMemory = fsrs.step(null, Rating.Good, daysElapsed = 0)
        val card = learnCard(
            memoryState = initialMemory,
            remainingSteps = 1,
        )
        val outcome = machine.answer(card, Rating.Good, config, timing, takenMillis = 1_000)
        val expectedMemory = fsrs.step(initialMemory, Rating.Good, daysElapsed = 0)

        assertEquals(CardType.Review, outcome.patch.type)
        assertEquals(CardQueue.Review, outcome.patch.queue)
        assertEquals(0, outcome.patch.remainingSteps)
        assertTrue(outcome.patch.intervalDays >= 1)
        assertEquals(timing.daysElapsed + outcome.patch.intervalDays, outcome.patch.due.toInt())
        assertMemoryEquals(expectedMemory, outcome.patch.memoryState)
        assertEquals(ReviewKind.Learning, outcome.revlog.reviewKind)
        assertEquals(outcome.patch.intervalDays, outcome.revlog.interval)
    }

    @Test
    fun `review again enters relearn once and stores failed review interval`() {
        val memory = MemoryState(stability = 3.0, difficulty = 6.0)
        val card = reviewCard(
            memoryState = memory,
            intervalDays = 5,
            reps = 4,
            lapses = 2,
            lastReviewDay = 15,
        )
        val expectedAgain = fsrs.nextStates(memory, config.desiredRetention, daysElapsed = 5).again
        val outcome = machine.answer(card, Rating.Again, config, timing, takenMillis = 1_000)

        assertEquals(CardType.Relearn, outcome.patch.type)
        assertEquals(CardQueue.Learn, outcome.patch.queue)
        assertEquals(1_600, outcome.patch.due)
        assertEquals(1, outcome.patch.remainingSteps)
        assertEquals(3, outcome.patch.lapses)
        assertEquals(5, outcome.patch.reps)
        assertEquals(ReviewKind.Review, outcome.revlog.reviewKind)
        assertEquals(-600, outcome.revlog.interval)
        assertEquals(5, outcome.revlog.lastInterval)
        assertMemoryEquals(expectedAgain.memory, outcome.patch.memoryState)
        assertTrue(outcome.patch.intervalDays >= 1)
        assertEquals("10m", outcome.preview.intervalLabel)
    }

    @Test
    fun `relearn graduation reuses stored failed memory and interval`() {
        val storedMemory = MemoryState(stability = 0.8, difficulty = 8.0)
        val card = relearnCard(
            memoryState = storedMemory,
            intervalDays = 7,
            reps = 5,
            lapses = 3,
            remainingSteps = 1,
        )
        val outcome = machine.answer(card, Rating.Good, config, timing, takenMillis = 1_000)

        assertEquals(CardType.Review, outcome.patch.type)
        assertEquals(CardQueue.Review, outcome.patch.queue)
        assertEquals(7, outcome.patch.intervalDays)
        assertEquals(27, outcome.patch.due)
        assertEquals(3, outcome.patch.lapses)
        assertEquals(6, outcome.patch.reps)
        assertMemoryEquals(storedMemory, outcome.patch.memoryState)
        assertNotEquals(fsrs.step(storedMemory, Rating.Good, daysElapsed = 0), outcome.patch.memoryState)
        assertEquals(ReviewKind.Relearning, outcome.revlog.reviewKind)
        assertEquals(7, outcome.revlog.interval)
    }

    @Test
    fun `overdue learning revlog keeps originally scheduled seconds`() {
        val initialMemory = fsrs.step(null, Rating.Again, daysElapsed = 0)
        val card = learnCard(
            memoryState = initialMemory,
            remainingSteps = 2,
        ).copy(
            due = 1_060,
            lastReviewAtEpochSeconds = 1_000,
        )
        val lateTiming = timing.copy(nowEpochSeconds = 1_200)
        val outcome = machine.answer(card, Rating.Good, config, lateTiming, takenMillis = 1_000)

        assertEquals(-60, outcome.revlog.lastInterval)
    }

    @Test
    fun `overdue relearn revlog keeps relearn step instead of stored review interval`() {
        val storedMemory = MemoryState(stability = 0.8, difficulty = 8.0)
        val card = relearnCard(
            memoryState = storedMemory,
            intervalDays = 7,
            reps = 5,
            lapses = 3,
            remainingSteps = 1,
        ).copy(
            due = 1_600,
            lastReviewAtEpochSeconds = 1_000,
        )
        val lateTiming = timing.copy(nowEpochSeconds = 2_000)
        val outcome = machine.answer(card, Rating.Good, config, lateTiming, takenMillis = 1_000)

        assertEquals(-600, outcome.revlog.lastInterval)
        assertEquals(7, outcome.revlog.interval)
    }

    @Test
    fun `day learn revlog keeps day-level learning interval`() {
        val initialMemory = fsrs.step(null, Rating.Good, daysElapsed = 0)
        val card = learnCard(
            memoryState = initialMemory,
            remainingSteps = 1,
        ).copy(
            queue = CardQueue.DayLearn,
            due = 22,
            lastReviewDay = 20,
        )
        val outcome = machine.answer(card, Rating.Good, config, timing.copy(daysElapsed = 22), takenMillis = 1_000)

        assertEquals(2, outcome.revlog.lastInterval)
    }

    @Test
    fun `review fuzz is deterministic between preview and answer`() {
        val card = reviewCard(
            memoryState = MemoryState(stability = 50.0, difficulty = 4.0),
            intervalDays = 40,
            reps = 8,
            lapses = 0,
            lastReviewDay = 0,
        )
        val preview = machine.previewAnswers(card, config, timing).getValue(Rating.Good)
        val outcome = machine.answer(card, Rating.Good, config, timing, takenMillis = 1_000)

        assertEquals(preview, outcome.preview)
        assertEquals(preview.patch, outcome.patch)
        assertEquals(card.id, outcome.cardId)
        assertEquals(CardType.Review, outcome.patch.type)
        assertTrue(outcome.patch.intervalDays >= 1)
    }

    @Test
    fun `interval labels are compact`() {
        assertEquals("<1m", machine.intervalLabel(ScheduledInterval.InSeconds(30)))
        assertEquals("6m", machine.intervalLabel(ScheduledInterval.InSeconds(330)))
        assertEquals("2h", machine.intervalLabel(ScheduledInterval.InSeconds(3_601)))
        assertEquals("1d", machine.intervalLabel(ScheduledInterval.InDays(1)))
        assertEquals("12d", machine.intervalLabel(ScheduledInterval.InDays(12)))
    }

    @Test
    fun `suspended cards cannot be answered`() {
        assertThrows(IllegalArgumentException::class.java) {
            machine.previewAnswers(
                card = newCard().copy(queue = CardQueue.Suspended),
                config = config,
                timing = timing,
            )
        }
    }

    private fun newCard(): SchedulerCard = SchedulerCard(
        id = 10,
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

    private fun learnCard(
        memoryState: MemoryState,
        remainingSteps: Int,
    ): SchedulerCard = newCard().copy(
        type = CardType.Learn,
        queue = CardQueue.Learn,
        due = timing.nowEpochSeconds,
        reps = 1,
        remainingSteps = remainingSteps,
        memoryState = memoryState,
        lastReviewDay = timing.daysElapsed,
        lastReviewAtEpochSeconds = timing.nowEpochSeconds,
    )

    private fun reviewCard(
        memoryState: MemoryState,
        intervalDays: Int,
        reps: Int,
        lapses: Int,
        lastReviewDay: Int,
    ): SchedulerCard = newCard().copy(
        type = CardType.Review,
        queue = CardQueue.Review,
        due = timing.daysElapsed.toLong(),
        intervalDays = intervalDays,
        reps = reps,
        lapses = lapses,
        remainingSteps = 0,
        memoryState = memoryState,
        lastReviewDay = lastReviewDay,
        lastReviewAtEpochSeconds = timing.nowEpochSeconds - Duration.ofDays(1).seconds,
    )

    private fun relearnCard(
        memoryState: MemoryState,
        intervalDays: Int,
        reps: Int,
        lapses: Int,
        remainingSteps: Int,
    ): SchedulerCard = newCard().copy(
        type = CardType.Relearn,
        queue = CardQueue.Learn,
        due = timing.nowEpochSeconds,
        intervalDays = intervalDays,
        reps = reps,
        lapses = lapses,
        remainingSteps = remainingSteps,
        memoryState = memoryState,
        lastReviewDay = timing.daysElapsed,
        lastReviewAtEpochSeconds = timing.nowEpochSeconds,
    )

    private fun assertMemoryEquals(
        expected: MemoryState?,
        actual: MemoryState?,
    ) {
        requireNotNull(expected)
        requireNotNull(actual)
        assertEquals(expected.stability, actual.stability, 1e-9)
        assertEquals(expected.difficulty, actual.difficulty, 1e-9)
    }
}

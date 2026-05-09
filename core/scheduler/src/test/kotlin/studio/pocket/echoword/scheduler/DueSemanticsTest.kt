package studio.pocket.echoword.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DueSemanticsTest {
    private val timing = SchedulerTiming(
        nowEpochSeconds = 1_000,
        daysElapsed = 7,
        nextDayAtEpochSeconds = 2_000,
    )

    @Test
    fun `learn due is interpreted as unix seconds with learn ahead`() {
        assertTrue(
            DueSemantics.isDue(
                queue = CardQueue.Learn,
                due = 1_300,
                timing = timing,
                learnAheadSeconds = 300,
            ),
        )
        assertFalse(
            DueSemantics.isDue(
                queue = CardQueue.Learn,
                due = 1_301,
                timing = timing,
                learnAheadSeconds = 300,
            ),
        )
    }

    @Test
    fun `review and day learn due are interpreted as scheduler days`() {
        assertTrue(DueSemantics.isDue(CardQueue.Review, due = 7, timing = timing, learnAheadSeconds = 0))
        assertTrue(DueSemantics.isDue(CardQueue.DayLearn, due = 7, timing = timing, learnAheadSeconds = 0))
        assertFalse(DueSemantics.isDue(CardQueue.Review, due = 8, timing = timing, learnAheadSeconds = 0))
    }

    @Test
    fun `intraday learning interval stays in learn queue before rollover`() {
        val scheduled = DueSemantics.dueForLearningInterval(
            interval = ScheduledInterval.InSeconds(600),
            timing = timing,
        )

        assertEquals(CardQueue.Learn, scheduled.queue)
        assertEquals(1_600, scheduled.due)
    }

    @Test
    fun `learning interval crossing rollover becomes day learn`() {
        val scheduled = DueSemantics.dueForLearningInterval(
            interval = ScheduledInterval.InSeconds(1_100),
            timing = timing,
        )

        assertEquals(CardQueue.DayLearn, scheduled.queue)
        assertEquals(8, scheduled.due)
    }

    @Test
    fun `review interval schedules review by days elapsed`() {
        val scheduled = DueSemantics.dueForReviewInterval(
            interval = ScheduledInterval.InDays(4),
            timing = timing,
        )

        assertEquals(CardQueue.Review, scheduled.queue)
        assertEquals(11, scheduled.due)
    }
}

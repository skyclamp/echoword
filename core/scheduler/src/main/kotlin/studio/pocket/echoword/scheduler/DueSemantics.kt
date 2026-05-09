package studio.pocket.echoword.scheduler

object DueSemantics {
    fun isDue(
        queue: CardQueue,
        due: Long,
        timing: SchedulerTiming,
        learnAheadSeconds: Long,
    ): Boolean = when (queue) {
        CardQueue.New -> true
        CardQueue.Learn -> due <= timing.nowEpochSeconds + learnAheadSeconds
        CardQueue.Review,
        CardQueue.DayLearn,
        -> due <= timing.daysElapsed
        CardQueue.Suspended -> false
    }

    fun dueForLearningInterval(
        interval: ScheduledInterval,
        timing: SchedulerTiming,
    ): ScheduledDue = when (interval) {
        is ScheduledInterval.InSeconds -> {
            val dueSeconds = timing.nowEpochSeconds + interval.seconds
            if (dueSeconds < timing.nextDayAtEpochSeconds) {
                ScheduledDue(
                    queue = CardQueue.Learn,
                    due = dueSeconds,
                )
            } else {
                ScheduledDue(
                    queue = CardQueue.DayLearn,
                    due = timing.daysElapsed + 1L,
                )
            }
        }
        is ScheduledInterval.InDays -> ScheduledDue(
            queue = CardQueue.DayLearn,
            due = timing.daysElapsed + interval.days.toLong(),
        )
    }

    fun dueForReviewInterval(
        interval: ScheduledInterval.InDays,
        timing: SchedulerTiming,
    ): ScheduledDue = ScheduledDue(
        queue = CardQueue.Review,
        due = timing.daysElapsed + interval.days.toLong(),
    )
}

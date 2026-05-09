package studio.pocket.echoword.scheduler

import java.time.Duration
import java.util.Random
import kotlin.math.ceil
import kotlin.math.roundToInt

data class SchedulerCard(
    val id: Long,
    val type: CardType,
    val queue: CardQueue,
    val due: Long,
    val intervalDays: Int,
    val easeFactor: Int,
    val reps: Int,
    val lapses: Int,
    val remainingSteps: Int,
    val memoryState: MemoryState?,
    val lastReviewDay: Int?,
    val lastReviewAtEpochSeconds: Long?,
) {
    init {
        require(intervalDays >= 0) { "intervalDays must be non-negative" }
        require(reps >= 0) { "reps must be non-negative" }
        require(lapses >= 0) { "lapses must be non-negative" }
        require(remainingSteps >= 0) { "remainingSteps must be non-negative" }
    }
}

data class SchedulerCardPatch(
    val type: CardType,
    val queue: CardQueue,
    val due: Long,
    val intervalDays: Int,
    val easeFactor: Int,
    val reps: Int,
    val lapses: Int,
    val remainingSteps: Int,
    val memoryState: MemoryState?,
    val lastReviewDay: Int,
    val lastReviewAtEpochSeconds: Long,
) {
    fun applyTo(card: SchedulerCard): SchedulerCard = card.copy(
        type = type,
        queue = queue,
        due = due,
        intervalDays = intervalDays,
        easeFactor = easeFactor,
        reps = reps,
        lapses = lapses,
        remainingSteps = remainingSteps,
        memoryState = memoryState,
        lastReviewDay = lastReviewDay,
        lastReviewAtEpochSeconds = lastReviewAtEpochSeconds,
    )
}

data class AnswerPreview(
    val rating: Rating,
    val scheduledInterval: ScheduledInterval,
    val intervalLabel: String,
    val patch: SchedulerCardPatch,
    val reviewKind: ReviewKind,
)

data class AnswerOutcome(
    val cardId: Long,
    val patch: SchedulerCardPatch,
    val revlog: RevlogDraft,
    val preview: AnswerPreview,
)

data class RevlogDraft(
    val cardId: Long,
    val answeredAtEpochSeconds: Long,
    val rating: Rating,
    val interval: Int,
    val lastInterval: Int,
    val easeFactor: Int,
    val takenMillis: Int,
    val reviewKind: ReviewKind,
)

class SchedulingStateMachine(
    private val fsrsScheduler: FsrsScheduler = FsrsScheduler(),
) {
    fun previewAnswers(
        card: SchedulerCard,
        config: SchedulerConfig,
        timing: SchedulerTiming,
    ): Map<Rating, AnswerPreview> {
        require(card.queue != CardQueue.Suspended) { "suspended cards cannot be answered" }
        requireValidCardState(card)
        val nextReps = card.reps + 1
        return Rating.entries.associateWith { rating ->
            preview(
                card = card,
                rating = rating,
                config = config,
                timing = timing,
                nextReps = nextReps,
            )
        }
    }

    fun answer(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        takenMillis: Long,
    ): AnswerOutcome {
        require(takenMillis >= 0) { "takenMillis must be non-negative" }
        val preview = previewAnswers(card, config, timing).getValue(rating)
        return AnswerOutcome(
            cardId = card.id,
            patch = preview.patch,
            revlog = RevlogDraft(
                cardId = card.id,
                answeredAtEpochSeconds = timing.nowEpochSeconds,
                rating = rating,
                interval = preview.scheduledInterval.toRevlogInterval(),
                lastInterval = currentInterval(card, timing)?.toRevlogInterval() ?: 0,
                easeFactor = preview.patch.memoryState?.toShiftedDifficultyFactor() ?: card.easeFactor,
                takenMillis = takenMillis.coerceAtMost(MAX_TAKEN_MILLIS).toInt(),
                reviewKind = preview.reviewKind,
            ),
            preview = preview,
        )
    }

    fun intervalLabel(interval: ScheduledInterval): String = when (interval) {
        is ScheduledInterval.InDays -> "${interval.days}d"
        is ScheduledInterval.InSeconds -> when {
            interval.seconds < SECONDS_PER_MINUTE -> "<1m"
            interval.seconds < SECONDS_PER_HOUR -> "${ceilDiv(interval.seconds, SECONDS_PER_MINUTE)}m"
            interval.seconds < SECONDS_PER_DAY -> "${ceilDiv(interval.seconds, SECONDS_PER_HOUR)}h"
            else -> "${ceilDiv(interval.seconds, SECONDS_PER_DAY)}d"
        }
    }

    private fun preview(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        nextReps: Int,
    ): AnswerPreview = when (card.type) {
        CardType.New -> previewNew(card, rating, config, timing, nextReps)
        CardType.Learn -> previewLearn(card, rating, config, timing, nextReps)
        CardType.Review -> previewReview(card, rating, config, timing, nextReps)
        CardType.Relearn -> previewRelearn(card, rating, config, timing, nextReps)
    }

    private fun previewNew(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        nextReps: Int,
    ): AnswerPreview {
        val memory = fsrsScheduler.step(
            currentMemoryState = null,
            rating = rating,
            daysElapsed = 0,
        )
        val steps = config.learningSteps.newSteps
        val stepPlan = LearningStepPlan.from(steps, steps.size)
        val transition = when (rating) {
            Rating.Again -> stepPlan.again?.let { learningTransition(card, it, steps.size, memory, timing, nextReps) }
            Rating.Hard -> stepPlan.hard?.let { learningTransition(card, it, steps.size, memory, timing, nextReps) }
            Rating.Good -> stepPlan.good?.let {
                learningTransition(card, it, (steps.size - 1).coerceAtLeast(0), memory, timing, nextReps)
            }
            Rating.Easy -> null
        } ?: reviewTransition(
            card = card,
            intervalDays = reviewIntervalDays(memory, config),
            memoryState = memory,
            timing = timing,
            nextReps = nextReps,
        )
        return AnswerPreview(
            rating = rating,
            scheduledInterval = transition.interval,
            intervalLabel = intervalLabel(transition.interval),
            patch = transition.patch,
            reviewKind = ReviewKind.Learning,
        )
    }

    private fun previewLearn(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        nextReps: Int,
    ): AnswerPreview {
        val memory = fsrsScheduler.step(
            currentMemoryState = card.memoryState,
            rating = rating,
            daysElapsed = 0,
        )
        val steps = config.learningSteps.newSteps
        val remaining = remainingOrDefault(card.remainingSteps, steps.size)
        val stepPlan = LearningStepPlan.from(steps, remaining)
        val transition = when (rating) {
            Rating.Again -> stepPlan.again?.let { learningTransition(card, it, steps.size, memory, timing, nextReps) }
            Rating.Hard -> stepPlan.hard?.let { learningTransition(card, it, remaining, memory, timing, nextReps) }
            Rating.Good -> stepPlan.good?.let {
                learningTransition(card, it, (remaining - 1).coerceAtLeast(0), memory, timing, nextReps)
            }
            Rating.Easy -> null
        } ?: reviewTransition(
            card = card,
            intervalDays = reviewIntervalDays(memory, config),
            memoryState = memory,
            timing = timing,
            nextReps = nextReps,
        )
        return AnswerPreview(
            rating = rating,
            scheduledInterval = transition.interval,
            intervalLabel = intervalLabel(transition.interval),
            patch = transition.patch,
            reviewKind = ReviewKind.Learning,
        )
    }

    private fun previewReview(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        nextReps: Int,
    ): AnswerPreview {
        val memory = requireNotNull(card.memoryState) { "review cards must have memoryState" }
        val nextStates = fsrsScheduler.nextStates(
            currentMemoryState = memory,
            desiredRetention = config.desiredRetention,
            daysElapsed = daysElapsedSinceLastReview(card, timing),
        )
        val selected = nextStates[rating]
        val transition = if (rating == Rating.Again) {
            val failedIntervalDays = roundFsrsDays(selected.interval)
            val relearnSteps = config.learningSteps.relearnSteps
            val relearnPlan = LearningStepPlan.from(relearnSteps, relearnSteps.size)
            relearnPlan.again?.let { interval ->
                relearnTransition(
                    card = card,
                    interval = interval,
                    remainingSteps = relearnSteps.size,
                    intervalDays = failedIntervalDays,
                    memoryState = selected.memory,
                    lapses = card.lapses + 1,
                    timing = timing,
                    nextReps = nextReps,
                )
            } ?: reviewTransition(
                card = card,
                intervalDays = fuzzedReviewInterval(failedIntervalDays, card.id, nextReps),
                memoryState = selected.memory,
                timing = timing,
                nextReps = nextReps,
                lapses = card.lapses + 1,
            )
        } else {
            reviewTransition(
                card = card,
                intervalDays = fuzzedReviewInterval(roundFsrsDays(selected.interval), card.id, nextReps),
                memoryState = selected.memory,
                timing = timing,
                nextReps = nextReps,
            )
        }
        return AnswerPreview(
            rating = rating,
            scheduledInterval = transition.interval,
            intervalLabel = intervalLabel(transition.interval),
            patch = transition.patch,
            reviewKind = ReviewKind.Review,
        )
    }

    private fun previewRelearn(
        card: SchedulerCard,
        rating: Rating,
        config: SchedulerConfig,
        timing: SchedulerTiming,
        nextReps: Int,
    ): AnswerPreview {
        val memory = requireNotNull(card.memoryState) { "relearn cards must have memoryState" }
        val steps = config.learningSteps.relearnSteps
        val remaining = remainingOrDefault(card.remainingSteps, steps.size)
        val stepPlan = LearningStepPlan.from(steps, remaining)
        val transition = when (rating) {
            Rating.Again -> stepPlan.again?.let {
                relearnTransition(
                    card = card,
                    interval = it,
                    remainingSteps = steps.size,
                    intervalDays = card.intervalDays.coerceAtLeast(1),
                    memoryState = memory,
                    lapses = card.lapses,
                    timing = timing,
                    nextReps = nextReps,
                )
            }
            Rating.Hard -> stepPlan.hard?.let {
                relearnTransition(
                    card = card,
                    interval = it,
                    remainingSteps = remaining,
                    intervalDays = card.intervalDays.coerceAtLeast(1),
                    memoryState = memory,
                    lapses = card.lapses,
                    timing = timing,
                    nextReps = nextReps,
                )
            }
            Rating.Good -> stepPlan.good?.let {
                relearnTransition(
                    card = card,
                    interval = it,
                    remainingSteps = (remaining - 1).coerceAtLeast(0),
                    intervalDays = card.intervalDays.coerceAtLeast(1),
                    memoryState = memory,
                    lapses = card.lapses,
                    timing = timing,
                    nextReps = nextReps,
                )
            }
            Rating.Easy -> null
        } ?: reviewTransition(
            card = card,
            intervalDays = card.intervalDays.coerceAtLeast(1),
            memoryState = memory,
            timing = timing,
            nextReps = nextReps,
            lapses = card.lapses,
        )
        return AnswerPreview(
            rating = rating,
            scheduledInterval = transition.interval,
            intervalLabel = intervalLabel(transition.interval),
            patch = transition.patch,
            reviewKind = ReviewKind.Relearning,
        )
    }

    private fun learningTransition(
        card: SchedulerCard,
        interval: ScheduledInterval,
        remainingSteps: Int,
        memoryState: MemoryState,
        timing: SchedulerTiming,
        nextReps: Int,
    ): Transition {
        val due = DueSemantics.dueForLearningInterval(interval, timing)
        return Transition(
            interval = interval,
            patch = SchedulerCardPatch(
                type = CardType.Learn,
                queue = due.queue,
                due = due.due,
                intervalDays = 0,
                easeFactor = card.easeFactor,
                reps = nextReps,
                lapses = card.lapses,
                remainingSteps = remainingSteps,
                memoryState = memoryState,
                lastReviewDay = timing.daysElapsed,
                lastReviewAtEpochSeconds = timing.nowEpochSeconds,
            ),
        )
    }

    private fun relearnTransition(
        card: SchedulerCard,
        interval: ScheduledInterval,
        remainingSteps: Int,
        intervalDays: Int,
        memoryState: MemoryState,
        lapses: Int,
        timing: SchedulerTiming,
        nextReps: Int,
    ): Transition {
        val due = DueSemantics.dueForLearningInterval(interval, timing)
        return Transition(
            interval = interval,
            patch = SchedulerCardPatch(
                type = CardType.Relearn,
                queue = due.queue,
                due = due.due,
                intervalDays = intervalDays,
                easeFactor = card.easeFactor,
                reps = nextReps,
                lapses = lapses,
                remainingSteps = remainingSteps,
                memoryState = memoryState,
                lastReviewDay = timing.daysElapsed,
                lastReviewAtEpochSeconds = timing.nowEpochSeconds,
            ),
        )
    }

    private fun reviewTransition(
        card: SchedulerCard,
        intervalDays: Int,
        memoryState: MemoryState,
        timing: SchedulerTiming,
        nextReps: Int,
        lapses: Int = card.lapses,
    ): Transition {
        val interval = ScheduledInterval.InDays(intervalDays)
        val due = DueSemantics.dueForReviewInterval(interval, timing)
        return Transition(
            interval = interval,
            patch = SchedulerCardPatch(
                type = CardType.Review,
                queue = due.queue,
                due = due.due,
                intervalDays = intervalDays,
                easeFactor = card.easeFactor,
                reps = nextReps,
                lapses = lapses,
                remainingSteps = 0,
                memoryState = memoryState,
                lastReviewDay = timing.daysElapsed,
                lastReviewAtEpochSeconds = timing.nowEpochSeconds,
            ),
        )
    }

    private fun reviewIntervalDays(
        memoryState: MemoryState,
        config: SchedulerConfig,
    ): Int = roundFsrsDays(
        fsrsScheduler.nextInterval(
            stability = memoryState.stability,
            desiredRetention = config.desiredRetention,
        ),
    )

    private fun daysElapsedSinceLastReview(
        card: SchedulerCard,
        timing: SchedulerTiming,
    ): Int = card.lastReviewDay
        ?.let { (timing.daysElapsed - it).coerceAtLeast(0) }
        ?: 0

    private fun currentInterval(
        card: SchedulerCard,
        timing: SchedulerTiming,
    ): ScheduledInterval? = when {
        card.type == CardType.New -> null
        card.queue == CardQueue.Learn -> card.lastReviewAtEpochSeconds
            ?.let { lastReviewAt -> card.due - lastReviewAt }
            ?.takeIf { it > 0 }
            ?.let { ScheduledInterval.InSeconds(it) }
        card.queue == CardQueue.DayLearn -> card.lastReviewDay
            ?.let { lastReviewDay -> card.due - lastReviewDay.toLong() }
            ?.takeIf { it > 0 }
            ?.let { ScheduledInterval.InDays(it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
        card.intervalDays > 0 -> ScheduledInterval.InDays(card.intervalDays)
        else -> null
    }

    private fun roundFsrsDays(interval: Double): Int {
        require(interval.isFinite()) { "FSRS interval must be finite" }
        return interval.roundToInt().coerceAtLeast(1)
    }

    private fun fuzzedReviewInterval(
        intervalDays: Int,
        cardId: Long,
        nextReps: Int,
    ): Int {
        require(intervalDays > 0) { "intervalDays must be positive" }
        val delta = when {
            intervalDays < 3 -> 0
            intervalDays < 7 -> 1
            intervalDays < 30 -> (intervalDays * 0.15).roundToInt().coerceAtLeast(1)
            else -> (intervalDays * 0.05).roundToInt().coerceAtLeast(1)
        }
        if (delta == 0) {
            return intervalDays
        }
        val random = Random(cardId * FUZZ_CARD_MULTIPLIER + nextReps * FUZZ_REPS_MULTIPLIER)
        return (intervalDays + random.nextInt(delta * 2 + 1) - delta).coerceAtLeast(1)
    }

    private fun requireValidCardState(card: SchedulerCard) {
        when (card.type) {
            CardType.New -> require(card.queue == CardQueue.New) { "new cards must be in New queue" }
            CardType.Learn -> require(card.queue == CardQueue.Learn || card.queue == CardQueue.DayLearn) {
                "learn cards must be in Learn or DayLearn queue"
            }
            CardType.Review -> require(card.queue == CardQueue.Review) { "review cards must be in Review queue" }
            CardType.Relearn -> require(card.queue == CardQueue.Learn || card.queue == CardQueue.DayLearn) {
                "relearn cards must be in Learn or DayLearn queue"
            }
        }
    }

    private fun remainingOrDefault(
        remainingSteps: Int,
        totalSteps: Int,
    ): Int = when {
        totalSteps <= 0 -> 0
        remainingSteps > 0 -> remainingSteps.coerceIn(1, totalSteps)
        else -> totalSteps
    }

    private fun ScheduledInterval.toRevlogInterval(): Int = when (this) {
        is ScheduledInterval.InDays -> days
        is ScheduledInterval.InSeconds -> -seconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun MemoryState.toShiftedDifficultyFactor(): Int =
        (((difficulty - 1.0) / 9.0 + 0.1) * 1_000.0).roundToInt()

    private fun ceilDiv(
        value: Long,
        divisor: Long,
    ): Long = ceil(value.toDouble() / divisor.toDouble()).toLong()

    private data class Transition(
        val interval: ScheduledInterval,
        val patch: SchedulerCardPatch,
    )

    private data class LearningStepPlan(
        val again: ScheduledInterval?,
        val hard: ScheduledInterval?,
        val good: ScheduledInterval?,
    ) {
        companion object {
            fun from(
                steps: List<Duration>,
                remainingSteps: Int,
            ): LearningStepPlan {
                require(steps.all { !it.isZero && !it.isNegative }) { "learning steps must be positive" }
                if (steps.isEmpty() || remainingSteps <= 0) {
                    return LearningStepPlan(
                        again = null,
                        hard = null,
                        good = null,
                    )
                }
                val totalSteps = steps.size
                val remaining = remainingSteps.coerceIn(1, totalSteps)
                val currentIndex = (totalSteps - remaining).coerceIn(0, totalSteps - 1)
                val again = steps.first().toScheduledInterval()
                val good = if (remaining > 1) {
                    steps[currentIndex + 1].toScheduledInterval()
                } else {
                    null
                }
                return LearningStepPlan(
                    again = again,
                    hard = hardDelay(steps, currentIndex, good),
                    good = good,
                )
            }

            private fun hardDelay(
                steps: List<Duration>,
                currentIndex: Int,
                good: ScheduledInterval?,
            ): ScheduledInterval {
                val currentSeconds = steps[currentIndex].toSeconds()
                if (currentIndex > 0) {
                    return currentSeconds.toScheduledInterval()
                }
                val goodSeconds = (good as? ScheduledInterval.InSeconds)?.seconds
                val hardSeconds = if (goodSeconds != null) {
                    (currentSeconds + goodSeconds) / 2
                } else {
                    (currentSeconds * 3 / 2).coerceAtMost(currentSeconds + SECONDS_PER_DAY)
                }
                return hardSeconds.coerceAtLeast(1).toScheduledInterval()
            }

            private fun Duration.toScheduledInterval(): ScheduledInterval = toSeconds().toScheduledInterval()

            private fun Long.toScheduledInterval(): ScheduledInterval = if (this >= SECONDS_PER_DAY) {
                ScheduledInterval.InDays((toDouble() / SECONDS_PER_DAY).roundToInt().coerceAtLeast(1))
            } else {
                ScheduledInterval.InSeconds(coerceAtLeast(1))
            }
        }
    }

    private companion object {
        private const val SECONDS_PER_MINUTE = 60L
        private const val SECONDS_PER_HOUR = 3_600L
        private const val SECONDS_PER_DAY = 86_400L
        private const val MAX_TAKEN_MILLIS = 60_000L
        private const val FUZZ_CARD_MULTIPLIER = 1_103_515_245L
        private const val FUZZ_REPS_MULTIPLIER = 12_345L
    }
}

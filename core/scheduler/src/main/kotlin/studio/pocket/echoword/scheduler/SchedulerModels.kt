package studio.pocket.echoword.scheduler

import java.time.Duration

enum class CardKind {
    WordToMeaning,
    MeaningToWord,
    AudioToWord,
    ClozeExample,
}

enum class CardType(val code: Int) {
    New(0),
    Learn(1),
    Review(2),
    Relearn(3),
}

enum class CardQueue(val code: Int) {
    New(0),
    Learn(1),
    Review(2),
    DayLearn(3),
    Suspended(-1),
}

enum class Rating(val number: Int) {
    Again(1),
    Hard(2),
    Good(3),
    Easy(4),
}

enum class ReviewKind(val code: Int) {
    Learning(0),
    Review(1),
    Relearning(2),
}

data class MemoryState(
    val stability: Double,
    val difficulty: Double,
)

sealed interface ScheduledInterval {
    data class InSeconds(val seconds: Long) : ScheduledInterval {
        init {
            require(seconds > 0) { "seconds must be positive" }
        }
    }

    data class InDays(val days: Int) : ScheduledInterval {
        init {
            require(days > 0) { "days must be positive" }
        }
    }
}

data class ScheduledDue(
    val queue: CardQueue,
    val due: Long,
)

data class LearningSteps(
    val newSteps: List<Duration> = listOf(Duration.ofMinutes(1), Duration.ofMinutes(10)),
    val relearnSteps: List<Duration> = listOf(Duration.ofMinutes(10)),
)

data class SchedulerConfig(
    val collectionCreatedAtEpochSeconds: Long,
    val collectionTimezoneId: String,
    val rolloverHour: Int = 4,
    val learnAheadSeconds: Long = 1_200,
    val newPerDay: Int = 20,
    val reviewsPerDay: Int = 200,
    val desiredRetention: Double = 0.9,
    val sameWordBuryEnabled: Boolean = true,
    val learningSteps: LearningSteps = LearningSteps(),
) {
    init {
        require(rolloverHour in 0..23) { "rolloverHour must be in 0..23" }
        require(learnAheadSeconds >= 0) { "learnAheadSeconds must be non-negative" }
        require(newPerDay >= 0) { "newPerDay must be non-negative" }
        require(reviewsPerDay >= 0) { "reviewsPerDay must be non-negative" }
        require(desiredRetention in 0.7..0.99) { "desiredRetention must be in 0.7..0.99" }
    }
}

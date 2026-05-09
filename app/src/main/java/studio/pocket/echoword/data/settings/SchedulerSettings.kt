package studio.pocket.echoword.data.settings

import studio.pocket.echoword.scheduler.LearningSteps
import studio.pocket.echoword.scheduler.SchedulerConfig

data class SchedulerSettings(
    val collectionCreatedAtEpochSeconds: Long,
    val collectionTimezoneId: String,
    val rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
    val newPerDay: Int = DEFAULT_NEW_PER_DAY,
    val reviewsPerDay: Int = DEFAULT_REVIEWS_PER_DAY,
    val desiredRetention: Double = DEFAULT_DESIRED_RETENTION,
    val sameWordBuryEnabled: Boolean = DEFAULT_SAME_WORD_BURY_ENABLED,
    val learnAheadSeconds: Long = DEFAULT_LEARN_AHEAD_SECONDS,
) {
    fun toSchedulerConfig(): SchedulerConfig = SchedulerConfig(
        collectionCreatedAtEpochSeconds = collectionCreatedAtEpochSeconds,
        collectionTimezoneId = collectionTimezoneId,
        rolloverHour = rolloverHour,
        learnAheadSeconds = learnAheadSeconds,
        newPerDay = newPerDay,
        reviewsPerDay = reviewsPerDay,
        desiredRetention = desiredRetention,
        sameWordBuryEnabled = sameWordBuryEnabled,
        learningSteps = LearningSteps(),
    )

    companion object {
        const val DEFAULT_ROLLOVER_HOUR = 4
        const val DEFAULT_NEW_PER_DAY = 20
        const val DEFAULT_REVIEWS_PER_DAY = 200
        const val DEFAULT_DESIRED_RETENTION = 0.9
        const val DEFAULT_SAME_WORD_BURY_ENABLED = true
        const val DEFAULT_LEARN_AHEAD_SECONDS = 1_200L
    }
}

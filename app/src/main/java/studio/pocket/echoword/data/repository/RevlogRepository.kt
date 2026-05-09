package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.RevlogDao
import studio.pocket.echoword.scheduler.ReviewKind

class RevlogRepository(
    private val revlogDao: RevlogDao,
) {
    suspend fun countReviewedBetween(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
    ): Int = revlogDao.countReviewedBetween(startEpochSeconds, endEpochSeconds)

    suspend fun countReviewedBetweenByKind(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
        reviewKind: ReviewKind,
    ): Int = revlogDao.countReviewedBetweenByKind(
        startEpochSeconds = startEpochSeconds,
        endEpochSeconds = endEpochSeconds,
        reviewKind = reviewKind.code,
    )

    suspend fun countFirstLearningCardsBetween(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
    ): Int = revlogDao.countFirstLearningCardsBetween(
        startEpochSeconds = startEpochSeconds,
        endEpochSeconds = endEpochSeconds,
        learningReviewKind = ReviewKind.Learning.code,
    )
}

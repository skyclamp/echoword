package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.RevlogDao

class RevlogRepository(
    private val revlogDao: RevlogDao,
) {
    suspend fun countReviewedBetween(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
    ): Int = revlogDao.countReviewedBetween(startEpochSeconds, endEpochSeconds)
}

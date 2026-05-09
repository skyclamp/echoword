package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.CardDao
import studio.pocket.echoword.scheduler.CardQueue

class QueueRepository(
    private val cardDao: CardDao,
) {
    suspend fun dueIntradayLearning(
        nowEpochSeconds: Long,
        limit: Int,
    ): List<QueuedCard> =
        cardDao.queryDueIntradayLearning(CardQueue.Learn.code, nowEpochSeconds, limit)
            .map { it.toQueuedCard() }

    suspend fun dueDayLearning(
        day: Int,
        limit: Int,
    ): List<QueuedCard> =
        cardDao.queryDueDayLearning(CardQueue.DayLearn.code, day, limit)
            .map { it.toQueuedCard() }

    suspend fun dueReviews(
        day: Int,
        limit: Int,
    ): List<QueuedCard> =
        cardDao.queryDueReviews(CardQueue.Review.code, day, limit)
            .map { it.toQueuedCard() }

    suspend fun newCards(limit: Int): List<QueuedCard> =
        cardDao.queryNewCards(CardQueue.New.code, limit)
            .map { it.toQueuedCard() }
}

package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.CardDao
import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.SchedulerCard

class QueueRepository(
    private val cardDao: CardDao,
) {
    suspend fun dueIntradayLearning(
        nowEpochSeconds: Long,
        limit: Int,
    ): List<SchedulerCard> =
        cardDao.queryDueIntradayLearning(CardQueue.Learn.code, nowEpochSeconds, limit)
            .map { it.toSchedulerCard() }

    suspend fun dueDayLearning(
        day: Int,
        limit: Int,
    ): List<SchedulerCard> =
        cardDao.queryDueDayLearning(CardQueue.DayLearn.code, day, limit)
            .map { it.toSchedulerCard() }

    suspend fun dueReviews(
        day: Int,
        limit: Int,
    ): List<SchedulerCard> =
        cardDao.queryDueReviews(CardQueue.Review.code, day, limit)
            .map { it.toSchedulerCard() }

    suspend fun newCards(limit: Int): List<SchedulerCard> =
        cardDao.queryNewCards(CardQueue.New.code, limit)
            .map { it.toSchedulerCard() }
}

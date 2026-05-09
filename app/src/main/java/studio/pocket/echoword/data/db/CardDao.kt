package studio.pocket.echoword.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getById(id: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE wordId = :wordId AND isActive = 1 ORDER BY cardKind, clozeOrdinal")
    suspend fun getActiveCardsForWord(wordId: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE wordId = :wordId ORDER BY cardKind, clozeOrdinal")
    suspend fun getCardsForWord(wordId: Long): List<CardEntity>

    @Query(
        """
        SELECT * FROM cards
        WHERE isActive = 1 AND queue = :learnQueueCode AND due <= :nowEpochSeconds
        ORDER BY due, id
        LIMIT :limit
        """,
    )
    suspend fun queryDueIntradayLearning(
        learnQueueCode: Int,
        nowEpochSeconds: Long,
        limit: Int,
    ): List<CardEntity>

    @Query(
        """
        SELECT * FROM cards
        WHERE isActive = 1 AND queue = :dayLearnQueueCode AND due <= :day
        ORDER BY due, id
        LIMIT :limit
        """,
    )
    suspend fun queryDueDayLearning(
        dayLearnQueueCode: Int,
        day: Int,
        limit: Int,
    ): List<CardEntity>

    @Query(
        """
        SELECT * FROM cards
        WHERE isActive = 1 AND queue = :reviewQueueCode AND due <= :day
        ORDER BY due, id
        LIMIT :limit
        """,
    )
    suspend fun queryDueReviews(
        reviewQueueCode: Int,
        day: Int,
        limit: Int,
    ): List<CardEntity>

    @Query(
        """
        SELECT * FROM cards
        WHERE isActive = 1 AND queue = :newQueueCode
        ORDER BY due, id
        LIMIT :limit
        """,
    )
    suspend fun queryNewCards(
        newQueueCode: Int,
        limit: Int,
    ): List<CardEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCards(cards: List<CardEntity>): List<Long>

    @Query(
        """
        UPDATE cards
        SET ctype = :typeCode,
            queue = :queueCode,
            due = :due,
            intervalDays = :intervalDays,
            easeFactor = :easeFactor,
            reps = :reps,
            lapses = :lapses,
            remainingSteps = :remainingSteps,
            stability = :stability,
            difficulty = :difficulty,
            lastReviewDay = :lastReviewDay,
            lastReviewTime = :lastReviewTime
        WHERE id = :id
        """,
    )
    suspend fun updateSchedule(
        id: Long,
        typeCode: Int,
        queueCode: Int,
        due: Long,
        intervalDays: Int,
        easeFactor: Int,
        reps: Int,
        lapses: Int,
        remainingSteps: Int,
        stability: Double?,
        difficulty: Double?,
        lastReviewDay: Int,
        lastReviewTime: Long,
    ): Int

    @Query("UPDATE cards SET isActive = 0 WHERE wordId = :wordId AND cardKind IN (:cardKinds)")
    suspend fun deactivateCardsForWordKinds(
        wordId: Long,
        cardKinds: List<String>,
    ): Int

    @Query("UPDATE cards SET isActive = :isActive WHERE id = :id")
    suspend fun setCardActive(
        id: Long,
        isActive: Boolean,
    ): Int
}

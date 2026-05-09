package studio.pocket.echoword.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RevlogDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(revlog: RevlogEntity): Long

    @Query(
        """
        SELECT COUNT(*) FROM revlog
        WHERE reviewedAtEpochSeconds >= :startEpochSeconds
          AND reviewedAtEpochSeconds < :endEpochSeconds
        """,
    )
    suspend fun countReviewedBetween(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM revlog
        WHERE reviewedAtEpochSeconds >= :startEpochSeconds
          AND reviewedAtEpochSeconds < :endEpochSeconds
          AND reviewKind = :reviewKind
        """,
    )
    suspend fun countReviewedBetweenByKind(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
        reviewKind: Int,
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT cardId, MIN(reviewedAtEpochSeconds) AS firstReviewedAt
            FROM revlog
            WHERE reviewKind = :learningReviewKind
            GROUP BY cardId
        )
        WHERE firstReviewedAt >= :startEpochSeconds
          AND firstReviewedAt < :endEpochSeconds
        """,
    )
    suspend fun countFirstLearningCardsBetween(
        startEpochSeconds: Long,
        endEpochSeconds: Long,
        learningReviewKind: Int,
    ): Int

    @Query("SELECT * FROM revlog WHERE cardId = :cardId ORDER BY reviewedAtEpochSeconds DESC, id DESC LIMIT 1")
    suspend fun latestForCard(cardId: Long): RevlogEntity?
}

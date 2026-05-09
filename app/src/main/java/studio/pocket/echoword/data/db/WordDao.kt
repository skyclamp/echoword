package studio.pocket.echoword.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getById(id: Long): WordEntity?

    @Query("SELECT * FROM words WHERE word = :word LIMIT 1")
    suspend fun findByWord(word: String): WordEntity?

    @Query("SELECT COUNT(*) FROM words")
    suspend fun countWords(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(word: WordEntity): Long

    @Query(
        """
        UPDATE words
        SET phonetic = :phonetic,
            meaningCn = :meaningCn,
            meaningEn = :meaningEn,
            example = :example,
            cloze = :cloze,
            audioUri = :audioUri,
            tags = :tags,
            updatedAtEpochSeconds = :updatedAtEpochSeconds
        WHERE id = :id
        """,
    )
    suspend fun updateContent(
        id: Long,
        phonetic: String?,
        meaningCn: String?,
        meaningEn: String?,
        example: String?,
        cloze: String?,
        audioUri: String?,
        tags: String?,
        updatedAtEpochSeconds: Long,
    ): Int

    @Transaction
    @Query(
        """
        SELECT words.id AS id,
               words.word AS word,
               words.phonetic AS phonetic,
               words.meaningCn AS meaningCn,
               words.meaningEn AS meaningEn,
               COUNT(cards.id) AS activeCardCount,
               MIN(cards.due) AS nextDue
        FROM words
        LEFT JOIN cards ON cards.wordId = words.id AND cards.isActive = 1
        GROUP BY words.id
        ORDER BY words.word COLLATE NOCASE
        """,
    )
    fun observeWordList(): Flow<List<WordListRow>>
}

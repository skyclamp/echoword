package studio.pocket.echoword.data.repository

import studio.pocket.echoword.data.db.WordDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WordRepository(
    private val wordDao: WordDao,
) {
    fun observeWordList(): Flow<List<WordListItem>> =
        wordDao.observeWordList().map { rows ->
            rows.map { it.toWordListItem() }
        }

    suspend fun insertOrUpdateWord(
        draft: WordDraft,
        nowEpochSeconds: Long,
    ): Long {
        val insertedId = wordDao.insertIgnore(draft.toEntity(nowEpochSeconds))
        if (insertedId != IGNORED_INSERT_ID) {
            return insertedId
        }

        val existing = requireNotNull(wordDao.findByWord(draft.word)) {
            "Word insert was ignored but no existing word was found: ${draft.word}"
        }
        val updatedRows = wordDao.updateContent(
            id = existing.id,
            phonetic = draft.phonetic,
            meaningCn = draft.meaningCn,
            meaningEn = draft.meaningEn,
            example = draft.example,
            cloze = draft.cloze,
            audioUri = draft.audioUri,
            tags = draft.tags,
            updatedAtEpochSeconds = nowEpochSeconds,
        )
        require(updatedRows == 1) { "Expected to update one word row, updated $updatedRows" }
        return existing.id
    }

    private companion object {
        private const val IGNORED_INSERT_ID = -1L
    }
}

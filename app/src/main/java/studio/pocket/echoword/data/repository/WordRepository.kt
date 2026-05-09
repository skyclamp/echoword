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
        val existing = wordDao.findByWord(draft.word)
        if (existing == null) {
            return wordDao.insertIgnore(draft.toEntity(nowEpochSeconds))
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
}

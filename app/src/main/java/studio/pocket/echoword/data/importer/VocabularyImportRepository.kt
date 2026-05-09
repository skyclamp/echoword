package studio.pocket.echoword.data.importer

import androidx.room.withTransaction
import studio.pocket.echoword.data.db.CardDao
import studio.pocket.echoword.data.db.EchoWordDatabase
import studio.pocket.echoword.data.db.WordDao
import studio.pocket.echoword.data.repository.CardInsertDraft
import studio.pocket.echoword.data.repository.WordDraft
import studio.pocket.echoword.data.repository.toCardKind
import studio.pocket.echoword.data.repository.toEntity

class VocabularyImportRepository(
    private val database: EchoWordDatabase,
    private val audioStorage: ImportAudioStorage,
    private val wordDao: WordDao = database.wordDao(),
    private val cardDao: CardDao = database.cardDao(),
) {
    suspend fun commit(
        plan: ImportPlan,
        nowEpochSeconds: Long,
        desiredRetention: Double,
    ): ImportSummary {
        require(plan.issues.none { it.severity == ImportIssueSeverity.Error }) {
            "Cannot commit an import plan with plan-level errors"
        }
        val importId = "import-$nowEpochSeconds"
        val audioPaths = audioStorage.saveAudioFiles(importId, plan.audioFiles)
        var importedRows = 0
        var skippedRows = 0
        var failedRows = plan.rows.count { it.hasErrors }
        var cardsCreated = 0

        database.withTransaction {
            plan.rows.forEach { row ->
                if (row.hasErrors) {
                    return@forEach
                }
                val existing = wordDao.findByWord(row.word)
                when {
                    existing != null && plan.duplicateMode == DuplicateMode.Skip -> {
                        skippedRows += 1
                    }
                    existing != null && plan.duplicateMode == DuplicateMode.Update -> {
                        updateWord(existing.id, row, audioPaths, nowEpochSeconds)
                        cardsCreated += reconcileCards(
                            wordId = existing.id,
                            row = row,
                            nowEpochSeconds = nowEpochSeconds,
                            desiredRetention = desiredRetention,
                        )
                        importedRows += 1
                    }
                    else -> {
                        val wordId = insertWord(row, audioPaths, nowEpochSeconds)
                        cardsCreated += insertCards(
                            wordId = wordId,
                            row = row,
                            nowEpochSeconds = nowEpochSeconds,
                            desiredRetention = desiredRetention,
                        )
                        importedRows += 1
                    }
                }
            }
        }

        return ImportSummary(
            importedRows = importedRows,
            skippedRows = skippedRows,
            failedRows = failedRows,
            cardsCreated = cardsCreated,
            audioFilesLinked = plan.validRows.count { it.audioEntryName != null },
            issues = plan.allIssues,
        )
    }

    private suspend fun insertWord(
        row: ImportRow,
        audioPaths: Map<String, String>,
        nowEpochSeconds: Long,
    ): Long = wordDao.insertIgnore(row.toWordDraft(audioPaths).toEntity(nowEpochSeconds))

    private suspend fun updateWord(
        wordId: Long,
        row: ImportRow,
        audioPaths: Map<String, String>,
        nowEpochSeconds: Long,
    ) {
        val draft = row.toWordDraft(audioPaths)
        val updatedRows = wordDao.updateContent(
            id = wordId,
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
    }

    private suspend fun reconcileCards(
        wordId: Long,
        row: ImportRow,
        nowEpochSeconds: Long,
        desiredRetention: Double,
    ): Int {
        val existingByKey = cardDao.getCardsForWord(wordId).associateBy { entity ->
            ImportCardKey(
                cardKind = entity.cardKind.toCardKind(),
                clozeOrdinal = entity.clozeOrdinal,
            )
        }
        var inserted = 0
        row.cardKeys.forEach { key ->
            val existing = existingByKey[key]
            if (existing == null) {
                insertCards(wordId, row.copy(cardKeys = setOf(key)), nowEpochSeconds, desiredRetention)
                inserted += 1
            } else if (!existing.isActive) {
                val updatedRows = cardDao.setCardActive(existing.id, true)
                require(updatedRows == 1) { "Expected to reactivate one card, updated $updatedRows" }
            }
        }
        existingByKey.forEach { (key, entity) ->
            if (entity.isActive && key !in row.cardKeys) {
                val updatedRows = cardDao.setCardActive(entity.id, false)
                require(updatedRows == 1) { "Expected to deactivate one card, updated $updatedRows" }
            }
        }
        return inserted
    }

    private suspend fun insertCards(
        wordId: Long,
        row: ImportRow,
        nowEpochSeconds: Long,
        desiredRetention: Double,
    ): Int {
        val drafts = row.cardKeys.mapIndexed { index, key ->
            CardInsertDraft(
                wordId = wordId,
                cardKind = key.cardKind,
                due = nowEpochSeconds + index,
                desiredRetention = desiredRetention,
                clozeOrdinal = key.clozeOrdinal.takeIf { it > 0 },
            )
        }
        if (drafts.isEmpty()) {
            return 0
        }
        cardDao.insertCards(drafts.map { it.toEntity() })
        return drafts.size
    }

    private fun ImportRow.toWordDraft(audioPaths: Map<String, String>): WordDraft = WordDraft(
        word = word,
        phonetic = phonetic,
        meaningCn = meaningCn,
        meaningEn = meaningEn,
        example = example,
        cloze = cloze,
        audioUri = audioEntryName?.let { audioPaths[it] },
        tags = tags.joinToString("|"),
    )
}

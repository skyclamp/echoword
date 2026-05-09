package studio.pocket.echoword.data.repository

import androidx.room.withTransaction
import studio.pocket.echoword.data.db.CardDao
import studio.pocket.echoword.data.db.EchoWordDatabase
import studio.pocket.echoword.data.db.RevlogDao
import studio.pocket.echoword.scheduler.CardKind
import studio.pocket.echoword.scheduler.RevlogDraft
import studio.pocket.echoword.scheduler.SchedulerCard
import studio.pocket.echoword.scheduler.SchedulerCardPatch

class CardRepository(
    private val database: EchoWordDatabase,
    private val cardDao: CardDao = database.cardDao(),
    private val revlogDao: RevlogDao = database.revlogDao(),
) {
    suspend fun getCard(cardId: Long): SchedulerCard? =
        cardDao.getById(cardId)?.toSchedulerCard()

    suspend fun insertCards(cards: List<CardInsertDraft>): List<Long> =
        if (cards.isEmpty()) {
            emptyList()
        } else {
            cardDao.insertCards(cards.map { it.toEntity() })
        }

    suspend fun getActiveCardsForWord(wordId: Long): List<SchedulerCard> =
        cardDao.getActiveCardsForWord(wordId).map { it.toSchedulerCard() }

    suspend fun deactivateCardsForWordKinds(
        wordId: Long,
        cardKinds: List<CardKind>,
    ): Int = if (cardKinds.isEmpty()) {
        0
    } else {
        cardDao.deactivateCardsForWordKinds(wordId, cardKinds.map { it.toStoredValue() })
    }

    suspend fun recordAnswer(
        cardId: Long,
        patch: SchedulerCardPatch,
        revlog: RevlogDraft,
    ) {
        require(cardId == revlog.cardId) { "cardId and revlog.cardId must match" }
        database.withTransaction {
            val updatedRows = cardDao.updateSchedule(
                id = cardId,
                typeCode = patch.type.code,
                queueCode = patch.queue.code,
                due = patch.due,
                intervalDays = patch.intervalDays,
                easeFactor = patch.easeFactor,
                reps = patch.reps,
                lapses = patch.lapses,
                remainingSteps = patch.remainingSteps,
                stability = patch.memoryState?.stability,
                difficulty = patch.memoryState?.difficulty,
                lastReviewDay = patch.lastReviewDay,
                lastReviewTime = patch.lastReviewAtEpochSeconds,
            )
            require(updatedRows == 1) { "Expected to update one card row, updated $updatedRows" }
            revlogDao.insert(revlog.toEntity())
        }
    }
}

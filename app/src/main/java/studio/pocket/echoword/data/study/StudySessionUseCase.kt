package studio.pocket.echoword.data.study

import studio.pocket.echoword.data.db.WordDao
import studio.pocket.echoword.data.db.WordEntity
import studio.pocket.echoword.data.repository.CardRepository
import studio.pocket.echoword.data.repository.QueueRepository
import studio.pocket.echoword.data.repository.QueuedCard
import studio.pocket.echoword.data.repository.RevlogRepository
import studio.pocket.echoword.scheduler.ReviewKind
import studio.pocket.echoword.scheduler.SchedulerConfig
import studio.pocket.echoword.scheduler.SchedulerTiming
import studio.pocket.echoword.scheduler.SchedulingStateMachine
import kotlin.math.max

class StudySessionUseCase(
    private val queueRepository: QueueRepository,
    private val cardRepository: CardRepository,
    private val revlogRepository: RevlogRepository,
    private val wordDao: WordDao,
    private val planner: StudyQueuePlanner = StudyQueuePlanner(),
    private val renderer: StudyCardRenderer = StudyCardRenderer(),
    private val stateMachine: SchedulingStateMachine = SchedulingStateMachine(),
) {
    suspend fun startSession(
        config: SchedulerConfig,
        timing: SchedulerTiming,
    ): StudySession {
        val dayStartEpochSeconds = timing.nextDayAtEpochSeconds - SECONDS_PER_DAY
        val reviewsDoneToday = revlogRepository.countReviewedBetweenByKind(
            startEpochSeconds = dayStartEpochSeconds,
            endEpochSeconds = timing.nextDayAtEpochSeconds,
            reviewKind = ReviewKind.Review,
        )
        val learningDoneToday = revlogRepository.countReviewedBetweenByKind(
            startEpochSeconds = dayStartEpochSeconds,
            endEpochSeconds = timing.nextDayAtEpochSeconds,
            reviewKind = ReviewKind.Learning,
        )
        val remainingReviews = max(config.reviewsPerDay - reviewsDoneToday, 0)
        val remainingNew = max(config.newPerDay - learningDoneToday, 0)

        val queued = planner.plan(
            intradayLearning = queueRepository.dueIntradayLearning(
                nowEpochSeconds = timing.nowEpochSeconds,
                limit = UNCAPPED_LEARNING_LIMIT,
            ),
            dayLearning = queueRepository.dueDayLearning(
                day = timing.daysElapsed,
                limit = UNCAPPED_LEARNING_LIMIT,
            ),
            reviews = queueRepository.dueReviews(
                day = timing.daysElapsed,
                limit = remainingReviews,
            ),
            newCards = queueRepository.newCards(limit = remainingNew),
            config = config,
        )
        val items = queued.mapNotNull { queuedCard ->
            val word = wordDao.getById(queuedCard.wordId) ?: return@mapNotNull null
            queuedCard.toStudyQueueItem(word)
        }

        return StudySession(
            config = config,
            stateMachine = stateMachine,
            answerRecorder = AnswerRecorder { cardId, patch, revlog ->
                cardRepository.recordAnswer(cardId, patch, revlog)
            },
            initialItems = items,
        )
    }

    private fun QueuedCard.toStudyQueueItem(wordEntity: WordEntity): StudyQueueItem {
        val word = StudyWord(
            id = wordEntity.id,
            word = wordEntity.word,
            phonetic = wordEntity.phonetic,
            meaningCn = wordEntity.meaningCn,
            meaningEn = wordEntity.meaningEn,
            example = wordEntity.example,
            cloze = wordEntity.cloze,
            audioUri = wordEntity.audioUri,
        )
        return StudyQueueItem(
            card = card,
            word = word,
            cardKind = cardKind,
            clozeOrdinal = clozeOrdinal,
            render = renderer.render(
                word = word,
                cardKind = cardKind,
                clozeOrdinal = clozeOrdinal,
            ),
        )
    }

    private companion object {
        private const val UNCAPPED_LEARNING_LIMIT = 1_000
        private const val SECONDS_PER_DAY = 86_400L
    }
}

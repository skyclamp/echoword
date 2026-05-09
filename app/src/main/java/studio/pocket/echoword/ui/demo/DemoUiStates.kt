package studio.pocket.echoword.ui.demo

import studio.pocket.echoword.scheduler.CardQueue
import studio.pocket.echoword.scheduler.CardType
import studio.pocket.echoword.scheduler.MemoryState
import studio.pocket.echoword.scheduler.Rating
import studio.pocket.echoword.scheduler.SchedulerCard
import studio.pocket.echoword.scheduler.SchedulerConfig
import studio.pocket.echoword.scheduler.SchedulerTiming
import studio.pocket.echoword.scheduler.SchedulingStateMachine
import studio.pocket.echoword.ui.model.AnswerButtonUiState
import studio.pocket.echoword.ui.model.HomeUiState
import studio.pocket.echoword.ui.model.ImportUiState
import studio.pocket.echoword.ui.model.SettingsUiState
import studio.pocket.echoword.ui.model.StudyCardUiState
import studio.pocket.echoword.ui.model.StudyUiState
import studio.pocket.echoword.ui.model.WordListUiState
import studio.pocket.echoword.ui.model.WordRowUiState

object DemoUiStates {
    private val scheduler = SchedulingStateMachine()
    private val config = SchedulerConfig(
        collectionCreatedAtEpochSeconds = 0,
        collectionTimezoneId = "UTC",
        newPerDay = 20,
        reviewsPerDay = 120,
        desiredRetention = 0.9,
    )
    private val timing = SchedulerTiming(
        nowEpochSeconds = 1_700_000_000,
        daysElapsed = 48,
        nextDayAtEpochSeconds = 1_700_035_200,
    )
    private val demoCard = SchedulerCard(
        id = 42,
        type = CardType.Review,
        queue = CardQueue.Review,
        due = 48,
        intervalDays = 5,
        easeFactor = 2_500,
        reps = 12,
        lapses = 1,
        remainingSteps = 0,
        memoryState = MemoryState(stability = 5.0, difficulty = 6.2),
        lastReviewDay = 43,
        lastReviewAtEpochSeconds = 1_699_568_000,
    )

    val home = HomeUiState(
        newDue = 18,
        reviewDue = 42,
        learningDue = 3,
        streakDays = 6,
        totalWords = 128,
        nextCardSummary = "abandon · 放弃，抛弃",
    )

    private val studyCard = StudyCardUiState(
        prompt = "abandon",
        pronunciation = "/əˈbændən/",
        answer = "放弃；抛弃；离弃",
        example = "She would never abandon her team before the final match.",
        cardKindLabel = "单词 → 释义",
        audioAvailable = true,
    )

    private val answerButtons = scheduler
        .previewAnswers(demoCard, config, timing)
        .values
        .sortedBy { it.rating.number }
        .map { preview ->
            AnswerButtonUiState(
                rating = preview.rating,
                label = preview.rating.toDisplayLabel(),
                intervalLabel = preview.intervalLabel,
            )
        }

    val studyQuestion = StudyUiState(
        card = studyCard,
        answerVisible = false,
        progressText = "第 7 张 / 今日 63 张",
        answerButtons = answerButtons,
    )

    val studyAnswer = studyQuestion.copy(answerVisible = true)

    val importSummary = ImportUiState(
        packageName = "cet4-core.zip",
        rowsImported = 96,
        cardsCreated = 384,
        audioFilesLinked = 88,
        issues = listOf(
            "第 17 行缺少例句，已跳过 Cloze 卡",
            "audio/abroad.mp3 未在 CSV 中引用",
        ),
    )

    val wordList = WordListUiState(
        rows = listOf(
            WordRowUiState("abandon", "放弃；抛弃", activeCards = 4, dueLabel = "今天"),
            WordRowUiState("brief", "简短的；摘要", activeCards = 4, dueLabel = "3 天后"),
            WordRowUiState("cloze", "完形填空", activeCards = 2, dueLabel = "学习中"),
        ),
    )

    val settings = SettingsUiState(
        newPerDay = config.newPerDay,
        reviewsPerDay = config.reviewsPerDay,
        desiredRetentionPercent = (config.desiredRetention * 100).toInt(),
        learnAheadMinutes = (config.learnAheadSeconds / 60).toInt(),
        sameWordBuryEnabled = config.sameWordBuryEnabled,
    )
}

private fun Rating.toDisplayLabel(): String = when (this) {
    Rating.Again -> "重来"
    Rating.Hard -> "困难"
    Rating.Good -> "良好"
    Rating.Easy -> "简单"
}

package studio.pocket.echoword.ui.model

import studio.pocket.echoword.scheduler.Rating

data class HomeUiState(
    val newDue: Int,
    val reviewDue: Int,
    val learningDue: Int,
    val streakDays: Int,
    val totalWords: Int,
    val nextCardSummary: String,
)

data class StudyUiState(
    val card: StudyCardUiState?,
    val answerVisible: Boolean,
    val progressText: String,
    val answerButtons: List<AnswerButtonUiState>,
)

data class StudyCardUiState(
    val prompt: String,
    val pronunciation: String?,
    val answer: String,
    val example: String,
    val cardKindLabel: String,
    val audioAvailable: Boolean,
)

data class AnswerButtonUiState(
    val rating: Rating,
    val label: String,
    val intervalLabel: String,
)

data class ImportUiState(
    val packageName: String,
    val rowsImported: Int,
    val cardsCreated: Int,
    val audioFilesLinked: Int,
    val issues: List<String>,
)

data class WordListUiState(
    val rows: List<WordRowUiState>,
)

data class WordRowUiState(
    val word: String,
    val meaning: String,
    val activeCards: Int,
    val dueLabel: String,
)

data class SettingsUiState(
    val newPerDay: Int,
    val reviewsPerDay: Int,
    val desiredRetentionPercent: Int,
    val learnAheadMinutes: Int,
    val sameWordBuryEnabled: Boolean,
)

package studio.pocket.echoword.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.pocket.echoword.AppContainer
import studio.pocket.echoword.data.importer.DuplicateMode
import studio.pocket.echoword.data.importer.VocabularyZipReader
import studio.pocket.echoword.data.study.StudyQueueItem
import studio.pocket.echoword.data.study.StudySession
import studio.pocket.echoword.scheduler.Rating
import studio.pocket.echoword.scheduler.SchedulerConfig
import studio.pocket.echoword.scheduler.SchedulerTiming
import studio.pocket.echoword.ui.demo.DemoUiStates
import studio.pocket.echoword.ui.model.AnswerButtonUiState
import studio.pocket.echoword.ui.model.HomeUiState
import studio.pocket.echoword.ui.model.ImportUiState
import studio.pocket.echoword.ui.model.SettingsUiState
import studio.pocket.echoword.ui.model.StudyCardUiState
import studio.pocket.echoword.ui.model.StudyUiState
import studio.pocket.echoword.ui.model.WordListUiState
import studio.pocket.echoword.ui.model.WordRowUiState
import java.io.ByteArrayInputStream

class EchoWordAppViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private var activeSession: StudySession? = null
    private var activeConfig: SchedulerConfig? = null
    private val _homeState = MutableStateFlow(DemoUiStates.home)
    val homeState: StateFlow<HomeUiState> = _homeState

    private val _studyState = MutableStateFlow(DemoUiStates.studyQuestion.copy(card = null, answerButtons = emptyList()))
    val studyState: StateFlow<StudyUiState> = _studyState

    private val _importState = MutableStateFlow(DemoUiStates.importSummary.copy(rowsImported = 0, cardsCreated = 0))
    val importState: StateFlow<ImportUiState> = _importState

    val wordListState: StateFlow<WordListUiState> = container.wordRepository
        .observeWordList()
        .map { words ->
            WordListUiState(
                rows = words.map { word ->
                    WordRowUiState(
                        word = word.word,
                        meaning = word.subtitle,
                        activeCards = word.activeCardCount,
                        dueLabel = word.nextDue?.let { "due $it" } ?: "未排程",
                    )
                },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WordListUiState(emptyList()))

    val settingsState: StateFlow<SettingsUiState> = container.settingsRepository.settings
        .map { settings ->
            SettingsUiState(
                newPerDay = settings.newPerDay,
                reviewsPerDay = settings.reviewsPerDay,
                desiredRetentionPercent = (settings.desiredRetention * 100).toInt(),
                learnAheadMinutes = (settings.learnAheadSeconds / 60).toInt(),
                sameWordBuryEnabled = settings.sameWordBuryEnabled,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DemoUiStates.settings)

    init {
        viewModelScope.launch {
            container.settingsRepository.initializeDefaults()
            loadSampleIfEmpty()
            refreshHome()
        }
    }

    fun startStudySession() {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            val config = settings.toSchedulerConfig()
            val timing = container.timingCalculator.timingFor(
                config = config,
                nowEpochSeconds = container.clock.nowEpochSeconds(),
            )
            activeSession = container.studySessionUseCase.startSession(config, timing)
            activeConfig = config
            renderCurrentStudyItem(answerVisible = false)
        }
    }

    fun showAnswer() {
        renderCurrentStudyItem(answerVisible = true)
    }

    fun answer(rating: Rating) {
        viewModelScope.launch {
            val session = activeSession ?: return@launch
            val config = activeConfig ?: container.settingsRepository.settings.first().toSchedulerConfig()
            val timing = container.timingCalculator.timingFor(
                config = config,
                nowEpochSeconds = container.clock.nowEpochSeconds(),
            )
            session.answerCurrent(
                rating = rating,
                timing = timing,
                takenMillis = 0,
            )
            renderCurrentStudyItem(answerVisible = false)
            refreshHome()
        }
    }

    fun loadSampleVocabulary() {
        viewModelScope.launch {
            loadSample()
            refreshHome()
        }
    }

    fun importZipPackage(
        zipBytes: ByteArray,
        duplicateMode: DuplicateMode,
    ) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            val plan = VocabularyZipReader().read(
                input = ByteArrayInputStream(zipBytes),
                duplicateMode = duplicateMode,
            )
            val summary = if (plan.issues.any { it.severity == studio.pocket.echoword.data.importer.ImportIssueSeverity.Error }) {
                plan.stagingSummary()
            } else {
                container.importRepository.commit(
                    plan = plan,
                    nowEpochSeconds = container.clock.nowEpochSeconds(),
                    desiredRetention = settings.desiredRetention,
                )
            }
            _importState.value = ImportUiState(
                packageName = "ZIP 词库",
                rowsImported = summary.importedRows,
                cardsCreated = summary.cardsCreated,
                audioFilesLinked = summary.audioFilesLinked,
                issues = summary.issues.map { it.message },
            )
            refreshHome()
        }
    }

    private suspend fun loadSampleIfEmpty() {
        if (container.database.wordDao().countWords() == 0) {
            loadSample()
        }
    }

    private suspend fun loadSample() {
        val settings = container.settingsRepository.settings.first()
        val plan = container.sampleVocabularySource.stageSample(DuplicateMode.Update)
        val summary = container.importRepository.commit(
            plan = plan,
            nowEpochSeconds = container.clock.nowEpochSeconds(),
            desiredRetention = settings.desiredRetention,
        )
        _importState.value = ImportUiState(
            packageName = "内置示例词库",
            rowsImported = summary.importedRows,
            cardsCreated = summary.cardsCreated,
            audioFilesLinked = summary.audioFilesLinked,
            issues = summary.issues.map { it.message },
        )
    }

    private suspend fun refreshHome() {
        val wordList = container.wordRepository.observeWordList().first()
        _homeState.value = HomeUiState(
            newDue = 0,
            reviewDue = 0,
            learningDue = 0,
            streakDays = 0,
            totalWords = wordList.size,
            nextCardSummary = wordList.firstOrNull()?.let { "${it.word} · ${it.subtitle}" } ?: "暂无词库",
        )
    }

    private fun renderCurrentStudyItem(answerVisible: Boolean) {
        val session = activeSession
        val item = session?.currentItem()
        if (session == null || item == null) {
            _studyState.value = StudyUiState(
                card = null,
                answerVisible = false,
                progressText = "本轮学习完成",
                answerButtons = emptyList(),
            )
            return
        }
        val config = activeConfig ?: return
        val timing = container.timingCalculator.timingFor(
            config = config,
            nowEpochSeconds = container.clock.nowEpochSeconds(),
        )
        _studyState.value = item.toStudyUiState(
            session = session,
            timing = timing,
            answerVisible = answerVisible,
            remaining = session.items().size,
        )
    }

    private fun StudyQueueItem.toStudyUiState(
        session: StudySession,
        timing: SchedulerTiming,
        answerVisible: Boolean,
        remaining: Int,
    ): StudyUiState = StudyUiState(
        card = StudyCardUiState(
            prompt = render.prompt,
            pronunciation = word.phonetic,
            answer = render.answer,
            example = render.example.orEmpty(),
            cardKindLabel = render.cardKindLabel,
            audioAvailable = render.audioUri != null,
        ),
        answerVisible = answerVisible,
        progressText = "本轮剩余 $remaining 张",
        answerButtons = session.answerButtons(this, timing).map { button ->
            AnswerButtonUiState(
                rating = button.rating,
                label = button.label,
                intervalLabel = button.intervalLabel,
            )
        },
    )
}

class EchoWordViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EchoWordAppViewModel::class.java)) {
            return EchoWordAppViewModel(container) as T
        }
        error("Unknown ViewModel class: ${modelClass.name}")
    }
}

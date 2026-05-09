package studio.pocket.echoword

import android.content.Context
import studio.pocket.echoword.data.db.EchoWordDatabase
import studio.pocket.echoword.data.importer.BundledSampleVocabularySource
import studio.pocket.echoword.data.importer.ImportAudioStorage
import studio.pocket.echoword.data.importer.VocabularyImportRepository
import studio.pocket.echoword.data.repository.CardRepository
import studio.pocket.echoword.data.repository.QueueRepository
import studio.pocket.echoword.data.repository.RevlogRepository
import studio.pocket.echoword.data.repository.WordRepository
import studio.pocket.echoword.data.settings.SchedulerSettingsRepository
import studio.pocket.echoword.data.study.StudySessionUseCase
import studio.pocket.echoword.scheduler.SchedulerTimingCalculator
import studio.pocket.echoword.scheduler.SystemSchedulerClock
import java.io.File

class AppContainer(
    context: Context,
) {
    private val appContext = context.applicationContext
    val clock = SystemSchedulerClock()
    val timingCalculator = SchedulerTimingCalculator()
    val database = EchoWordDatabase.create(appContext)
    val wordRepository = WordRepository(database.wordDao())
    val cardRepository = CardRepository(database)
    val queueRepository = QueueRepository(database.cardDao())
    val revlogRepository = RevlogRepository(database.revlogDao())
    val settingsRepository = SchedulerSettingsRepository(
        context = appContext,
        clock = clock,
    )
    val importRepository = VocabularyImportRepository(
        database = database,
        audioStorage = ImportAudioStorage(File(appContext.filesDir, "vocabulary")),
    )
    val sampleVocabularySource = BundledSampleVocabularySource(appContext.assets)
    val studySessionUseCase = StudySessionUseCase(
        queueRepository = queueRepository,
        cardRepository = cardRepository,
        revlogRepository = revlogRepository,
        wordDao = database.wordDao(),
    )
}

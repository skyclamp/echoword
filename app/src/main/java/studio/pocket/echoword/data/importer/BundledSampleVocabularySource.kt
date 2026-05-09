package studio.pocket.echoword.data.importer

import android.content.res.AssetManager
import java.nio.charset.StandardCharsets

class BundledSampleVocabularySource(
    private val assetManager: AssetManager,
    private val csvParser: VocabularyCsvParser = VocabularyCsvParser(),
) {
    fun stageSample(duplicateMode: DuplicateMode): ImportPlan {
        val csv = assetManager
            .open(SAMPLE_WORDS_PATH)
            .use { it.readBytes().toString(StandardCharsets.UTF_8) }
        val audioFiles = assetManager
            .list(SAMPLE_AUDIO_DIR)
            .orEmpty()
            .associate { filename ->
                val entryName = "audio/$filename"
                entryName to assetManager.open("$SAMPLE_AUDIO_DIR/$filename").use { it.readBytes() }
            }
        return csvParser.parse(
            csv = csv,
            duplicateMode = duplicateMode,
            audioEntries = audioFiles.keys,
            audioFiles = audioFiles,
        )
    }

    private companion object {
        private const val SAMPLE_WORDS_PATH = "sample/words.csv"
        private const val SAMPLE_AUDIO_DIR = "sample/audio"
    }
}

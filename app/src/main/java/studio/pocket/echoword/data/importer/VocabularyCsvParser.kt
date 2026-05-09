package studio.pocket.echoword.data.importer

import studio.pocket.echoword.scheduler.CardKind

class VocabularyCsvParser {
    fun parse(
        csv: String,
        duplicateMode: DuplicateMode,
        audioEntries: Set<String> = emptySet(),
        audioFiles: Map<String, ByteArray> = emptyMap(),
        planIssues: List<ImportIssue> = emptyList(),
    ): ImportPlan {
        val records = Rfc4180CsvParser.parse(csv)
        if (records.isEmpty()) {
            return ImportPlan(
                duplicateMode = duplicateMode,
                rows = emptyList(),
                audioFiles = audioFiles,
                issues = planIssues + ImportIssue(
                    severity = ImportIssueSeverity.Error,
                    message = "words.csv 为空",
                ),
            )
        }

        val headers = records.first().map { it.trim().lowercase() }
        val headerIndex = headers.withIndex().associate { it.value to it.index }
        if ("word" !in headerIndex) {
            return ImportPlan(
                duplicateMode = duplicateMode,
                rows = emptyList(),
                audioFiles = audioFiles,
                issues = planIssues + ImportIssue(
                    severity = ImportIssueSeverity.Error,
                    field = "word",
                    message = "words.csv 缺少 word 表头",
                ),
            )
        }

        val rows = records
            .drop(1)
            .mapIndexedNotNull { index, record ->
                if (record.all { it.isBlank() }) {
                    null
                } else {
                    parseRow(
                        rowNumber = index + 2,
                        record = record,
                        headerIndex = headerIndex,
                        audioEntries = audioEntries,
                    )
                }
            }

        val referencedAudio = rows.mapNotNull { it.audioEntryName }.toSet()
        val unreferencedAudioIssues = (audioEntries - referencedAudio).sorted().map { entry ->
            ImportIssue(
                severity = ImportIssueSeverity.Warning,
                message = "audio/ 中存在未引用文件：$entry",
            )
        }

        return ImportPlan(
            duplicateMode = duplicateMode,
            rows = rows,
            audioFiles = audioFiles.filterKeys { it in referencedAudio },
            issues = planIssues + unreferencedAudioIssues,
        )
    }

    private fun parseRow(
        rowNumber: Int,
        record: List<String>,
        headerIndex: Map<String, Int>,
        audioEntries: Set<String>,
    ): ImportRow {
        val issues = mutableListOf<ImportIssue>()
        val word = record.getField(headerIndex, "word").trim()
        val phonetic = record.getOptionalField(headerIndex, "phonetic")
        val meaningCn = record.getOptionalField(headerIndex, "meaning_cn")
        val meaningEn = record.getOptionalField(headerIndex, "meaning_en")
        val example = record.getOptionalField(headerIndex, "example")
        val cloze = record.getOptionalField(headerIndex, "cloze")
        val audioUri = record.getOptionalField(headerIndex, "audio_uri")
        val tags = record.getOptionalField(headerIndex, "tags")
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        if (word.isBlank()) {
            issues += ImportIssue(
                severity = ImportIssueSeverity.Error,
                rowNumber = rowNumber,
                field = "word",
                message = "word 不能为空",
            )
        }

        val normalizedAudio = audioUri?.let { normalizeAudioReference(it, rowNumber, issues) }
        val audioEntryName = normalizedAudio?.takeIf { entry ->
            if (entry in audioEntries) {
                true
            } else {
                issues += ImportIssue(
                    severity = ImportIssueSeverity.Warning,
                    rowNumber = rowNumber,
                    field = "audio_uri",
                    message = "CSV 引用的音频不存在：$entry",
                )
                false
            }
        }

        val clozeResult = ClozeParser.parse(cloze)
        issues += clozeResult.issues.map { it.copy(rowNumber = rowNumber) }

        val cardKeys = buildSet {
            if (word.isNotBlank() && (meaningCn != null || meaningEn != null)) {
                add(ImportCardKey(CardKind.WordToMeaning))
                add(ImportCardKey(CardKind.MeaningToWord))
            }
            if (word.isNotBlank() && audioEntryName != null) {
                add(ImportCardKey(CardKind.AudioToWord))
            }
            clozeResult.ordinals.forEach { ordinal ->
                add(ImportCardKey(CardKind.ClozeExample, clozeOrdinal = ordinal))
            }
        }

        if (word.isNotBlank() && cardKeys.isEmpty()) {
            issues += ImportIssue(
                severity = ImportIssueSeverity.Warning,
                rowNumber = rowNumber,
                message = "该行没有足够信息生成卡片",
            )
        }

        return ImportRow(
            rowNumber = rowNumber,
            word = word,
            phonetic = phonetic,
            meaningCn = meaningCn,
            meaningEn = meaningEn,
            example = example,
            cloze = cloze,
            audioUri = audioUri,
            tags = tags,
            audioEntryName = audioEntryName,
            cardKeys = cardKeys,
            issues = issues,
        )
    }

    private fun normalizeAudioReference(
        audioUri: String,
        rowNumber: Int,
        issues: MutableList<ImportIssue>,
    ): String? {
        val trimmed = audioUri.trim()
        val path = ZipEntryNameValidator.classify(trimmed)
        return if (path is ZipEntryPath.AudioFile) {
            path.normalizedName
        } else {
            issues += ImportIssue(
                severity = ImportIssueSeverity.Warning,
                rowNumber = rowNumber,
                field = "audio_uri",
                message = "audio_uri 必须引用 audio/ 下的文件：$audioUri",
            )
            null
        }
    }

    private fun List<String>.getField(
        headerIndex: Map<String, Int>,
        header: String,
    ): String = headerIndex[header]?.let { getOrNull(it) }.orEmpty()

    private fun List<String>.getOptionalField(
        headerIndex: Map<String, Int>,
        header: String,
    ): String? = getField(headerIndex, header).trim().ifEmpty { null }
}

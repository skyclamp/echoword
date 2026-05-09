package studio.pocket.echoword.data.importer

import studio.pocket.echoword.scheduler.CardKind

enum class DuplicateMode {
    Skip,
    Update,
    CreateDuplicate,
}

enum class ImportIssueSeverity {
    Warning,
    Error,
}

data class ImportIssue(
    val severity: ImportIssueSeverity,
    val rowNumber: Int? = null,
    val field: String? = null,
    val message: String,
)

data class ImportCardKey(
    val cardKind: CardKind,
    val clozeOrdinal: Int = 0,
) {
    init {
        if (cardKind == CardKind.ClozeExample) {
            require(clozeOrdinal > 0) { "clozeOrdinal must be positive for cloze cards" }
        } else {
            require(clozeOrdinal == 0) { "clozeOrdinal must be 0 for non-cloze cards" }
        }
    }
}

data class ImportRow(
    val rowNumber: Int,
    val word: String,
    val phonetic: String?,
    val meaningCn: String?,
    val meaningEn: String?,
    val example: String?,
    val cloze: String?,
    val audioUri: String?,
    val tags: List<String>,
    val audioEntryName: String?,
    val cardKeys: Set<ImportCardKey>,
    val issues: List<ImportIssue>,
) {
    val hasErrors: Boolean = issues.any { it.severity == ImportIssueSeverity.Error }
}

data class ImportPlan(
    val duplicateMode: DuplicateMode,
    val rows: List<ImportRow>,
    val audioFiles: Map<String, ByteArray>,
    val issues: List<ImportIssue>,
) {
    val allIssues: List<ImportIssue>
        get() = issues + rows.flatMap { it.issues }

    val validRows: List<ImportRow>
        get() = rows.filterNot { it.hasErrors }

    fun stagingSummary(): ImportSummary = ImportSummary(
        importedRows = validRows.size,
        skippedRows = 0,
        failedRows = rows.count { it.hasErrors },
        cardsCreated = validRows.sumOf { it.cardKeys.size },
        audioFilesLinked = validRows.count { it.audioEntryName != null },
        issues = allIssues,
    )
}

data class ImportSummary(
    val importedRows: Int,
    val skippedRows: Int,
    val failedRows: Int,
    val cardsCreated: Int,
    val audioFilesLinked: Int,
    val issues: List<ImportIssue>,
)

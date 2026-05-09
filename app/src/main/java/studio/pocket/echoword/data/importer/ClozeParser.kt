package studio.pocket.echoword.data.importer

object ClozeParser {
    private val ClozePattern = Regex("""\{\{c(\d+)::(.*?)\}\}""", setOf(RegexOption.DOT_MATCHES_ALL))

    fun parse(cloze: String?): ClozeParseResult {
        if (cloze.isNullOrBlank()) {
            return ClozeParseResult(ordinals = emptySet(), issues = emptyList())
        }

        val ordinals = linkedSetOf<Int>()
        val issues = mutableListOf<ImportIssue>()
        ClozePattern.findAll(cloze).forEach { match ->
            val ordinal = match.groupValues[1].toIntOrNull()
            val body = match.groupValues[2]
            if (ordinal == null || ordinal <= 0) {
                issues += ImportIssue(
                    severity = ImportIssueSeverity.Warning,
                    field = "cloze",
                    message = "忽略无效的 cloze 序号",
                )
            } else if ("::" in body) {
                issues += ImportIssue(
                    severity = ImportIssueSeverity.Warning,
                    field = "cloze",
                    message = "MVP 暂不支持 cloze hint，已跳过 c$ordinal",
                )
            } else {
                ordinals += ordinal
            }
        }

        return ClozeParseResult(
            ordinals = ordinals.toSortedSet(),
            issues = issues,
        )
    }
}

data class ClozeParseResult(
    val ordinals: Set<Int>,
    val issues: List<ImportIssue>,
)

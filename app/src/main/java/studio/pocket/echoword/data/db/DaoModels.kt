package studio.pocket.echoword.data.db

data class WordListRow(
    val id: Long,
    val word: String,
    val phonetic: String?,
    val meaningCn: String?,
    val meaningEn: String?,
    val activeCardCount: Int,
    val nextDue: Long?,
)

package studio.pocket.echoword.data.importer

object ZipEntryNameValidator {
    fun classify(rawName: String): ZipEntryPath {
        if (rawName.isBlank()) {
            return ZipEntryPath.Invalid("空 ZIP 路径")
        }
        if (rawName.any { it == '\\' || it == '\u0000' || it.isISOControl() }) {
            return ZipEntryPath.Invalid("ZIP 路径包含非法字符：$rawName")
        }
        if (rawName.startsWith("/")) {
            return ZipEntryPath.Invalid("ZIP 路径不能是绝对路径：$rawName")
        }
        val segments = rawName.split("/")
        if (segments.any { it == "." || it == ".." }) {
            return ZipEntryPath.Invalid("ZIP 路径不能包含 . 或 ..：$rawName")
        }
        return when {
            rawName == "words.csv" -> ZipEntryPath.WordsCsv
            rawName == "audio/" -> ZipEntryPath.AudioDirectory
            segments.size == 2 && segments[0] == "audio" && segments[1].isNotBlank() ->
                ZipEntryPath.AudioFile(rawName)
            segments.firstOrNull() == "audio" ->
                ZipEntryPath.Invalid("audio/ 下不允许嵌套目录：$rawName")
            else -> ZipEntryPath.Invalid("ZIP 顶层只允许 words.csv 和 audio/：$rawName")
        }
    }
}

sealed interface ZipEntryPath {
    data object WordsCsv : ZipEntryPath
    data object AudioDirectory : ZipEntryPath
    data class AudioFile(val normalizedName: String) : ZipEntryPath
    data class Invalid(val reason: String) : ZipEntryPath
}

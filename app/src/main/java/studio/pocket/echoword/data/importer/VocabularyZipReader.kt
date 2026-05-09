package studio.pocket.echoword.data.importer

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class VocabularyZipReader(
    private val csvParser: VocabularyCsvParser = VocabularyCsvParser(),
) {
    fun read(
        input: InputStream,
        duplicateMode: DuplicateMode,
    ): ImportPlan {
        val issues = mutableListOf<ImportIssue>()
        val seenEntries = mutableSetOf<String>()
        val audioFiles = linkedMapOf<String, ByteArray>()
        var wordsCsv: ByteArray? = null
        var totalBytes = 0L

        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val path = ZipEntryNameValidator.classify(entry.name)
                val normalizedName = when (path) {
                    ZipEntryPath.WordsCsv -> "words.csv"
                    ZipEntryPath.AudioDirectory -> "audio/"
                    is ZipEntryPath.AudioFile -> path.normalizedName
                    is ZipEntryPath.Invalid -> {
                        issues += ImportIssue(
                            severity = ImportIssueSeverity.Error,
                            message = path.reason,
                        )
                        zip.closeEntry()
                        continue
                    }
                }
                if (!seenEntries.add(normalizedName)) {
                    issues += ImportIssue(
                        severity = ImportIssueSeverity.Error,
                        message = "ZIP 中存在重复路径：$normalizedName",
                    )
                    zip.closeEntry()
                    continue
                }
                if (entry.isDirectory) {
                    if (path != ZipEntryPath.AudioDirectory) {
                        issues += ImportIssue(
                            severity = ImportIssueSeverity.Error,
                            message = "ZIP 中存在不允许的目录：${entry.name}",
                        )
                    }
                    zip.closeEntry()
                    continue
                }

                val bytes = zip.readEntryBytes(MAX_ENTRY_BYTES)
                totalBytes += bytes.size
                if (totalBytes > MAX_TOTAL_BYTES) {
                    issues += ImportIssue(
                        severity = ImportIssueSeverity.Error,
                        message = "ZIP 解压后超过大小限制",
                    )
                    zip.closeEntry()
                    continue
                }
                when (path) {
                    ZipEntryPath.WordsCsv -> wordsCsv = bytes
                    is ZipEntryPath.AudioFile -> audioFiles[normalizedName] = bytes
                    ZipEntryPath.AudioDirectory,
                    is ZipEntryPath.Invalid,
                    -> Unit
                }
                zip.closeEntry()
            }
        }

        val csvBytes = wordsCsv
        return if (csvBytes == null) {
            ImportPlan(
                duplicateMode = duplicateMode,
                rows = emptyList(),
                audioFiles = audioFiles,
                issues = issues + ImportIssue(
                    severity = ImportIssueSeverity.Error,
                    message = "ZIP 缺少根目录 words.csv",
                ),
            )
        } else {
            csvParser.parse(
                csv = csvBytes.toString(StandardCharsets.UTF_8),
                duplicateMode = duplicateMode,
                audioEntries = audioFiles.keys,
                audioFiles = audioFiles,
                planIssues = issues,
            )
        }
    }

    private fun ZipInputStream.readEntryBytes(maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = read(buffer)
            if (read == -1) {
                break
            }
            total += read
            if (total > maxBytes) {
                throw CsvParseException("ZIP entry exceeds size limit")
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private companion object {
        private const val MAX_ENTRY_BYTES = 20 * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 200L * 1024L * 1024L
    }
}

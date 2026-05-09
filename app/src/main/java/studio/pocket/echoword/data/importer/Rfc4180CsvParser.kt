package studio.pocket.echoword.data.importer

class CsvParseException(message: String) : IllegalArgumentException(message)

object Rfc4180CsvParser {
    fun parse(csv: String): List<List<String>> {
        val input = csv.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var lastWasDelimiter = false
        var index = 0

        fun finishField() {
            row += field.toString()
            field.clear()
            fieldStarted = false
            lastWasDelimiter = false
        }

        fun finishRow() {
            finishField()
            rows += row.toList()
            row.clear()
        }

        while (index < input.length) {
            val char = input[index]
            if (inQuotes) {
                when {
                    char == '"' && input.getOrNull(index + 1) == '"' -> {
                        field.append('"')
                        index += 2
                    }
                    char == '"' -> {
                        inQuotes = false
                        index += 1
                    }
                    else -> {
                        field.append(char)
                        index += 1
                    }
                }
            } else {
                when (char) {
                    '"' -> {
                        if (fieldStarted || field.isNotEmpty()) {
                            throw CsvParseException("Unexpected quote in unquoted field")
                        }
                        inQuotes = true
                        fieldStarted = true
                        index += 1
                    }
                    ',' -> {
                        finishField()
                        lastWasDelimiter = true
                        index += 1
                    }
                    '\r' -> {
                        finishRow()
                        if (input.getOrNull(index + 1) == '\n') {
                            index += 2
                        } else {
                            index += 1
                        }
                    }
                    '\n' -> {
                        finishRow()
                        index += 1
                    }
                    else -> {
                        fieldStarted = true
                        field.append(char)
                        index += 1
                    }
                }
            }
        }

        if (inQuotes) {
            throw CsvParseException("Unterminated quoted field")
        }
        if (fieldStarted || field.isNotEmpty() || row.isNotEmpty() || lastWasDelimiter) {
            finishField()
            rows += row.toList()
        }

        return rows
    }
}

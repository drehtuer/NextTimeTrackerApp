package de.drehtuer.nexttimetracker.domain

/** Marks a file as UTF-8. Spreadsheets need it to show umlauts correctly. */
internal const val BYTE_ORDER_MARK = "\uFEFF"

private const val SEPARATOR = ','
private const val QUOTE = '"'
private val VALUE_ENDS = charArrayOf(SEPARATOR, '\r', '\n')
private val NEEDS_QUOTES = VALUE_ENDS + QUOTE

/**
 * The rows of a CSV [text] as in RFC 4180, with or without a byte order mark. An empty line is a row with one empty
 * value. A quote that is never closed is an ordinary character, so that a damaged row does not swallow those after it.
 */
internal fun parseCsv(text: String): List<List<String>> = CsvParser(text.removePrefix(BYTE_ORDER_MARK)).rows()

/** One row with its line break, which [parseCsv] reads as the same [values]. */
internal fun csvRow(values: List<String>): String =
    values.joinToString(SEPARATOR.toString(), postfix = "\r\n", transform = ::csvValue)

private fun csvValue(value: String) =
    if (value.indexOfAny(NEEDS_QUOTES) < 0) value else "$QUOTE${value.replace("$QUOTE", "$QUOTE$QUOTE")}$QUOTE"

private class CsvParser(private val text: String) {
    private var position = 0

    fun rows(): List<List<String>> = buildList {
        while (position < text.length) add(row())
    }

    private fun row(): List<String> = buildList {
        add(value())
        while (skip(SEPARATOR)) add(value())
        skip('\r')
        skip('\n')
    }

    /** Text between a closing quote and the next separator is not allowed, but kept. */
    private fun value(): String = quoted().orEmpty() + unquoted()

    /** The value in quotes that starts here, or null, without moving on, if there is none. */
    private fun quoted(): String? {
        if (text.getOrNull(position) != QUOTE) return null
        val value = StringBuilder()
        var from = position + 1
        var quote = text.indexOf(QUOTE, from)
        while (quote >= 0 && text.getOrNull(quote + 1) == QUOTE) {
            value.append(text, from, quote + 1)
            from = quote + 2
            quote = text.indexOf(QUOTE, from)
        }
        if (quote < 0) return null
        position = quote + 1
        return value.append(text, from, quote).toString()
    }

    private fun unquoted(): String {
        val start = position
        position = text.indexOfAny(VALUE_ENDS, start).takeIf { it >= 0 } ?: text.length
        return text.substring(start, position)
    }

    private fun skip(char: Char): Boolean {
        val found = text.getOrNull(position) == char
        if (found) position++
        return found
    }
}

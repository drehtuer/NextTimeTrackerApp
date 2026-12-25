package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class CsvTest {
    private fun rows(vararg rows: List<String>) = rows.toList()

    @Test
    fun `values are separated by commas and can be empty`() {
        assertEquals(rows(listOf("a", "", "c", "")), parseCsv("a,,c,"))
        assertEquals(emptyList(), parseCsv(""))
    }

    @Test
    fun `a value in quotes can have commas, quotes and line breaks`() {
        assertEquals(rows(listOf("Work, office", "b")), parseCsv("\"Work, office\",b"))
        assertEquals(rows(listOf("say \"hi\"", "\"", "")), parseCsv("\"say \"\"hi\"\"\",\"\"\"\",\"\""))
        assertEquals(rows(listOf("a\r\nb\nc\rd", "e"), listOf("f")), parseCsv("\"a\r\nb\nc\rd\",e\nf"))
    }

    @Test
    fun `all three line endings end a row, with or without one at the end`() {
        val expected = rows(listOf("a", "b"), listOf("c"))

        listOf("\n", "\r\n", "\r").forEach { end ->
            assertEquals(expected, parseCsv("a,b${end}c"))
            assertEquals(expected, parseCsv("a,b${end}c$end"))
        }
    }

    @Test
    fun `an empty line is a row with one empty value`() {
        assertEquals(rows(listOf("a"), listOf(""), listOf("b")), parseCsv("a\r\n\r\nb"))
        assertEquals(rows(listOf("a"), listOf(""), listOf("b")), parseCsv("a\n\nb"))
    }

    @Test
    fun `a byte order mark is not part of the first value`() {
        assertEquals(rows(listOf("a")), parseCsv("\uFEFFa"))
        assertEquals(rows(listOf("a,b")), parseCsv("\uFEFF\"a,b\""))
        assertEquals(emptyList(), parseCsv("\uFEFF"))
    }

    @Test
    fun `an unclosed quote does not swallow the rows after it`() {
        assertEquals(rows(listOf("a", "\"b"), listOf("c", "d")), parseCsv("a,\"b\nc,d"))
        assertEquals(rows(listOf("\"a \"\"b\"\""), listOf("c")), parseCsv("\"a \"\"b\"\"\nc"))
        assertEquals(rows(listOf("\"")), parseCsv("\""))
    }

    @Test
    fun `quotes in the wrong place are kept`() {
        assertEquals(rows(listOf("a \"b\" c", "d")), parseCsv("a \"b\" c,d"))
        assertEquals(rows(listOf("ab", "c")), parseCsv("\"a\"b,c"))
    }

    @Test
    fun `only values that need them are written in quotes`() {
        assertEquals("a b,ä;'\r\n", csvRow(listOf("a b", "ä;'")))
        assertEquals("\"a,b\",\"\"\"\",\"\r\",\"\n\"\r\n", csvRow(listOf("a,b", "\"", "\r", "\n")))
    }

    @Test
    fun `what is written is read as the same values`() {
        val written = rows(
            listOf("Work, \"office\"", "", "a\r\nb", "\"", "\"\"", ","),
            listOf("Gärtnern", "🎸", " spaces ", "\t", "=1+1", ""),
        )

        assertEquals(written, parseCsv(written.joinToString("", transform = ::csvRow)))
    }
}

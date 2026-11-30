package app.octamobile.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.time.ZoneId

class CsvExportTest {
    @Test
    fun preserves_whitespace_and_quotes_while_mitigating_formulas() {
        assertEquals("\"  Projekt \"\"Nord\"\"  \"", TimeRules.escapeCsvCell("  Projekt \"Nord\"  "))
        assertEquals("\"'  =1+1 \"", TimeRules.escapeCsvCell("  =1+1 "))
        assertEquals("\"' \tName\"", TimeRules.escapeCsvCell(" \tName"))
        assertEquals("\"'\nName\"", TimeRules.escapeCsvCell("\nName"))
    }

    @Test
    fun missing_references_fail_instead_of_inventing_names() {
        val entry = TimeEntry(id = 1, activityId = 1, projectId = 2, startEpochMs = 1000, endEpochMs = 2000)
        val missingActivity = assertThrows(OctaTimeException::class.java) {
            TimeRules.csvForEntries(listOf(entry), emptyList(), emptyList(), ZoneId.of("UTC"))
        }
        val missingProject = assertThrows(OctaTimeException::class.java) {
            TimeRules.csvForEntries(listOf(entry), listOf(Activity(1, "A")), emptyList(), ZoneId.of("UTC"))
        }
        assertEquals("OM-TIME-EXPORT-002", missingActivity.code)
        assertEquals("OM-TIME-EXPORT-002", missingProject.code)
    }

    @Test
    fun writes_utf8_bom_and_propagates_write_failures() {
        val output = ByteArrayOutputStream()
        TimeRules.writeCsv(output, "Mobilität\n")
        assertEquals("\uFEFFMobilität\n", output.toByteArray().toString(Charsets.UTF_8))

        assertThrows(IOException::class.java) {
            TimeRules.writeCsv(object : OutputStream() {
                override fun write(value: Int) { throw IOException("write failed") }
            }, "text")
        }
    }

    @Test
    fun csv_starts_formula_injection_with_apostrophe() {
        assertTrue(TimeRules.escapeCsvCell("=SUM(A1:A2)").startsWith("\"'"))
        assertTrue(TimeRules.escapeCsvCell("+SUM(A1:A2)").startsWith("\"'"))
        assertTrue(TimeRules.escapeCsvCell("@SUM(A1:A2)").startsWith("\"'"))
        assertTrue(TimeRules.escapeCsvCell("-SUM(A1:A2)").startsWith("\"'"))
    }

    @Test
    fun csv_quotes_names_and_escapes_quotes() {
        val escaped = TimeRules.escapeCsvCell("""Projekt "Nord" """)
        assertTrue(escaped.contains("\"\"Nord\"\""))
    }

    @Test
    fun csv_contains_utf8_values_and_timezone_both() {
        val entries = listOf(
            TimeEntry(
                id = 1,
                activityId = 1,
                projectId = 1,
                startEpochMs = 1_767_000_000_000,
                endEpochMs = 1_767_003_600_000,
                uncertain = true,
            ),
        )
        val csv = TimeRules.csvForEntries(
            entries,
            listOf(Activity(1, "Entwicklung")),
            listOf(Project(1, "Mobilität")),
            ZoneId.of("Europe/Berlin"),
        )

        assertTrue(csv.contains("start_utc"))
        assertTrue(csv.contains("Entwicklung"))
        assertTrue(csv.contains("Mobilität"))
        assertTrue(csv.contains("+01:00") || csv.contains("+02:00"))
        assertFalse(csv.contains("=SUM"))
    }

    @Test
    fun csv_never_emits_plain_dangerous_unquoted_value() {
        val escaped = TimeRules.escapeCsvCell("=1+1")

        assertTrue(escaped.startsWith("\""))
        assertTrue(escaped.endsWith("\""))
        assertTrue(escaped.contains("'=1+1"))
    }
}

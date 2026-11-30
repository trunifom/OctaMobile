package app.octamobile.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeRulesTest {
    @Test
    fun elapsedUsesMonotonicTimeAndRejectsContradictoryOrMissingClocks() {
        val entry = TimeEntry(activityId = 1, projectId = null, startEpochMs = 100_000, startMonoMs = 5_000)
        assertEquals(2_000L, TimeRules.elapsedIfReliable(entry, 102_000, 7_000))
        assertNull(TimeRules.elapsedIfReliable(entry, 120_000, 7_000))
        assertNull(TimeRules.elapsedIfReliable(entry, 102_000, 4_000))
        assertNull(TimeRules.elapsedIfReliable(entry.copy(startMonoMs = null), 102_000, 7_000))
        assertNull(TimeRules.elapsedIfReliable(entry.copy(uncertain = true), 102_000, 7_000))
    }
    @Test
    fun names_reject_empty_long_and_accept_trimmed() {
        assertNotNull(TimeRules.validateName(""))
        assertNotNull(TimeRules.validateName(" ".repeat(3)))
        assertNotNull(TimeRules.validateName("x".repeat(81)))
        assertEquals("Entwicklung", " Entwicklung ".trim())
        assertNull(TimeRules.validateName(" Entwicklung "))
    }

    @Test
    fun clock_jump_is_detected_at_configured_tolerance() {
        assertFalse(TimeRules.isClockJump(10_000, 10_000))
        assertFalse(TimeRules.isClockJump(10_000, 14_999))
        assertFalse(TimeRules.isClockJump(10_000, 5_000))
        assertTrue(TimeRules.isClockJump(10_000, 4_999))
        assertTrue(TimeRules.isClockJump(20_000, 10_000, 5_000))
    }

    @Test
    fun interval_requires_positive_order_and_not_future() {
        assertNotNull(TimeRules.validateInterval(0, 1_000, 100_000))
        assertNotNull(TimeRules.validateInterval(10_000, 10_000, 100_000))
        assertNotNull(TimeRules.validateInterval(10_000, 9_000, 100_000))
        assertNotNull(TimeRules.validateInterval(10_000, 200_000, 100_000))
        assertNull(TimeRules.validateInterval(10_000, 20_000, 100_000))
    }

    @Test
    fun overlap_is_half_open_and_active_entry_overlaps_every_later_start() {
        assertFalse(TimeRules.intervalsOverlap(10_000, 20_000, 20_000, 30_000))
        assertTrue(TimeRules.intervalsOverlap(10_000, 20_001, 20_000, 30_000))
        assertTrue(TimeRules.intervalsOverlap(10_000, null, 20_000, 30_000))
        assertTrue(TimeRules.intervalsOverlap(15_000, 16_000, 10_000, null))
    }

    @Test
    fun utc_instant_is_unchanged_by_timezone_change() {
        val instant = Instant.parse("2026-11-29T21:55:16Z")
        val berlin = instant.atZone(ZoneId.of("Europe/Berlin"))
        val losAngeles = instant.atZone(ZoneId.of("America/Los_Angeles"))

        assertEquals(instant, berlin.toInstant())
        assertEquals(instant, losAngeles.toInstant())
        assertEquals(instant.toEpochMilli(), berlin.toInstant().toEpochMilli())
    }

    @Test
    fun dst_spring_jump_keeps_same_instants_for_wall_transition() {
        val berlin = ZoneId.of("Europe/Berlin")
        val before = ZonedDateTime.of(2026, 3, 29, 1, 30, 0, 0, berlin)
        val after = ZonedDateTime.of(2026, 3, 29, 3, 30, 0, 0, berlin)

        assertEquals(60 * 60 * 1_000L, after.toInstant().toEpochMilli() - before.toInstant().toEpochMilli())
    }

    @Test
    fun dst_fall_back_has_distinct_instant_ambiguity() {
        val berlin = ZoneId.of("Europe/Berlin")
        val earlier = ZonedDateTime.of(2026, 10, 25, 2, 30, 0, 0, berlin).withEarlierOffsetAtOverlap()
        val later = ZonedDateTime.of(2026, 10, 25, 2, 30, 0, 0, berlin).withLaterOffsetAtOverlap()

        assertTrue(later.toInstant().toEpochMilli() > earlier.toInstant().toEpochMilli())
    }
}

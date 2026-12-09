package com.example

import com.example.data.model.DailyActivity
import com.example.data.repository.FluentlyFirestoreRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakAndRepositoryLogicTest {

    @Test
    fun `computeNextStreak starts at 1 for brand new learner`() {
        val next = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "",
            currentStreakDays = 0L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(1L, next)
    }

    @Test
    fun `computeNextStreak keeps same streak when practicing again on same day`() {
        val next = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "2026-12-09",
            currentStreakDays = 7L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(7L, next)
    }

    @Test
    fun `computeNextStreak increments on consecutive day and across year rollover`() {
        val nextNormal = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "2026-12-08",
            currentStreakDays = 4L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(5L, nextNormal)

        val nextYearRollover = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "2026-12-31",
            currentStreakDays = 10L,
            todayDateKey = "2027-01-01"
        )
        assertEquals(11L, nextYearRollover)
    }

    @Test
    fun `computeNextStreak resets to 1 after gap of 2 or more days or malformed date`() {
        val afterGap = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "2026-12-06",
            currentStreakDays = 14L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(1L, afterGap)

        val afterMalformed = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "not-a-date",
            currentStreakDays = 9L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(1L, afterMalformed)
    }

    @Test
    fun `computeNextStreak caps streak at firestore rule maximum of 10000`() {
        val capped = FluentlyFirestoreRepository.computeNextStreak(
            lastPracticeDate = "2026-12-08",
            currentStreakDays = 10_000L,
            todayDateKey = "2026-12-09"
        )
        assertEquals(10_000L, capped)
    }

    @Test
    fun `findTodayActivity matches exact todayDateKey instead of picking yesterday`() {
        val yesterdayOnly = listOf(
            DailyActivity(id = "2026-12-08", dateKey = "2026-12-08", speakingMinutes = 25L)
        )
        assertNull(FluentlyFirestoreRepository.findTodayActivity(yesterdayOnly, "2026-12-09"))

        val withToday = yesterdayOnly + DailyActivity(
            id = "2026-12-09",
            dateKey = "2026-12-09",
            speakingMinutes = 12L
        )
        val found = FluentlyFirestoreRepository.findTodayActivity(withToday, "2026-12-09")
        assertEquals(12L, found?.speakingMinutes)
    }

    @Test
    fun `sanitizePreferenceUpdates strips mass-assignment keys and invalid enums`() {
        val maliciousUpdates = mapOf<String, Any>(
            "isAdmin" to true,
            "role" to "SUPERUSER",
            "userId" to "attacker_uid",
            "totalSessions" to 9999L,
            "createdAt" to "2020-01-01",
            "cefrLevel" to "Z9",
            "preferredAccent" to "FR",
            "correctionMode" to "HACK",
            "displayName" to "  Alice   ",
            "speakingSpeed" to 9.5,
            "dailyGoalMinutes" to 2L,
            "confidenceScore" to 150L,
            "darkThemeEnabled" to false
        )

        val sanitized = FluentlyFirestoreRepository.sanitizePreferenceUpdates(maliciousUpdates)

        assertFalse(sanitized.containsKey("isAdmin"))
        assertFalse(sanitized.containsKey("role"))
        assertFalse(sanitized.containsKey("userId"))
        assertFalse(sanitized.containsKey("totalSessions"))
        assertFalse(sanitized.containsKey("createdAt"))
        assertFalse(sanitized.containsKey("cefrLevel"))
        assertFalse(sanitized.containsKey("preferredAccent"))
        assertFalse(sanitized.containsKey("correctionMode"))

        assertEquals("Alice", sanitized["displayName"])
        assertEquals(1.5, sanitized["speakingSpeed"] as Double, 0.0001)
        assertEquals(5L, sanitized["dailyGoalMinutes"])
        assertEquals(100L, sanitized["confidenceScore"])
        assertEquals(false, sanitized["darkThemeEnabled"])
    }

    @Test
    fun `sanitizePreferenceUpdates normalizes valid enum codes and truncates long strings`() {
        val longName = "A".repeat(120)
        val updates = mapOf<String, Any>(
            "displayName" to longName,
            "cefrLevel" to "b2",
            "preferredAccent" to "uk",
            "correctionMode" to "strict"
        )
        val sanitized = FluentlyFirestoreRepository.sanitizePreferenceUpdates(updates)

        assertEquals(80, (sanitized["displayName"] as String).length)
        assertEquals("B2", sanitized["cefrLevel"])
        assertEquals("UK", sanitized["preferredAccent"])
        assertEquals("STRICT", sanitized["correctionMode"])
        assertTrue(sanitized.size == 4)
    }
}

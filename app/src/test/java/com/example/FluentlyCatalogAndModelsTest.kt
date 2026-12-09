package com.example

import com.example.data.catalog.FluentlyCatalog
import com.example.data.model.CefrLevel
import com.example.data.model.CorrectionMode
import com.example.data.model.EnglishAccent
import com.example.data.model.PracticeMode
import com.example.data.model.UserProfile
import com.example.data.model.VocabStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FluentlyCatalogAndModelsTest {

    @Test
    fun `catalog scenarios have unique ids and valid non-blank fields`() {
        val scenarios = FluentlyCatalog.scenarios
        assertEquals(12, scenarios.size)
        assertEquals(scenarios.size, scenarios.map { it.id }.distinct().size)
        scenarios.forEach { sc ->
            assertTrue(sc.title.isNotBlank())
            assertTrue(sc.aiRole.isNotBlank())
            assertTrue(sc.openingLine.isNotBlank())
            assertTrue(sc.keyVocabulary.isNotEmpty())
        }
    }

    @Test
    fun `pronunciation drills use speakable sentences without broken hyphenated syllables`() {
        val drills = FluentlyCatalog.pronunciationDrills
        assertEquals(drills.size, drills.map { it.id }.distinct().size)
        val stressDrill = drills.first { it.id == "drill_word_stress" }
        assertFalse(stressDrill.practiceSentence.contains("DE-vel-op-ment"))
        assertTrue(stressDrill.practiceSentence.contains("development"))
    }

    @Test
    fun `enum fromCode helpers fall back gracefully on unknown values`() {
        assertEquals(CefrLevel.B1, CefrLevel.fromCode("unknown"))
        assertEquals(CefrLevel.C1, CefrLevel.fromCode("c1"))
        assertEquals(EnglishAccent.US, EnglishAccent.fromCode(null))
        assertEquals(EnglishAccent.AU, EnglishAccent.fromCode("au"))
        assertEquals(CorrectionMode.GENTLE, CorrectionMode.fromCode("invalid"))
        assertEquals(PracticeMode.VOICE_CHAT, PracticeMode.fromCode(""))
        assertEquals(VocabStatus.NEW, VocabStatus.fromCode(null))
    }

    @Test
    fun `new UserProfile starts with 0 streakDays before first session`() {
        val profile = UserProfile()
        assertEquals(0L, profile.streakDays)
        assertEquals(0L, profile.totalSessions)
    }
}

package com.example

import com.example.data.ai.FluentlyAiService
import com.example.data.model.CefrLevel
import com.example.data.model.EnglishAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FluentlyAiServiceParserTest {

    private val aiService = FluentlyAiService()

    @Test
    fun `extractJsonObject strips markdown code fences cleanly`() {
        val raw = """
            ```json
            {"tutorReply": "Sounds great!", "fluencyScore": 85}
            ```
        """.trimIndent()
        val obj = aiService.extractJsonObject(raw)
        assertEquals("Sounds great!", obj.getString("tutorReply"))
        assertEquals(85, obj.getInt("fluencyScore"))
    }

    @Test(expected = IllegalStateException::class)
    fun `extractJsonObject throws on malformed non-json output`() {
        aiService.extractJsonObject("Sorry, I cannot respond right now.")
    }

    @Test
    fun `parseTutorTurnResult clamps scores and preserves original sentence`() {
        val json = """
            {
              "tutorReply": "Nice point! What made you choose remote work?",
              "hasGrammarIssues": true,
              "correctedSentence": "I really like working remotely.",
              "naturalExpression": "I'm a big fan of remote work.",
              "grammarExplanation": "Avoid 'very like' before verbs.",
              "pronunciationScore": 140,
              "stressAndRhythmTip": "Stress 'REALLY' and 're-MOTE-ly'.",
              "clarityNote": "Clear phrasing overall.",
              "difficultWords": ["remotely", "", "comfortable"],
              "practicePhrase": "I'm a big fan of remote work.",
              "fluencyScore": -5,
              "grammarScore": 78,
              "coachingHint": "Mention how you stay focused at home.",
              "suggestedVocab": [
                {
                  "word": "a big fan of",
                  "meaningEn": "Really liking something",
                  "meaningId": "Sangat menyukai sesuatu",
                  "exampleSentence": "I'm a big fan of morning walks.",
                  "ipa": "/ə bɪɡ fæn əv/",
                  "synonyms": ["really into", "fond of"],
                  "cefrLevel": "B1"
                },
                {
                  "word": "   ",
                  "meaningEn": "Blank word should be filtered"
                }
              ]
            }
        """.trimIndent()

        val result = aiService.parseTutorTurnResult(json, "I very like work remote.")
        assertEquals("Nice point! What made you choose remote work?", result.tutorReply)
        assertEquals("I very like work remote.", result.grammarFeedback.originalSentence)
        assertEquals(100, result.pronunciationEstimate.overallScore)
        assertEquals(0, result.fluencyScore)
        assertEquals(78, result.grammarScore)
        assertEquals(listOf("remotely", "comfortable"), result.pronunciationEstimate.difficultWords)
        assertEquals(1, result.suggestedVocab.size)
        assertEquals("a big fan of", result.suggestedVocab.first().word)
    }

    @Test
    fun `parseListeningExercise clamps out-of-range answer index and handles valid payload`() {
        val json = """
            {
              "title": "Standup Sync",
              "script": "Morning team! I wrapped up the login screen yesterday and I'm moving to API tests today.",
              "comprehensionQuestion": "What is the speaker working on today?",
              "options": ["Login screen", "API tests", "Database migration", "Design review"],
              "correctOptionIndex": 99,
              "keyPhrases": ["wrapped up", "moving to"]
            }
        """.trimIndent()

        val ex = aiService.parseListeningExercise(json, CefrLevel.B1, EnglishAccent.US)
        assertEquals("Standup Sync", ex.title)
        assertEquals(4, ex.options.size)
        assertEquals(3, ex.correctOptionIndex)
        assertEquals(EnglishAccent.US, ex.accent)
    }

    @Test(expected = IllegalStateException::class)
    fun `parseListeningExercise rejects incomplete options`() {
        val json = """
            {
              "title": "Broken",
              "script": "Hello world.",
              "comprehensionQuestion": "Who spoke?",
              "options": ["Only one option"]
            }
        """.trimIndent()
        aiService.parseListeningExercise(json, CefrLevel.A2, EnglishAccent.UK)
    }

    @Test
    fun `parseAssessmentResult and parseVocabularyPack handle valid payloads`() {
        val assessJson = """
            {
              "estimatedCefr": "B2",
              "fluencyScore": 80,
              "grammarScore": 76,
              "vocabularyScore": 82,
              "strengths": ["Clear ideas", "Good connectors"],
              "focusAreas": ["Article usage"],
              "recommendedGoal": "Practice executive presentations"
            }
        """.trimIndent()
        val assessment = aiService.parseAssessmentResult(assessJson)
        assertEquals(CefrLevel.B2, assessment.estimatedCefr)
        assertEquals(80, assessment.fluencyScore)
        assertEquals(2, assessment.strengths.size)

        val vocabJson = """
            {
              "items": [
                {
                  "word": "touch base",
                  "meaningEn": "Briefly reconnect",
                  "meaningId": "Kontak singkat untuk update",
                  "exampleSentence": "Let's touch base tomorrow.",
                  "ipa": "/tʌtʃ beɪs/",
                  "synonyms": ["check in", "follow up"],
                  "cefrLevel": "B2"
                }
              ]
            }
        """.trimIndent()
        val pack = aiService.parseVocabularyPack(vocabJson)
        assertEquals(1, pack.size)
        assertTrue(pack.first().synonyms.contains("check in"))
    }
}

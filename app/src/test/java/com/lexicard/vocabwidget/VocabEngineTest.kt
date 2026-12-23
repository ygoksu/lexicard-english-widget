package com.lexicard.vocabwidget

import com.lexicard.vocabwidget.data.SpacedRepetitionEngine
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.LevelFilter
import com.lexicard.vocabwidget.model.SentenceFormatter
import com.lexicard.vocabwidget.model.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class VocabEngineTest {

    private fun loadDatasetFromAssets(): String {
        val candidates = listOf(
            File("src/main/assets/words.json"),
            File("app/src/main/assets/words.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("words.json not found in expected paths")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun `dataset has 200 B2 and C1 words with valid highlighted sentences`() {
        val words = VocabRepository.parseWordsJson(loadDatasetFromAssets())
        assertEquals(200, words.size)
        assertEquals(100, words.count { it.level == "B2" })
        assertEquals(100, words.count { it.level == "C1" })

        for (w in words) {
            assertTrue("Missing Turkish meaning for ${w.word}", w.meaningTr.isNotBlank())
            val html = SentenceFormatter.formatHighlightedHtml(
                sentence = w.exampleEn,
                highlightTarget = w.highlight,
                fallbackWord = w.word
            )
            assertTrue(
                "Expected highlighted HTML tag in sentence for ${w.word}: $html",
                html.contains("<b><font color=\"#FBBF24\">")
            )
        }
    }

    @Test
    fun `spaced repetition excludes KNOWN words and prioritizes LEARNING words`() {
        val words = VocabRepository.parseWordsJson(loadDatasetFromAssets()).take(10)
        val statuses = mutableMapOf<String, WordStatus>()
        statuses[words[0].id] = WordStatus.KNOWN
        statuses[words[1].id] = WordStatus.LEARNING

        val rng = Random(42)
        var learningHits = 0
        repeat(200) {
            val picked = SpacedRepetitionEngine.pickNextWord(
                allWords = words,
                statuses = statuses,
                levelFilter = LevelFilter.ALL,
                excludeWordId = null,
                random = rng
            )
            assertNotNull(picked)
            assertTrue("Should never pick KNOWN word", picked!!.id != words[0].id)
            if (picked.id == words[1].id) {
                learningHits++
            }
        }
        assertTrue(
            "LEARNING word should be prioritized roughly ~65% of the time, got $learningHits/200",
            learningHits in 105..155
        )
    }

    @Test
    fun `returns null when all filtered words are marked KNOWN`() {
        val words = VocabRepository.parseWordsJson(loadDatasetFromAssets())
        val allB2Known = words.filter { it.level == "B2" }.associate { it.id to WordStatus.KNOWN }

        val pickedB2 = SpacedRepetitionEngine.pickNextWord(
            allWords = words,
            statuses = allB2Known,
            levelFilter = LevelFilter.B2
        )
        assertNull(pickedB2)

        val pickedC1 = SpacedRepetitionEngine.pickNextWord(
            allWords = words,
            statuses = allB2Known,
            levelFilter = LevelFilter.C1
        )
        assertNotNull(pickedC1)
        assertEquals("C1", pickedC1!!.level)
    }
}

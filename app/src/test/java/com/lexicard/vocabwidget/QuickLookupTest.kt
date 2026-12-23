package com.lexicard.vocabwidget

import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.SentenceFormatter
import com.lexicard.vocabwidget.sync.QuickLookup
import org.junit.Assert.*
import org.junit.Test

class QuickLookupTest {
    private val noNetwork: (String) -> String = { error("Unexpected request: $it") }

    @Test fun offlineShed() {
        val w = QuickLookup.lookup("  ShEd ", noNetwork, noNetwork)!!
        assertTrue(w.meaningTr.startsWith("Dökmek"))
        assertTrue(w.exampleTr.contains("döker"))
        assertTrue(SentenceFormatter.formatHighlightedHtml(w.exampleEn, w.highlight).contains(">shed<"))
        assertTrue(w.isCustom)
    }

    @Test fun rejectBadInputBeforeNetwork() {
        for (text in listOf("", "a/b", "two words", "123", "a".repeat(49))) {
            assertNull(QuickLookup.lookup(text, noNetwork, noNetwork))
        }
    }

    private val entry = """[{"phonetics":[{"text":"/test/"}],"meanings":[{"partOfSpeech":"verb",
        "definitions":[{"definition":"The wrong sense","example":"Several tests were performed."},
        {"definition":"To check","example":"We test our code."}]}]}]"""

    @Test fun matchingExampleAndDefinitionStayTogether() {
        val w = QuickLookup.lookup("TEST", { entry }, {
            when(it) {
                "To check" -> "Kontrol etmek"
                "We test our code." -> "Kodumuzu test ederiz."
                else -> error(it)
            }
        })!!
        assertEquals("/test/", w.ipa)
        assertEquals("Kontrol etmek", w.meaningTr)
        assertEquals(w, VocabRepository.parseWordsJson(VocabRepository.serializeWordsJson(listOf(w)), true).single())
    }

    @Test fun noIncompleteCardOnTranslationFailure() {
        assertNull(QuickLookup.lookup("test", { entry }, { "" }))
    }

    @Test fun useDirectBilingualExampleWhenDictionaryHasNone() {
        val w = QuickLookup.lookup("test", { url ->
            if ("tatoeba" in url) """{"data":[{"id":1,"text":"We test it.","translations":[
              {"id":2,"lang":"tur","text":"Onu test ediyoruz.","is_direct":true}]}]}"""
            else entry.replace("We test our code.", "")
        }, { "denemek" })!!
        assertEquals("Onu test ediyoruz.", w.exampleTr)
        assertTrue(w.source.contains("Tatoeba #1"))
    }

    @Test fun reuseExistingCardRegardlessOfCase() {
        val card = QuickLookup.lookup("shed", noNetwork, noNetwork)!!.copy(id = "original")
        assertSame(card, VocabRepository.findWord(listOf(card), " SHED "))
        assertNull(VocabRepository.findWord(listOf(card), "she"))
    }
}

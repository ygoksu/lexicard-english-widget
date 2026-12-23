package com.lexicard.vocabwidget.sync

import com.lexicard.vocabwidget.model.VocabWord
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object QuickLookup {
    private val valid = Regex("[a-z]+(?:['-][a-z]+)*")
    fun normalize(raw: String) = raw.trim().lowercase().replace('’', '\'')
        .takeIf { it.length in 1..48 && valid.matches(it) }

    private fun JSONArray.objects() = (0 until length()).mapNotNull { optJSONObject(it) }
    private fun JSONObject.items(key: String) = optJSONArray(key)?.objects().orEmpty()
    private fun JSONObject.value(key: String) = if (isNull(key)) "" else optString(key).trim()

    fun lookup(raw: String, get: (String) -> String = WeeklyWordSyncManager::httpGet,
               translate: (String) -> String = WeeklyWordSyncManager::translateEnToTr): VocabWord? {
        val word = normalize(raw) ?: return null
        val title = word.replaceFirstChar { it.uppercase() }
        // A local sense for this ambiguous word avoids mixing a noun and a verb.
        if (word == "shed") return VocabWord("quick_shed", title, "B2", "Fiil (v.)",
            "/ʃed/", "Dökmek (yaprak, tüy veya gözyaşı)",
            "Most trees shed their leaves in autumn.", word,
            "Çoğu ağaç sonbaharda yapraklarını döker.", true)

        val query = URLEncoder.encode(word, "UTF-8")
        val entries = try {
            JSONArray(get("https://api.dictionaryapi.dev/api/v2/entries/en/$query")).objects()
        } catch (_: java.io.FileNotFoundException) { return null }
        val token = Regex("(?<![a-z'-])" + Regex.escape(word) + "(?![a-z'-])", RegexOption.IGNORE_CASE)
        data class Sense(val ipa: String, val pos: String, val definition: String, val example: String)
        val senses = entries.flatMap { entry ->
            val ipa = entry.value("phonetic").ifBlank {
                entry.items("phonetics").map { it.value("text") }.firstOrNull { it.isNotBlank() }.orEmpty()
            }
            entry.items("meanings").flatMap { meaning ->
                meaning.items("definitions").map { d ->
                    Sense(ipa, meaning.value("partOfSpeech"), d.value("definition"), d.value("example"))
                }
            }
        }.filter { it.definition.isNotBlank() }
        val sense = senses.firstOrNull { it.example.length in 9..145 &&
            it.example.split(" ").size >= 3 && token.containsMatchIn(it.example) }
        val ipa: String
        val pos: String
        val en: String
        val tr: String
        val meaning: String
        val source: String
        if (sense != null) {
            ipa = sense.ipa
            pos = when (sense.pos) {
                "verb" -> "Fiil (v.)"
                "noun" -> "İsim (n.)"
                "adjective" -> "Sıfat (adj.)"
                "adverb" -> "Zarf (adv.)"
                else -> "Kelime"
            }
            en = sense.example
            meaning = translate(sense.definition).trim()
            tr = translate(en).trim()
            if (meaning.equals(sense.definition, true)) return null
            source = "Free Dictionary API · en.wiktionary.org/wiki/$word · CC BY-SA 3.0 · Otomatik çeviri"
        } else {
            if (senses.isEmpty()) return null
            val root = JSONObject(get("https://api.tatoeba.org/v1/sentences?lang=eng&q=$query&trans%3Alang=tur&showtrans=matching&limit=10&sort=relevance"))
            val pair = root.items("data").firstNotNullOfOrNull { row ->
                val text = row.value("text")
                if (row.optBoolean("is_unapproved") || text.length !in 8..145 || !token.containsMatchIn(text)) null
                else row.items("translations").firstOrNull {
                    it.value("lang") == "tur" && it.optBoolean("is_direct") &&
                        !it.optBoolean("is_unapproved") && it.value("text").isNotEmpty()
                }?.let { row to it }
            } ?: return null
            en = pair.first.value("text")
            tr = pair.second.value("text")
            ipa = senses.first().ipa
            pos = "Kelime"
            meaning = translate(word).trim()
            source = pair.toList().joinToString("\n") {
                "Tatoeba #${it.optLong("id")} · ${it.value("owner")} · ${it.value("license")}"
            }
        }
        if (meaning.isBlank() || meaning.equals(word, true) || tr.isBlank() || tr.equals(en, true)) return null
        return VocabWord("quick_$word", title, if (word.length >= 8) "C1" else "B2",
            pos, ipa, meaning, en, word, tr, true, source)
    }
}

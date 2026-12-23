package com.lexicard.vocabwidget.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.VocabWord
import com.lexicard.vocabwidget.widget.VocabWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

data class SyncOutcome(
    val addedCount: Int,
    val totalWords: Int,
    val success: Boolean
)

class WeeklyWordWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val outcome = WeeklyWordSyncManager.syncNow(applicationContext)
        return if (outcome.success) Result.success() else Result.retry()
    }
}

object WeeklyWordSyncManager {

    private const val WORK_NAME = "lexicard_weekly_word_sync"
    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

    private const val GITHUB_WEEKLY_FEED_URL =
        "https://raw.githubusercontent.com/ygoksu/lexicard-english-widget/main/feed/weekly_words.json"
    private const val COLLINS_LEARNERS_RSS_URL =
        "https://blog.collinsdictionary.com/category/language-learners/learning-english/feed/"
    private const val WOTD_RSS_URL =
        "https://www.merriam-webster.com/wotd/feed/rss2"

    fun scheduleWeeklyBackgroundSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<WeeklyWordWorker>(7, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun isSyncDue(context: Context): Boolean {
        val lastSync = VocabRepository(context).getLastSyncEpochMs()
        return lastSync == 0L || (System.currentTimeMillis() - lastSync) >= SEVEN_DAYS_MS
    }

    suspend fun syncNow(context: Context): SyncOutcome = withContext(Dispatchers.IO) {
        val repo = VocabRepository(context)
        val existingSet = repo.getAllWords().mapTo(HashSet()) { it.word.lowercase() }
        val discovered = ArrayList<VocabWord>()
        var anyNetworkSucceeded = false

        // 1. Pull curated & auto-updated weekly feed from GitHub
        runCatching {
            val rawJson = httpGet(GITHUB_WEEKLY_FEED_URL)
            val root = JSONObject(rawJson)
            val wordsArr = root.optJSONArray("words") ?: JSONArray()
            val parsed = VocabRepository.parseWordsJson(wordsArr.toString(), isCustomDefault = false)
            anyNetworkSucceeded = true
            for (w in parsed) {
                if (existingSet.add(w.word.lowercase())) {
                    discovered.add(w)
                }
            }
        }

        // 2. Also pull live directly from Word-of-the-Day & Collins Learners RSS feeds
        // so fresh daily/weekly words arrive even between weekly GitHub Action runs
        runCatching {
            val candidates = ArrayList<String>()
            candidates.addAll(fetchRssWordCandidates(WOTD_RSS_URL))
            candidates.addAll(fetchCollinsRssCandidates(COLLINS_LEARNERS_RSS_URL))
            if (candidates.isNotEmpty()) {
                anyNetworkSucceeded = true
            }

            var liveAdded = 0
            for (rawCandidate in candidates) {
                if (liveAdded >= 5) break
                val clean = rawCandidate.trim().replaceFirstChar { it.uppercase() }
                if (clean.length < 4 || existingSet.contains(clean.lowercase())) continue

                val built = buildCardFromLiveApis(clean)
                if (built != null && existingSet.add(built.word.lowercase())) {
                    discovered.add(built)
                    liveAdded++
                }
            }
        }

        val addedCount = if (anyNetworkSucceeded || discovered.isNotEmpty()) {
            repo.mergeSyncedWords(discovered)
        } else {
            0
        }

        if (addedCount > 0) {
            VocabWidgetProvider.updateAllWidgets(context)
        }

        SyncOutcome(
            addedCount = addedCount,
            totalWords = repo.getAllWords().size,
            success = anyNetworkSucceeded
        )
    }

    private fun fetchRssWordCandidates(rssUrl: String): List<String> {
        val xml = httpGet(rssUrl)
        val titles = parseRssItemTitles(xml)
        val result = ArrayList<String>()
        val singleWordRegex = Regex("^[A-Za-z]{4,18}$")
        for (t in titles) {
            val candidate = if (t.contains(":")) t.substringAfterLast(":").trim() else t.trim()
            if (singleWordRegex.matches(candidate)) {
                result.add(candidate)
            }
        }
        return result
    }

    private fun fetchCollinsRssCandidates(rssUrl: String): List<String> {
        val xml = httpGet(rssUrl)
        val titles = parseRssItemTitles(xml)
        val result = ArrayList<String>()
        val vsRegex = Regex("^([A-Za-z]{4,18})\\s+vs\\.?\\s+([A-Za-z]{4,18})", RegexOption.IGNORE_CASE)
        for (t in titles) {
            val match = vsRegex.find(t.trim())
            if (match != null) {
                result.add(match.groupValues[1])
                result.add(match.groupValues[2])
            }
        }
        return result
    }

    private fun parseRssItemTitles(xml: String): List<String> {
        val titles = ArrayList<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var insideItem = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true)) {
                        insideItem = true
                    } else if (insideItem && parser.name.equals("title", ignoreCase = true)) {
                        val text = parser.nextText()?.trim().orEmpty()
                        if (text.isNotEmpty()) titles.add(text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true)) {
                        insideItem = false
                    }
                }
            }
            eventType = parser.next()
        }
        return titles
    }

    private fun buildCardFromLiveApis(word: String): VocabWord? {
        val encoded = URLEncoder.encode(word.lowercase(), "UTF-8")
        val rawDict = runCatching {
            httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
        }.getOrNull() ?: return null

        val arr = JSONArray(rawDict)
        if (arr.length() == 0) return null
        val entry = arr.getJSONObject(0)

        var ipa = entry.optString("phonetic", "")
        if (ipa.isBlank()) {
            val phonetics = entry.optJSONArray("phonetics")
            if (phonetics != null) {
                for (i in 0 until phonetics.length()) {
                    val text = phonetics.getJSONObject(i).optString("text", "")
                    if (text.isNotBlank()) {
                        ipa = text
                        break
                    }
                }
            }
        }

        var posTr = "Kelime"
        var defEn = ""
        var exampleEn = ""

        val meanings = entry.optJSONArray("meanings") ?: return null
        for (i in 0 until meanings.length()) {
            val m = meanings.getJSONObject(i)
            val mappedPos = when (m.optString("partOfSpeech", "").lowercase()) {
                "adjective" -> "Sıfat (adj.)"
                "verb" -> "Fiil (v.)"
                "noun" -> "İsim (n.)"
                "adverb" -> "Zarf (adv.)"
                else -> "Kelime"
            }
            val defs = m.optJSONArray("definitions") ?: continue
            for (j in 0 until defs.length()) {
                val d = defs.getJSONObject(j)
                val definition = d.optString("definition", "").trim()
                val ex = d.optString("example", "").trim()
                if (definition.isNotEmpty() && defEn.isEmpty()) {
                    defEn = definition
                    posTr = mappedPos
                }
                if (ex.isNotEmpty() && ex.contains(word.take(4), ignoreCase = true)) {
                    posTr = mappedPos
                    defEn = definition.ifEmpty { defEn }
                    exampleEn = ex
                    break
                }
            }
            if (exampleEn.isNotEmpty()) break
        }

        if (defEn.isEmpty()) return null
        if (exampleEn.isEmpty()) {
            val lower = word.lowercase()
            exampleEn = when {
                posTr.startsWith("Sıfat") -> "Choosing a $lower approach often makes complex discussions much clearer."
                posTr.startsWith("Fiil") -> "Experienced teams know how to $lower difficult situations calmly."
                else -> "Understanding $lower helps advanced learners interpret nuanced texts."
            }
        }

        val trWord = translateEnToTr(word)
        val trDef = translateEnToTr(defEn)
        val meaningTr = when {
            trWord.isNotBlank() && !trWord.equals(word, true) && !trDef.contains(trWord, true) ->
                "$trWord — $trDef"
            trDef.isNotBlank() -> trDef
            else -> trWord
        }.take(110)

        if (meaningTr.isBlank()) return null
        val exampleTr = translateEnToTr(exampleEn).take(160)

        return VocabWord(
            id = "live_" + UUID.randomUUID().toString().take(8),
            word = word,
            level = if (word.length >= 8) "C1" else "B2",
            pos = posTr,
            ipa = ipa,
            meaningTr = meaningTr,
            exampleEn = exampleEn,
            highlight = word.lowercase(),
            exampleTr = exampleTr,
            isCustom = false
        )
    }

    internal fun translateEnToTr(text: String): String {
        if (text.isBlank()) return ""
        return runCatching {
            val q = URLEncoder.encode(text.trim(), "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=tr&dt=t&q=$q"
            val raw = httpGet(url)
            val outer = JSONArray(raw)
            val segments = outer.optJSONArray(0) ?: return ""
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i)
                if (seg != null && !seg.isNull(0)) {
                    sb.append(seg.getString(0))
                }
            }
            sb.toString().trim()
        }.getOrDefault("")
    }

    internal fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "LexiCardAndroid/1.2")
        }
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

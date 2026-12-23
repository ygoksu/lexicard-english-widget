package com.lexicard.vocabwidget.data

import android.content.Context
import android.content.SharedPreferences
import com.lexicard.vocabwidget.model.LevelFilter
import com.lexicard.vocabwidget.model.VocabStats
import com.lexicard.vocabwidget.model.VocabWord
import com.lexicard.vocabwidget.model.WordStatus
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

class VocabRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedBuiltInWords: List<VocabWord>? = null

    fun getAllWords(): List<VocabWord> {
        val builtIn = cachedBuiltInWords ?: loadBuiltInWords().also { cachedBuiltInWords = it }
        val synced = loadSyncedWords()
        val custom = loadCustomWords()

        val seenWords = HashSet<String>(builtIn.size + synced.size + custom.size)
        val combined = ArrayList<VocabWord>(builtIn.size + synced.size + custom.size)
        for (item in custom + synced + builtIn) {
            if (seenWords.add(item.word.lowercase())) {
                combined.add(item)
            }
        }
        return combined
    }

    private fun loadBuiltInWords(): List<VocabWord> {
        return try {
            val jsonStr = context.assets.open("words.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            parseWordsJson(jsonStr, isCustomDefault = false)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun loadCustomWords(): List<VocabWord> {
        val raw = prefs.getString(KEY_CUSTOM_WORDS, null) ?: return emptyList()
        return try {
            parseWordsJson(raw, isCustomDefault = true)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun loadSyncedWords(): List<VocabWord> {
        val raw = prefs.getString(KEY_SYNCED_WORDS, null) ?: return emptyList()
        return try {
            parseWordsJson(raw, isCustomDefault = false)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Merges newly fetched weekly words into local storage without duplicating
     * any existing built-in, custom, or previously synced word.
     * Returns the number of brand-new words added.
     */
    @Synchronized
    fun mergeSyncedWords(incoming: List<VocabWord>): Int {
        val existingLower = getAllWords().mapTo(HashSet()) { it.word.lowercase() }
        val freshToAdd = ArrayList<VocabWord>()

        for (candidate in incoming) {
            val key = candidate.word.trim().lowercase()
            if (key.isNotEmpty() && existingLower.add(key)) {
                freshToAdd.add(candidate)
            }
        }

        val editor = prefs.edit()
            .putLong(KEY_LAST_SYNC_EPOCH_MS, System.currentTimeMillis())

        if (freshToAdd.isNotEmpty()) {
            val updatedSynced = freshToAdd + loadSyncedWords()
            editor.putString(KEY_SYNCED_WORDS, serializeWordsJson(updatedSynced))
        }
        editor.apply()
        ensureValidCurrentWord()
        return freshToAdd.size
    }

    fun getLastSyncEpochMs(): Long {
        return prefs.getLong(KEY_LAST_SYNC_EPOCH_MS, 0L)
    }

    fun getStatusMap(words: List<VocabWord> = getAllWords()): Map<String, WordStatus> {
        val result = HashMap<String, WordStatus>(words.size)
        for (word in words) {
            result[word.id] = getWordStatus(word.id)
        }
        return result
    }

    fun getWordStatus(wordId: String): WordStatus {
        val raw = prefs.getString(KEY_STATUS_PREFIX + wordId, WordStatus.NEW.name)
        return try {
            WordStatus.valueOf(raw ?: WordStatus.NEW.name)
        } catch (_: Exception) {
            WordStatus.NEW
        }
    }

    fun getReviewCount(wordId: String): Int {
        return prefs.getInt(KEY_REVIEWS_PREFIX + wordId, 0)
    }

    fun getLevelFilter(): LevelFilter {
        val raw = prefs.getString(KEY_LEVEL_FILTER, LevelFilter.ALL.name)
        return try {
            LevelFilter.valueOf(raw ?: LevelFilter.ALL.name)
        } catch (_: Exception) {
            LevelFilter.ALL
        }
    }

    fun setLevelFilter(filter: LevelFilter) {
        prefs.edit()
            .putString(KEY_LEVEL_FILTER, filter.name)
            .putBoolean(KEY_IS_REVEALED, false)
            .apply()
        ensureValidCurrentWord()
    }

    fun cycleLevelFilter(): LevelFilter {
        val next = getLevelFilter().next()
        setLevelFilter(next)
        return next
    }

    fun isMeaningRevealed(): Boolean {
        return prefs.getBoolean(KEY_IS_REVEALED, false)
    }

    fun toggleMeaningRevealed(): Boolean {
        val nextState = !isMeaningRevealed()
        prefs.edit().putBoolean(KEY_IS_REVEALED, nextState).apply()
        return nextState
    }

    fun setMeaningRevealed(revealed: Boolean) {
        prefs.edit().putBoolean(KEY_IS_REVEALED, revealed).apply()
    }

    fun getCurrentWidgetWord(): VocabWord? {
        return ensureValidCurrentWord()
    }

    private fun ensureValidCurrentWord(): VocabWord? {
        val words = getAllWords()
        if (words.isEmpty()) return null

        val filter = getLevelFilter()
        val statuses = getStatusMap(words)
        val savedId = prefs.getString(KEY_CURRENT_WORD_ID, null)

        val currentWord = savedId?.let { id -> words.find { it.id == id } }
        if (currentWord != null &&
            filter.matches(currentWord.level) &&
            (statuses[currentWord.id] ?: WordStatus.NEW) != WordStatus.KNOWN
        ) {
            return currentWord
        }

        val picked = SpacedRepetitionEngine.pickNextWord(
            allWords = words,
            statuses = statuses,
            levelFilter = filter,
            excludeWordId = null
        )
        prefs.edit()
            .putString(KEY_CURRENT_WORD_ID, picked?.id)
            .putBoolean(KEY_IS_REVEALED, false)
            .apply()
        return picked
    }

    fun markWordAndAdvance(wordId: String, newStatus: WordStatus): VocabWord? {
        val words = getAllWords()
        val prevReviews = getReviewCount(wordId)

        val editor = prefs.edit()
            .putString(KEY_STATUS_PREFIX + wordId, newStatus.name)
            .putInt(KEY_REVIEWS_PREFIX + wordId, prevReviews + 1)
            .putBoolean(KEY_IS_REVEALED, false)

        recordDailyStudy(editor)
        editor.apply()

        val statuses = getStatusMap(words)
        val nextWord = SpacedRepetitionEngine.pickNextWord(
            allWords = words,
            statuses = statuses,
            levelFilter = getLevelFilter(),
            excludeWordId = wordId
        )

        prefs.edit().putString(KEY_CURRENT_WORD_ID, nextWord?.id).apply()
        return nextWord
    }

    fun setWordStatusFromApp(wordId: String, newStatus: WordStatus) {
        val editor = prefs.edit()
            .putString(KEY_STATUS_PREFIX + wordId, newStatus.name)
        if (newStatus != WordStatus.NEW) {
            recordDailyStudy(editor)
        }
        editor.apply()
        ensureValidCurrentWord()
    }

    fun learnNow(candidate: VocabWord): VocabWord {
        val existing = findWord(getAllWords(), candidate.word)
        val card = existing ?: candidate.copy(isCustom = true)
        val edit = prefs.edit()
        if (existing == null) {
            edit.putString(KEY_CUSTOM_WORDS, serializeWordsJson(listOf(card) + loadCustomWords()))
        }
        if (!getLevelFilter().matches(card.level)) edit.putString(KEY_LEVEL_FILTER, LevelFilter.ALL.name)
        edit.putString(KEY_STATUS_PREFIX + card.id, WordStatus.LEARNING.name)
            .putString(KEY_CURRENT_WORD_ID, card.id)
            .putBoolean(KEY_IS_REVEALED, false)
            .apply()
        return card
    }

    fun addCustomWord(
        word: String,
        level: String,
        pos: String,
        ipa: String,
        meaningTr: String,
        exampleEn: String,
        exampleTr: String
    ): VocabWord {
        val cleanWord = word.trim().replaceFirstChar { it.uppercase() }
        val newWord = VocabWord(
            id = "custom_" + UUID.randomUUID().toString().take(8),
            word = cleanWord,
            level = if (level.equals("C1", ignoreCase = true)) "C1" else "B2",
            pos = pos.trim().ifEmpty { "Kelime" },
            ipa = ipa.trim(),
            meaningTr = meaningTr.trim(),
            exampleEn = exampleEn.trim(),
            highlight = cleanWord.lowercase(),
            exampleTr = exampleTr.trim(),
            isCustom = true
        )

        return learnNow(newWord)
    }

    fun deleteCustomWord(wordId: String) {
        val remaining = loadCustomWords().filterNot { it.id == wordId }
        prefs.edit()
            .putString(KEY_CUSTOM_WORDS, serializeWordsJson(remaining))
            .remove(KEY_STATUS_PREFIX + wordId)
            .remove(KEY_REVIEWS_PREFIX + wordId)
            .apply()
        ensureValidCurrentWord()
    }

    fun resetLearningForCurrentFilter() {
        val filter = getLevelFilter()
        val words = getAllWords().filter { filter.matches(it.level) }
        val editor = prefs.edit()
        for (w in words) {
            editor.putString(KEY_STATUS_PREFIX + w.id, WordStatus.NEW.name)
        }
        editor.putBoolean(KEY_IS_REVEALED, false)
        editor.remove(KEY_CURRENT_WORD_ID)
        editor.apply()
        ensureValidCurrentWord()
    }

    fun resetAllProgress() {
        val customBackup = prefs.getString(KEY_CUSTOM_WORDS, null)
        val syncedBackup = prefs.getString(KEY_SYNCED_WORDS, null)
        val lastSyncBackup = prefs.getLong(KEY_LAST_SYNC_EPOCH_MS, 0L)
        prefs.edit().clear().apply()

        val restoreEditor = prefs.edit()
        if (customBackup != null) restoreEditor.putString(KEY_CUSTOM_WORDS, customBackup)
        if (syncedBackup != null) restoreEditor.putString(KEY_SYNCED_WORDS, syncedBackup)
        if (lastSyncBackup > 0L) restoreEditor.putLong(KEY_LAST_SYNC_EPOCH_MS, lastSyncBackup)
        restoreEditor.apply()

        ensureValidCurrentWord()
    }

    private fun recordDailyStudy(editor: SharedPreferences.Editor) {
        val today = LocalDate.now().toString()
        val lastDateStr = prefs.getString(KEY_LAST_STUDY_DATE, null)
        val currentStreak = prefs.getInt(KEY_STREAK_DAYS, 0)

        val newStreak = when {
            lastDateStr == today -> maxOf(1, currentStreak)
            lastDateStr != null && runCatching { LocalDate.parse(lastDateStr).plusDays(1).toString() == today }.getOrDefault(false) -> {
                currentStreak + 1
            }
            else -> 1
        }

        val prevTodayCount = if (prefs.getString(KEY_TODAY_DATE, null) == today) {
            prefs.getInt(KEY_TODAY_COUNT, 0)
        } else {
            0
        }

        editor.putString(KEY_LAST_STUDY_DATE, today)
        editor.putInt(KEY_STREAK_DAYS, newStreak)
        editor.putString(KEY_TODAY_DATE, today)
        editor.putInt(KEY_TODAY_COUNT, prevTodayCount + 1)
    }

    fun getStats(): VocabStats {
        val words = getAllWords()
        val statuses = getStatusMap(words)

        var known = 0
        var learning = 0
        var fresh = 0
        var b2Known = 0
        var b2Total = 0
        var c1Known = 0
        var c1Total = 0

        for (w in words) {
            val st = statuses[w.id] ?: WordStatus.NEW
            when (st) {
                WordStatus.KNOWN -> known++
                WordStatus.LEARNING -> learning++
                WordStatus.NEW -> fresh++
            }
            if (w.level.equals("B2", ignoreCase = true)) {
                b2Total++
                if (st == WordStatus.KNOWN) b2Known++
            } else if (w.level.equals("C1", ignoreCase = true)) {
                c1Total++
                if (st == WordStatus.KNOWN) c1Known++
            }
        }

        val today = LocalDate.now().toString()
        val lastDateStr = prefs.getString(KEY_LAST_STUDY_DATE, null)
        val savedStreak = prefs.getInt(KEY_STREAK_DAYS, 0)
        val activeStreak = if (lastDateStr != null && runCatching {
                val last = LocalDate.parse(lastDateStr)
                val now = LocalDate.parse(today)
                last == now || last.plusDays(1) == now
            }.getOrDefault(false)
        ) {
            savedStreak
        } else {
            0
        }

        val todayCount = if (prefs.getString(KEY_TODAY_DATE, null) == today) {
            prefs.getInt(KEY_TODAY_COUNT, 0)
        } else {
            0
        }

        return VocabStats(
            totalWords = words.size,
            knownCount = known,
            learningCount = learning,
            newCount = fresh,
            streakDays = activeStreak,
            todayStudiedCount = todayCount,
            b2Known = b2Known,
            b2Total = b2Total,
            c1Known = c1Known,
            c1Total = c1Total
        )
    }

    companion object {
        private const val PREFS_NAME = "lexicard_vocab_prefs"
        private const val KEY_STATUS_PREFIX = "status_"
        private const val KEY_REVIEWS_PREFIX = "reviews_"
        private const val KEY_CURRENT_WORD_ID = "current_word_id"
        private const val KEY_IS_REVEALED = "is_revealed"
        private const val KEY_LEVEL_FILTER = "level_filter"
        private const val KEY_CUSTOM_WORDS = "custom_words_json"
        private const val KEY_SYNCED_WORDS = "synced_weekly_words_json"
        private const val KEY_LAST_SYNC_EPOCH_MS = "last_weekly_sync_epoch_ms"
        private const val KEY_LAST_STUDY_DATE = "last_study_date"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_TODAY_DATE = "today_date"
        private const val KEY_TODAY_COUNT = "today_studied_count"

        internal fun findWord(words: List<VocabWord>, input: String): VocabWord? =
            words.firstOrNull { it.word.equals(input.trim(), ignoreCase = true) }

        fun serializeWordsJson(words: List<VocabWord>): String {
            val arr = JSONArray()
            for (w in words) {
                val obj = JSONObject().apply {
                    put("id", w.id)
                    put("word", w.word)
                    put("level", w.level)
                    put("pos", w.pos)
                    put("ipa", w.ipa)
                    put("meaningTr", w.meaningTr)
                    put("exampleEn", w.exampleEn)
                    put("highlight", w.highlight)
                    put("exampleTr", w.exampleTr)
                    if (w.source.isNotBlank()) put("source", w.source)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun parseWordsJson(jsonString: String, isCustomDefault: Boolean = false): List<VocabWord> {
            val array = JSONArray(jsonString)
            val list = ArrayList<VocabWord>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val wordText = obj.getString("word")
                list.add(
                    VocabWord(
                        id = obj.getString("id"),
                        word = wordText,
                        level = obj.optString("level", "B2"),
                        pos = obj.optString("pos", ""),
                        ipa = obj.optString("ipa", ""),
                        meaningTr = obj.getString("meaningTr"),
                        exampleEn = obj.getString("exampleEn"),
                        highlight = obj.optString("highlight", wordText.lowercase()),
                        exampleTr = obj.optString("exampleTr", ""),
                        source = obj.optString("source", ""),
                        isCustom = isCustomDefault
                    )
                )
            }
            return list
        }
    }
}

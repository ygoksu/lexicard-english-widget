package com.lexicard.vocabwidget.data

import com.lexicard.vocabwidget.model.LevelFilter
import com.lexicard.vocabwidget.model.VocabWord
import com.lexicard.vocabwidget.model.WordStatus
import kotlin.random.Random

object SpacedRepetitionEngine {

    /**
     * Picks the next word to display on the widget:
     * - Excludes KNOWN ("Biliyorum") words so mastered cards don't clutter active study.
     * - Gives LEARNING ("Öğreniyorum") words a 65% selection priority when both
     *   LEARNING and NEW pools are available, reinforcing difficult words frequently
     *   while still introducing fresh vocabulary.
     * - Avoids immediately repeating [excludeWordId] whenever another eligible card exists.
     */
    fun pickNextWord(
        allWords: List<VocabWord>,
        statuses: Map<String, WordStatus>,
        levelFilter: LevelFilter,
        excludeWordId: String? = null,
        random: Random = Random.Default
    ): VocabWord? {
        val activePool = allWords.filter { word ->
            levelFilter.matches(word.level) && (statuses[word.id] ?: WordStatus.NEW) != WordStatus.KNOWN
        }

        if (activePool.isEmpty()) return null
        if (activePool.size == 1) return activePool.first()

        val candidates = activePool.filter { it.id != excludeWordId }.ifEmpty { activePool }

        val learningPool = candidates.filter { (statuses[it.id] ?: WordStatus.NEW) == WordStatus.LEARNING }
        val newPool = candidates.filter { (statuses[it.id] ?: WordStatus.NEW) == WordStatus.NEW }

        return when {
            learningPool.isNotEmpty() && newPool.isNotEmpty() -> {
                if (random.nextFloat() < 0.65f) {
                    learningPool[random.nextInt(learningPool.size)]
                } else {
                    newPool[random.nextInt(newPool.size)]
                }
            }
            learningPool.isNotEmpty() -> learningPool[random.nextInt(learningPool.size)]
            else -> newPool[random.nextInt(newPool.size)]
        }
    }
}

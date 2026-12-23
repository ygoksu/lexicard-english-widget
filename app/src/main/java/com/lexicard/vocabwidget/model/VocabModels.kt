package com.lexicard.vocabwidget.model

enum class WordStatus {
    NEW,
    LEARNING,
    KNOWN
}

enum class LevelFilter(val labelTr: String, val shortLabel: String) {
    ALL("B2 + C1", "B2+C1"),
    B2("Sadece B2", "B2"),
    C1("Sadece C1", "C1");

    fun matches(wordLevel: String): Boolean {
        return when (this) {
            ALL -> true
            B2 -> wordLevel.equals("B2", ignoreCase = true)
            C1 -> wordLevel.equals("C1", ignoreCase = true)
        }
    }

    fun next(): LevelFilter {
        return when (this) {
            ALL -> B2
            B2 -> C1
            C1 -> ALL
        }
    }
}

data class VocabWord(
    val id: String,
    val word: String,
    val level: String,
    val pos: String,
    val ipa: String,
    val meaningTr: String,
    val exampleEn: String,
    val highlight: String,
    val exampleTr: String,
    val isCustom: Boolean = false,
    val source: String = ""
)

data class VocabStats(
    val totalWords: Int,
    val knownCount: Int,
    val learningCount: Int,
    val newCount: Int,
    val streakDays: Int,
    val todayStudiedCount: Int,
    val b2Known: Int,
    val b2Total: Int,
    val c1Known: Int,
    val c1Total: Int
)

object SentenceFormatter {
    /**
     * Produces HTML-safe string with the target vocabulary word bolded and colored
     * inside the example sentence. Works seamlessly in RemoteViews (Android Widget)
     * and normal TextViews via HtmlCompat.fromHtml.
     */
    fun formatHighlightedHtml(
        sentence: String,
        highlightTarget: String,
        fallbackWord: String = "",
        highlightColorHex: String = "#FBBF24"
    ): String {
        val target = when {
            highlightTarget.isNotBlank() && sentence.contains(highlightTarget, ignoreCase = true) -> highlightTarget
            fallbackWord.isNotBlank() && sentence.contains(fallbackWord, ignoreCase = true) -> fallbackWord
            else -> ""
        }

        if (target.isEmpty()) {
            return escapeHtml(sentence)
        }

        val startIndex = sentence.indexOf(target, ignoreCase = true)
        if (startIndex < 0) {
            return escapeHtml(sentence)
        }
        val endIndex = startIndex + target.length

        val before = escapeHtml(sentence.substring(0, startIndex))
        val matched = escapeHtml(sentence.substring(startIndex, endIndex))
        val after = escapeHtml(sentence.substring(endIndex))

        return "$before<b><font color=\"$highlightColorHex\">$matched</font></b>$after"
    }

    private fun escapeHtml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
    }
}

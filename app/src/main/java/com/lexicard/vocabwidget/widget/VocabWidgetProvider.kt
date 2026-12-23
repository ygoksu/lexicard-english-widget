package com.lexicard.vocabwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.core.text.HtmlCompat
import com.lexicard.vocabwidget.R
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.SentenceFormatter
import com.lexicard.vocabwidget.model.WordStatus
import com.lexicard.vocabwidget.tts.TtsController
import com.lexicard.vocabwidget.ui.MainActivity

class VocabWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidgetInstance(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val repo = VocabRepository(context)

        when (intent.action) {
            ACTION_TOGGLE_REVEAL -> {
                repo.toggleMeaningRevealed()
                updateAllWidgets(context)
            }

            ACTION_MARK_LEARNING -> {
                val current = repo.getCurrentWidgetWord()
                if (current != null) {
                    repo.markWordAndAdvance(current.id, WordStatus.LEARNING)
                }
                updateAllWidgets(context)
            }

            ACTION_MARK_KNOWN -> {
                val current = repo.getCurrentWidgetWord()
                if (current != null) {
                    repo.markWordAndAdvance(current.id, WordStatus.KNOWN)
                }
                updateAllWidgets(context)
            }

            ACTION_CYCLE_LEVEL -> {
                repo.cycleLevelFilter()
                updateAllWidgets(context)
            }

            ACTION_RESET_CURRENT_LEVEL -> {
                repo.resetLearningForCurrentFilter()
                updateAllWidgets(context)
            }

            ACTION_SPEAK -> {
                val current = repo.getCurrentWidgetWord() ?: return
                val pendingResult = goAsync()
                TtsController.speakWordAndExample(
                    context = context,
                    word = current.word,
                    sentence = current.exampleEn
                ) {
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_REVEAL = "com.lexicard.vocabwidget.ACTION_TOGGLE_REVEAL"
        const val ACTION_MARK_LEARNING = "com.lexicard.vocabwidget.ACTION_MARK_LEARNING"
        const val ACTION_MARK_KNOWN = "com.lexicard.vocabwidget.ACTION_MARK_KNOWN"
        const val ACTION_SPEAK = "com.lexicard.vocabwidget.ACTION_SPEAK"
        const val ACTION_CYCLE_LEVEL = "com.lexicard.vocabwidget.ACTION_CYCLE_LEVEL"
        const val ACTION_RESET_CURRENT_LEVEL = "com.lexicard.vocabwidget.ACTION_RESET_CURRENT_LEVEL"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, VocabWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidgetInstance(context, manager, id)
                }
            }
        }

        private fun updateWidgetInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = VocabRepository(context)
            val views = RemoteViews(context.packageName, R.layout.widget_vocab_card)

            val filter = repo.getLevelFilter()
            val stats = repo.getStats()
            val currentWord = repo.getCurrentWidgetWord()
            val isRevealed = repo.isMeaningRevealed()

            // Header filter button & open app button
            views.setTextViewText(R.id.tv_widget_filter, filter.labelTr)
            views.setOnClickPendingIntent(
                R.id.tv_widget_filter,
                buildBroadcastPendingIntent(context, ACTION_CYCLE_LEVEL, 104)
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_open_app,
                buildOpenAppPendingIntent(context, 105)
            )

            val streakPrefix = if (stats.streakDays > 0) "🔥 ${stats.streakDays}g · " else ""
            views.setTextViewText(
                R.id.tv_widget_progress,
                "${streakPrefix}✓ ${stats.knownCount}/${stats.totalWords}"
            )

            if (currentWord == null) {
                // Celebration state: all words in current level filter are marked KNOWN
                views.setTextViewText(R.id.tv_widget_level, "TAMAMLANDI")
                views.setInt(R.id.tv_widget_level, "setBackgroundResource", R.drawable.bg_badge_b2)
                views.setTextColor(R.id.tv_widget_level, Color.parseColor("#6EE7B7"))
                views.setTextViewText(R.id.tv_widget_pos, filter.labelTr)
                views.setViewVisibility(R.id.btn_widget_speak, View.GONE)

                views.setTextViewText(R.id.tv_widget_word, "Tebrikler! 🎉")
                views.setTextViewText(R.id.tv_widget_ipa, "")
                views.setTextViewText(
                    R.id.tv_widget_example,
                    "${filter.labelTr} filtresindeki tüm kelimeleri 'Biliyorum' olarak tamamladın!"
                )

                views.setInt(
                    R.id.layout_widget_reveal_box,
                    "setBackgroundResource",
                    R.drawable.bg_widget_reveal_shown
                )
                views.setViewVisibility(R.id.tv_widget_reveal_prompt, View.GONE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.VISIBLE)
                views.setTextViewText(
                    R.id.tv_widget_meaning_tr,
                    "Yeni kelime ekleyebilir veya bu seviyeyi tekrar çalışabilirsin."
                )
                views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)

                views.setTextViewText(R.id.btn_widget_learning, "🔄 Tekrar Çalış")
                views.setOnClickPendingIntent(
                    R.id.btn_widget_learning,
                    buildBroadcastPendingIntent(context, ACTION_RESET_CURRENT_LEVEL, 106)
                )

                views.setTextViewText(R.id.btn_widget_known, "➕ Kelime Ekle")
                views.setOnClickPendingIntent(
                    R.id.btn_widget_known,
                    buildOpenAppPendingIntent(context, 107)
                )

                appWidgetManager.updateAppWidget(appWidgetId, views)
                return
            }

            // Active flashcard state
            views.setViewVisibility(R.id.btn_widget_speak, View.VISIBLE)
            val isC1 = currentWord.level.equals("C1", ignoreCase = true)
            views.setTextViewText(R.id.tv_widget_level, currentWord.level.uppercase())
            views.setInt(
                R.id.tv_widget_level,
                "setBackgroundResource",
                if (isC1) R.drawable.bg_badge_c1 else R.drawable.bg_badge_b2
            )
            views.setTextColor(
                R.id.tv_widget_level,
                Color.parseColor(if (isC1) "#DDD6FE" else "#6EE7B7")
            )

            val wordStatus = repo.getWordStatus(currentWord.id)
            val posText = if (wordStatus == WordStatus.LEARNING) {
                "${currentWord.pos} · 🔄 Tekrar"
            } else {
                currentWord.pos
            }
            views.setTextViewText(R.id.tv_widget_pos, posText)

            views.setTextViewText(R.id.tv_widget_word, currentWord.word)
            views.setTextViewText(R.id.tv_widget_ipa, currentWord.ipa)

            val highlightedHtml = SentenceFormatter.formatHighlightedHtml(
                sentence = currentWord.exampleEn,
                highlightTarget = currentWord.highlight,
                fallbackWord = currentWord.word,
                highlightColorHex = "#FBBF24"
            )
            val styledExample = HtmlCompat.fromHtml(
                "“$highlightedHtml”",
                HtmlCompat.FROM_HTML_MODE_LEGACY
            )
            views.setTextViewText(R.id.tv_widget_example, styledExample)

            if (isRevealed) {
                views.setInt(
                    R.id.layout_widget_reveal_box,
                    "setBackgroundResource",
                    R.drawable.bg_widget_reveal_shown
                )
                views.setViewVisibility(R.id.tv_widget_reveal_prompt, View.GONE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.VISIBLE)
                views.setTextViewText(R.id.tv_widget_meaning_tr, "🇹🇷 ${currentWord.meaningTr}")

                if (currentWord.exampleTr.isNotBlank()) {
                    views.setViewVisibility(R.id.tv_widget_example_tr, View.VISIBLE)
                    views.setTextViewText(R.id.tv_widget_example_tr, currentWord.exampleTr)
                } else {
                    views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)
                }
            } else {
                views.setInt(
                    R.id.layout_widget_reveal_box,
                    "setBackgroundResource",
                    R.drawable.bg_widget_reveal_hidden
                )
                views.setViewVisibility(R.id.tv_widget_reveal_prompt, View.VISIBLE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.GONE)
                views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)
            }

            // Flip card PendingIntent attached to body, sentence, and reveal box
            val flipIntent = buildBroadcastPendingIntent(context, ACTION_TOGGLE_REVEAL, 101)
            views.setOnClickPendingIntent(R.id.layout_widget_card_body, flipIntent)
            views.setOnClickPendingIntent(R.id.tv_widget_example, flipIntent)
            views.setOnClickPendingIntent(R.id.layout_widget_reveal_box, flipIntent)

            // TTS Speaker button
            views.setOnClickPendingIntent(
                R.id.btn_widget_speak,
                buildBroadcastPendingIntent(context, ACTION_SPEAK, 108)
            )

            // Bottom buttons: Öğreniyorum & Biliyorum
            views.setTextViewText(R.id.btn_widget_learning, "🔄 Öğreniyorum")
            views.setOnClickPendingIntent(
                R.id.btn_widget_learning,
                buildBroadcastPendingIntent(context, ACTION_MARK_LEARNING, 102)
            )

            views.setTextViewText(R.id.btn_widget_known, "✓ Biliyorum")
            views.setOnClickPendingIntent(
                R.id.btn_widget_known,
                buildBroadcastPendingIntent(context, ACTION_MARK_KNOWN, 103)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildBroadcastPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, VocabWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildOpenAppPendingIntent(
            context: Context,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

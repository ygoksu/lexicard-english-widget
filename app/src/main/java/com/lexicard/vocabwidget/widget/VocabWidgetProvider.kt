package com.lexicard.vocabwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.text.HtmlCompat
import com.lexicard.vocabwidget.R
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.LevelFilter
import com.lexicard.vocabwidget.model.SentenceFormatter
import com.lexicard.vocabwidget.model.VocabStats
import com.lexicard.vocabwidget.model.VocabWord
import com.lexicard.vocabwidget.model.WordStatus
import com.lexicard.vocabwidget.tts.TtsController
import com.lexicard.vocabwidget.ui.MainActivity
import com.lexicard.vocabwidget.ui.QuickAddActivity

class VocabWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        com.lexicard.vocabwidget.sync.WeeklyWordSyncManager.scheduleWeeklyBackgroundSync(context)
        for (appWidgetId in appWidgetIds) {
            updateWidgetInstance(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgetInstance(context, appWidgetManager, appWidgetId, newOptions)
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
            for (id in ids) {
                updateWidgetInstance(context, manager, id)
            }
        }

        private fun updateWidgetInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            optionsOverride: Bundle? = null
        ) {
            val repo = VocabRepository(context)
            val filter = repo.getLevelFilter()
            val stats = repo.getStats()
            val currentWord = repo.getCurrentWidgetWord()
            val isRevealed = repo.isMeaningRevealed()
            val wordStatus = currentWord?.let { repo.getWordStatus(it.id) } ?: WordStatus.NEW

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Breakpoints tuned for real modern phone grids:
                // 2 rows (2x4) is typically 110dp..245dp tall -> uses compact
                // 3 rows (3x4) is typically >= 255dp tall -> uses medium
                // 4+ rows (4x4) is typically >= 315dp tall -> uses expanded
                val compact = buildVariantViews(
                    context = context,
                    layoutResId = R.layout.widget_vocab_compact,
                    isCompact = true,
                    filter = filter,
                    stats = stats,
                    currentWord = currentWord,
                    wordStatus = wordStatus,
                    isRevealed = isRevealed
                )
                val medium = buildVariantViews(
                    context = context,
                    layoutResId = R.layout.widget_vocab_card,
                    isCompact = false,
                    filter = filter,
                    stats = stats,
                    currentWord = currentWord,
                    wordStatus = wordStatus,
                    isRevealed = isRevealed
                )
                val expanded = buildVariantViews(
                    context = context,
                    layoutResId = R.layout.widget_vocab_expanded,
                    isCompact = false,
                    filter = filter,
                    stats = stats,
                    currentWord = currentWord,
                    wordStatus = wordStatus,
                    isRevealed = isRevealed
                )

                val sizeMap = mapOf(
                    SizeF(120f, 70f) to compact,
                    SizeF(220f, 255f) to medium,
                    SizeF(240f, 315f) to expanded
                )
                appWidgetManager.updateAppWidget(appWidgetId, RemoteViews(sizeMap))
            } else {
                val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
                val portraitHeight = options.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
                )

                val views = when {
                    portraitHeight >= 315 -> buildVariantViews(
                        context, R.layout.widget_vocab_expanded, false,
                        filter, stats, currentWord, wordStatus, isRevealed
                    )
                    portraitHeight >= 255 -> buildVariantViews(
                        context, R.layout.widget_vocab_card, false,
                        filter, stats, currentWord, wordStatus, isRevealed
                    )
                    else -> buildVariantViews(
                        context, R.layout.widget_vocab_compact, true,
                        filter, stats, currentWord, wordStatus, isRevealed
                    )
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildVariantViews(
            context: Context,
            layoutResId: Int,
            isCompact: Boolean,
            filter: LevelFilter,
            stats: VocabStats,
            currentWord: VocabWord?,
            wordStatus: WordStatus,
            isRevealed: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutResId)

            val addIntent = Intent(context, QuickAddActivity::class.java)
            views.setOnClickPendingIntent(R.id.btn_quick_add, PendingIntent.getActivity(
                context, 109, addIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ))
            // Let the full translation use both columns while the card is flipped.
            views.setViewVisibility(R.id.btn_quick_add,
                if (isRevealed && currentWord != null) View.GONE else View.VISIBLE)

            // Keep the level shortcut without a second badge.
            views.setOnClickPendingIntent(
                R.id.tv_widget_level,
                buildBroadcastPendingIntent(context, ACTION_CYCLE_LEVEL, 104)
            )
            views.setContentDescription(R.id.tv_widget_level, "Seviye filtresini değiştir. Seçili filtre: ${filter.labelTr}")
            views.setOnClickPendingIntent(
                R.id.btn_widget_open_app,
                buildOpenAppPendingIntent(context, 105)
            )

            if (!isCompact) {
                val streakPart = if (stats.streakDays > 0) "${stats.streakDays}g · " else ""
                views.setTextViewText(
                    R.id.tv_widget_progress,
                    "${streakPart}${stats.knownCount}/${stats.totalWords}"
                )
            }

            if (currentWord == null) {
                views.setTextViewText(R.id.tv_widget_level, "TAMAM")
                views.setInt(R.id.tv_widget_level, "setBackgroundResource", R.drawable.bg_badge_b2)
                views.setTextColor(R.id.tv_widget_level, Color.parseColor("#6EE7B7"))
                if (!isCompact) {
                    views.setTextViewText(R.id.tv_widget_pos, filter.labelTr)
                }
                views.setViewVisibility(R.id.btn_widget_speak, View.GONE)

                views.setTextViewText(R.id.tv_widget_word, "Tebrikler!")
                views.setTextViewText(R.id.tv_widget_ipa, "")

                views.setViewVisibility(R.id.tv_widget_example, View.VISIBLE)
                views.setTextViewText(
                    R.id.tv_widget_example,
                    "${filter.labelTr} seviyesindeki tüm kelimeleri tamamladın."
                )

                views.setInt(
                    R.id.layout_widget_reveal_box,
                    "setBackgroundResource",
                    R.drawable.bg_widget_reveal_shown
                )
                views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.GONE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.VISIBLE)
                views.setTextViewText(
                    R.id.tv_widget_meaning_tr,
                    "Yeni haftalık kelimeleri çekebilir veya tekrar çalışabilirsin."
                )
                views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)

                views.setImageViewResource(R.id.iv_btn_learning_icon, R.drawable.ic_sf_learning)
                views.setTextViewText(R.id.tv_btn_learning_label, "Tekrar Çalış")
                views.setOnClickPendingIntent(
                    R.id.btn_widget_learning,
                    buildBroadcastPendingIntent(context, ACTION_RESET_CURRENT_LEVEL, 106)
                )

                views.setImageViewResource(R.id.iv_btn_known_icon, R.drawable.ic_sf_plus)
                views.setTextViewText(R.id.tv_btn_known_label, "Kelime Çek")
                views.setOnClickPendingIntent(
                    R.id.btn_widget_known,
                    buildOpenAppPendingIntent(context, 107)
                )
                return views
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

            if (!isCompact) {
                val posText = if (wordStatus == WordStatus.LEARNING) {
                    "${currentWord.pos} · Tekrar"
                } else {
                    currentWord.pos
                }
                views.setTextViewText(R.id.tv_widget_pos, posText)
            }

            views.setTextViewText(R.id.tv_widget_word, currentWord.word)
            val compactIpa = if (isCompact && currentWord.pos.isNotBlank()) {
                val shortPos = currentWord.pos.substringBefore(" ").trim()
                if (currentWord.ipa.isNotBlank()) "${currentWord.ipa} · $shortPos" else shortPos
            } else {
                currentWord.ipa
            }
            views.setTextViewText(R.id.tv_widget_ipa, compactIpa)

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
            views.setViewVisibility(R.id.tv_widget_example, View.VISIBLE)

            // Reveal panel
            if (isRevealed) {
                views.setInt(
                    R.id.layout_widget_reveal_box,
                    "setBackgroundResource",
                    R.drawable.bg_widget_reveal_shown
                )
                views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.GONE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.VISIBLE)
                views.setTextViewText(R.id.tv_widget_meaning_tr, currentWord.meaningTr)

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
                views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.VISIBLE)
                views.setViewVisibility(R.id.tv_widget_meaning_tr, View.GONE)
                views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)
            }

            // Attach flip PendingIntent to EVERY flashcard view so tapping anywhere works reliably
            val flipIntent = buildBroadcastPendingIntent(context, ACTION_TOGGLE_REVEAL, 101)
            views.setOnClickPendingIntent(R.id.tv_widget_word, flipIntent)
            views.setOnClickPendingIntent(R.id.tv_widget_ipa, flipIntent)
            views.setOnClickPendingIntent(R.id.layout_widget_card_body, flipIntent)
            views.setOnClickPendingIntent(R.id.tv_widget_example, flipIntent)
            views.setOnClickPendingIntent(R.id.layout_widget_reveal_box, flipIntent)
            views.setOnClickPendingIntent(R.id.layout_widget_reveal_prompt, flipIntent)
            views.setOnClickPendingIntent(R.id.tv_widget_meaning_tr, flipIntent)
            views.setOnClickPendingIntent(R.id.tv_widget_example_tr, flipIntent)

            // TTS Speaker button
            views.setOnClickPendingIntent(
                R.id.btn_widget_speak,
                buildBroadcastPendingIntent(context, ACTION_SPEAK, 108)
            )

            // Slim proportional bottom buttons with SF Symbols icons
            views.setImageViewResource(R.id.iv_btn_learning_icon, R.drawable.ic_sf_learning)
            views.setTextViewText(R.id.tv_btn_learning_label, "Öğreniyorum")
            views.setOnClickPendingIntent(
                R.id.btn_widget_learning,
                buildBroadcastPendingIntent(context, ACTION_MARK_LEARNING, 102)
            )

            views.setImageViewResource(R.id.iv_btn_known_icon, R.drawable.ic_sf_known)
            views.setTextViewText(R.id.tv_btn_known_label, "Biliyorum")
            views.setOnClickPendingIntent(
                R.id.btn_widget_known,
                buildBroadcastPendingIntent(context, ACTION_MARK_KNOWN, 103)
            )

            return views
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

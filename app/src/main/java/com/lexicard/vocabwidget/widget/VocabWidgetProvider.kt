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
                // Android 12+ true responsive SizeF mapping: morphs seamlessly while resizing
                val compactNarrow = buildVariantViews(
                    context = context,
                    layoutResId = R.layout.widget_vocab_compact,
                    isCompact = true,
                    showFilterPill = false,
                    filter = filter,
                    stats = stats,
                    currentWord = currentWord,
                    wordStatus = wordStatus,
                    isRevealed = isRevealed
                )
                val compactWide = buildVariantViews(
                    context = context,
                    layoutResId = R.layout.widget_vocab_compact,
                    isCompact = true,
                    showFilterPill = true,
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
                    showFilterPill = true,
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
                    showFilterPill = true,
                    filter = filter,
                    stats = stats,
                    currentWord = currentWord,
                    wordStatus = wordStatus,
                    isRevealed = isRevealed
                )

                val sizeMap = mapOf(
                    SizeF(130f, 80f) to compactNarrow,
                    SizeF(230f, 80f) to compactWide,
                    SizeF(220f, 215f) to medium,
                    SizeF(240f, 310f) to expanded
                )
                appWidgetManager.updateAppWidget(appWidgetId, RemoteViews(sizeMap))
            } else {
                // Android 8 - 11 responsive fallback via AppWidgetOptions dimensions
                val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
                val portraitWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val portraitHeight = options.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
                )

                val views = when {
                    portraitHeight >= 310 -> buildVariantViews(
                        context, R.layout.widget_vocab_expanded, false, true,
                        filter, stats, currentWord, wordStatus, isRevealed
                    )
                    portraitHeight >= 215 -> buildVariantViews(
                        context, R.layout.widget_vocab_card, false, portraitWidth >= 220,
                        filter, stats, currentWord, wordStatus, isRevealed
                    )
                    else -> buildVariantViews(
                        context, R.layout.widget_vocab_compact, true, portraitWidth >= 230,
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
            showFilterPill: Boolean,
            filter: LevelFilter,
            stats: VocabStats,
            currentWord: VocabWord?,
            wordStatus: WordStatus,
            isRevealed: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutResId)

            // Header filter pill & open app icon
            views.setViewVisibility(
                R.id.tv_widget_filter,
                if (showFilterPill) View.VISIBLE else View.GONE
            )
            views.setTextViewText(R.id.tv_widget_filter, filter.labelTr)
            views.setOnClickPendingIntent(
                R.id.tv_widget_filter,
                buildBroadcastPendingIntent(context, ACTION_CYCLE_LEVEL, 104)
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_open_app,
                buildOpenAppPendingIntent(context, 105)
            )

            if (!isCompact) {
                val streakPart = if (stats.streakDays > 0) "${stats.streakDays}g seri · " else ""
                views.setTextViewText(
                    R.id.tv_widget_progress,
                    "${streakPart}${stats.knownCount}/${stats.totalWords}"
                )
            }

            if (currentWord == null) {
                // Completed celebration state (clean SF Symbols icons, zero emojis)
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

                if (!isCompact) {
                    views.setInt(
                        R.id.layout_widget_reveal_box,
                        "setBackgroundResource",
                        R.drawable.bg_widget_reveal_shown
                    )
                    views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.GONE)
                    views.setViewVisibility(R.id.tv_widget_meaning_tr, View.VISIBLE)
                    views.setTextViewText(
                        R.id.tv_widget_meaning_tr,
                        "Tekrar çalışabilir veya yeni kelime ekleyebilirsin."
                    )
                } else {
                    views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.GONE)
                    views.setViewVisibility(R.id.tv_widget_meaning_tr, View.GONE)
                }
                views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)

                views.setImageViewResource(R.id.iv_btn_learning_icon, R.drawable.ic_sf_learning)
                views.setTextViewText(R.id.tv_btn_learning_label, "Tekrar Çalış")
                views.setOnClickPendingIntent(
                    R.id.btn_widget_learning,
                    buildBroadcastPendingIntent(context, ACTION_RESET_CURRENT_LEVEL, 106)
                )

                views.setImageViewResource(R.id.iv_btn_known_icon, R.drawable.ic_sf_plus)
                views.setTextViewText(R.id.tv_btn_known_label, "Kelime Ekle")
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

            if (isCompact) {
                // 2x4 Compact Mode: clean 2-sided flashcard flip so 2 grid rows never overflow
                if (isRevealed) {
                    views.setViewVisibility(R.id.tv_widget_example, View.GONE)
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
                    views.setViewVisibility(R.id.tv_widget_example, View.VISIBLE)
                    views.setViewVisibility(R.id.layout_widget_reveal_prompt, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_widget_meaning_tr, View.GONE)
                    views.setViewVisibility(R.id.tv_widget_example_tr, View.GONE)
                }
            } else {
                // 3x4 Medium & 4x4+ Expanded Mode: show sentence box + reveal panel below
                views.setViewVisibility(R.id.tv_widget_example, View.VISIBLE)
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

            // Bottom buttons with SF Symbols icons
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

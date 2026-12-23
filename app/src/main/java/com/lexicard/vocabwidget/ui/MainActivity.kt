package com.lexicard.vocabwidget.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lexicard.vocabwidget.R
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.model.LevelFilter
import com.lexicard.vocabwidget.model.WordStatus
import com.lexicard.vocabwidget.tts.TtsController
import com.lexicard.vocabwidget.widget.VocabWidgetProvider

class MainActivity : AppCompatActivity() {

    private lateinit var repo: VocabRepository
    private lateinit var adapter: WordAdapter

    private var activeStatusTab: WordStatus? = null // null = All
    private var searchQuery: String = ""

    private lateinit var tvStreakSummary: TextView
    private lateinit var tvMasteryPercent: TextView
    private lateinit var progressMastery: ProgressBar
    private lateinit var tvStatKnown: TextView
    private lateinit var tvStatLearning: TextView
    private lateinit var tvStatNew: TextView
    private lateinit var tvLevelBreakdown: TextView
    private lateinit var tvListHeader: TextView
    private lateinit var tvEmptyState: TextView
    private lateinit var tvWeeklySyncStatus: TextView
    private lateinit var btnSyncWeekly: TextView

    private lateinit var chipLevelAll: TextView
    private lateinit var chipLevelB2: TextView
    private lateinit var chipLevelC1: TextView

    private lateinit var tabStatusAll: TextView
    private lateinit var tabStatusLearning: TextView
    private lateinit var tabStatusKnown: TextView
    private lateinit var tabStatusNew: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = VocabRepository(this)
        com.lexicard.vocabwidget.sync.WeeklyWordSyncManager.scheduleWeeklyBackgroundSync(this)

        bindViews()
        setupRecyclerView()
        setupInteractions()
        intent.getStringExtra("manual_word")?.let { showAddCustomWordDialog(it) }
        refreshDashboardAndList()

        if (com.lexicard.vocabwidget.sync.WeeklyWordSyncManager.isSyncDue(this)) {
            triggerWeeklySync(showToastWhenUpToDate = false)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDashboardAndList()
    }

    private fun bindViews() {
        tvStreakSummary = findViewById(R.id.tv_streak_summary)
        tvMasteryPercent = findViewById(R.id.tv_mastery_percent)
        progressMastery = findViewById(R.id.progress_mastery)
        tvStatKnown = findViewById(R.id.tv_stat_known)
        tvStatLearning = findViewById(R.id.tv_stat_learning)
        tvStatNew = findViewById(R.id.tv_stat_new)
        tvLevelBreakdown = findViewById(R.id.tv_level_breakdown)
        tvListHeader = findViewById(R.id.tv_list_header)
        tvEmptyState = findViewById(R.id.tv_empty_state)
        tvWeeklySyncStatus = findViewById(R.id.tv_weekly_sync_status)
        btnSyncWeekly = findViewById(R.id.btn_sync_weekly)

        chipLevelAll = findViewById(R.id.chip_level_all)
        chipLevelB2 = findViewById(R.id.chip_level_b2)
        chipLevelC1 = findViewById(R.id.chip_level_c1)

        tabStatusAll = findViewById(R.id.tab_status_all)
        tabStatusLearning = findViewById(R.id.tab_status_learning)
        tabStatusKnown = findViewById(R.id.tab_status_known)
        tabStatusNew = findViewById(R.id.tab_status_new)
    }

    private fun setupRecyclerView() {
        val rv = findViewById<RecyclerView>(R.id.rv_words)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = WordAdapter(
            onSpeakClick = { word ->
                TtsController.speakWordAndExample(this, word.word, word.exampleEn)
                Toast.makeText(this, "🔊 ${word.word}", Toast.LENGTH_SHORT).show()
            },
            onStatusChange = { word, newStatus ->
                repo.setWordStatusFromApp(word.id, newStatus)
                VocabWidgetProvider.updateAllWidgets(this)
                refreshDashboardAndList()
            },
            onDeleteCustom = { word ->
                AlertDialog.Builder(this)
                    .setTitle("Kelimeyi Sil")
                    .setMessage("'${word.word}' kartını silmek istediğine emin misin?")
                    .setPositiveButton("Sil") { _, _ ->
                        repo.deleteCustomWord(word.id)
                        VocabWidgetProvider.updateAllWidgets(this)
                        refreshDashboardAndList()
                    }
                    .setNegativeButton("İptal", null)
                    .show()
            }
        )
        rv.adapter = adapter
    }

    private fun setupInteractions() {
        findViewById<TextView>(R.id.btn_pin_widget).setOnClickListener {
            requestPinHomeWidget()
        }

        findViewById<TextView>(R.id.btn_add_custom_word).setOnClickListener {
            startActivity(android.content.Intent(this, QuickAddActivity::class.java))
        }

        btnSyncWeekly.setOnClickListener {
            triggerWeeklySync(showToastWhenUpToDate = true)
        }

        findViewById<TextView>(R.id.btn_reset_progress).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("İlerlemeyi Sıfırla")
                .setMessage("Tüm kelimelerin öğrenme durumunu ve seriyi sıfırlamak istiyor musun? (Haftalık çekilen ve özel eklenen kelimeler korunur.)")
                .setPositiveButton("Sıfırla") { _, _ ->
                    repo.resetAllProgress()
                    VocabWidgetProvider.updateAllWidgets(this)
                    refreshDashboardAndList()
                    Toast.makeText(this, "İlerleme sıfırlandı", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Vazgeç", null)
                .show()
        }

        chipLevelAll.setOnClickListener { updateLevelFilter(LevelFilter.ALL) }
        chipLevelB2.setOnClickListener { updateLevelFilter(LevelFilter.B2) }
        chipLevelC1.setOnClickListener { updateLevelFilter(LevelFilter.C1) }

        tabStatusAll.setOnClickListener { updateStatusTab(null) }
        tabStatusLearning.setOnClickListener { updateStatusTab(WordStatus.LEARNING) }
        tabStatusKnown.setOnClickListener { updateStatusTab(WordStatus.KNOWN) }
        tabStatusNew.setOnClickListener { updateStatusTab(WordStatus.NEW) }

        findViewById<EditText>(R.id.et_search_words).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                refreshWordListOnly()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun triggerWeeklySync(showToastWhenUpToDate: Boolean) {
        btnSyncWeekly.isEnabled = false
        btnSyncWeekly.text = "Çekiliyor..."
        val appCtx = applicationContext
        Thread {
            val outcome = kotlinx.coroutines.runBlocking {
                com.lexicard.vocabwidget.sync.WeeklyWordSyncManager.syncNow(appCtx)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnSyncWeekly.isEnabled = true
                btnSyncWeekly.text = "Şimdi Çek"
                refreshDashboardAndList()
                when {
                    outcome.addedCount > 0 -> {
                        Toast.makeText(
                            this,
                            "+${outcome.addedCount} yeni haftalık kelime eklendi (Toplam: ${outcome.totalWords})",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    !outcome.success && showToastWhenUpToDate -> {
                        Toast.makeText(
                            this,
                            "Bağlantı kurulamadı, lütfen internetini kontrol et.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    showToastWhenUpToDate -> {
                        Toast.makeText(
                            this,
                            "Kelime havuzun güncel (${outcome.totalWords} kelime)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    private fun updateLevelFilter(filter: LevelFilter) {
        repo.setLevelFilter(filter)
        VocabWidgetProvider.updateAllWidgets(this)
        refreshDashboardAndList()
    }

    private fun updateStatusTab(status: WordStatus?) {
        activeStatusTab = status
        refreshDashboardAndList()
    }

    private fun refreshDashboardAndList() {
        val stats = repo.getStats()
        val filter = repo.getLevelFilter()
        val syncedCount = repo.loadSyncedWords().size

        tvWeeklySyncStatus.text = if (syncedCount > 0) {
            "Haftada 1 otomatik güncellenir · +$syncedCount haftalık kelime eklendi"
        } else {
            "Haftada 1 otomatik güncellenir · Collins & Günün Kelimeleri"
        }

        tvStreakSummary.text =
            "${stats.streakDays} Günlük Seri · Bugün ${stats.todayStudiedCount} kelime"
        val pct = if (stats.totalWords > 0) (stats.knownCount * 100) / stats.totalWords else 0
        tvMasteryPercent.text = "%$pct Tamamlandı"
        progressMastery.progress = pct

        tvStatKnown.text = stats.knownCount.toString()
        tvStatLearning.text = stats.learningCount.toString()
        tvStatNew.text = stats.newCount.toString()

        tvLevelBreakdown.text =
            "B2: ${stats.b2Known}/${stats.b2Total} öğrenildi  ·  C1: ${stats.c1Known}/${stats.c1Total} öğrenildi"

        styleChip(chipLevelAll, filter == LevelFilter.ALL)
        styleChip(chipLevelB2, filter == LevelFilter.B2)
        styleChip(chipLevelC1, filter == LevelFilter.C1)

        styleChip(tabStatusAll, activeStatusTab == null)
        styleChip(tabStatusLearning, activeStatusTab == WordStatus.LEARNING)
        styleChip(tabStatusKnown, activeStatusTab == WordStatus.KNOWN)
        styleChip(tabStatusNew, activeStatusTab == WordStatus.NEW)

        refreshWordListOnly()
    }

    private fun refreshWordListOnly() {
        val allWords = repo.getAllWords()
        val statuses = repo.getStatusMap(allWords)
        val levelFilter = repo.getLevelFilter()

        val filtered = allWords.filter { word ->
            val matchesLevel = levelFilter.matches(word.level)
            val wordStatus = statuses[word.id] ?: WordStatus.NEW
            val matchesStatus = activeStatusTab == null || wordStatus == activeStatusTab
            val matchesQuery = searchQuery.isEmpty() ||
                word.word.contains(searchQuery, ignoreCase = true) ||
                word.meaningTr.contains(searchQuery, ignoreCase = true) ||
                word.exampleEn.contains(searchQuery, ignoreCase = true)
            matchesLevel && matchesStatus && matchesQuery
        }

        tvListHeader.text = "Kelime Kartları (${filtered.size})"
        tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(filtered, statuses)
    }

    private fun styleChip(view: TextView, selected: Boolean) {
        if (selected) {
            view.setBackgroundResource(R.drawable.bg_chip_selected)
            view.setTextColor(Color.WHITE)
        } else {
            view.setBackgroundResource(R.drawable.bg_chip_unselected)
            view.setTextColor(Color.parseColor("#CBD5E1"))
        }
    }

    private fun requestPinHomeWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, VocabWidgetProvider::class.java)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            val pinned = appWidgetManager.requestPinAppWidget(provider, null, null)
            if (!pinned) {
                showManualWidgetInstructions()
            }
        } else {
            showManualWidgetInstructions()
        }
    }

    private fun showManualWidgetInstructions() {
        AlertDialog.Builder(this)
            .setTitle("Ana Ekrana Widget Ekleme")
            .setMessage(
                "1. Telefonunun Ana Ekranında boş bir yere basılı tut.\n" +
                    "2. 'Widget\'lar' menüsüne dokun.\n" +
                    "3. 'LexiCard'ı bulup ana ekranına sürükle!"
            )
            .setPositiveButton("Tamam", null)
            .show()
    }

    private fun showAddCustomWordDialog(initial: String) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_word, null)
        val etWord = dialogView.findViewById<EditText>(R.id.et_custom_word)
        etWord.setText(initial)
        val rbC1 = dialogView.findViewById<RadioButton>(R.id.rb_level_c1)
        val etPos = dialogView.findViewById<EditText>(R.id.et_custom_pos)
        val etMeaning = dialogView.findViewById<EditText>(R.id.et_custom_meaning_tr)
        val etExampleEn = dialogView.findViewById<EditText>(R.id.et_custom_example_en)
        val etExampleTr = dialogView.findViewById<EditText>(R.id.et_custom_example_tr)

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("Kaydet ve Widget\'a Gönder", null)
            .setNegativeButton("İptal", null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val word = etWord.text?.toString()?.trim().orEmpty()
                        val meaning = etMeaning.text?.toString()?.trim().orEmpty()
                        val exampleEn = etExampleEn.text?.toString()?.trim().orEmpty()

                        if (word.isEmpty() || meaning.isEmpty() || exampleEn.isEmpty()) {
                            Toast.makeText(
                                this,
                                "Lütfen İngilizce kelime, Türkçe anlam ve örnek cümle alanlarını doldur.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@setOnClickListener
                        }

                        val level = if (rbC1.isChecked) "C1" else "B2"
                        val pos = etPos.text?.toString()?.trim().orEmpty().ifEmpty { "Kelime" }
                        val exampleTr = etExampleTr.text?.toString()?.trim().orEmpty()

                        repo.addCustomWord(
                            word = word,
                            level = level,
                            pos = pos,
                            ipa = "",
                            meaningTr = meaning,
                            exampleEn = exampleEn,
                            exampleTr = exampleTr
                        )
                        VocabWidgetProvider.updateAllWidgets(this)
                        refreshDashboardAndList()
                        Toast.makeText(
                            this,
                            "✨ '$word' eklendi ve widget güncellendi!",
                            Toast.LENGTH_SHORT
                        ).show()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }
}

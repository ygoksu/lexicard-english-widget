package com.lexicard.vocabwidget.ui

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.lexicard.vocabwidget.R
import com.lexicard.vocabwidget.data.VocabRepository
import com.lexicard.vocabwidget.sync.QuickLookup
import com.lexicard.vocabwidget.widget.VocabWidgetProvider
import kotlinx.coroutines.*

class QuickAddActivity : AppCompatActivity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportRequestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        setContentView(R.layout.quick_add)
        setFinishOnTouchOutside(true)
        val input = findViewById<EditText>(R.id.quick_input)
        val submit = findViewById<TextView>(R.id.quick_save)
        val manual = findViewById<TextView>(R.id.quick_manual)
        val info = findViewById<TextView>(R.id.quick_hint)
        val repo = VocabRepository(applicationContext)
        input.requestFocus()
        manual.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java)
                .putExtra("manual_word", input.text.toString().trim()))
            finish()
        }
        submit.setOnClickListener {
            val word = QuickLookup.normalize(input.text.toString())
            if (word == null) {
                input.error = "Tek bir İngilizce kelime yaz."
                return@setOnClickListener
            }
            submit.isEnabled = false
            manual.isEnabled = false
            input.isEnabled = false
            info.text = "Kart hazırlanıyor…"
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        VocabRepository.findWord(repo.getAllWords(), word)
                            ?: QuickLookup.lookup(word)
                    }
                    if (isFinishing || isDestroyed) return@launch
                    if (result == null) {
                        info.text = "Anlam ve örnek birlikte bulunamadı. Yazımı kontrol et, tekrar dene veya elle ekle."
                    } else {
                        val changed = !repo.getLevelFilter().matches(result.level)
                        val saved = repo.learnNow(result)
                        VocabWidgetProvider.updateAllWidgets(this@QuickAddActivity)
                        Toast.makeText(applicationContext, saved.word + " · Öğreniyorum" +
                            if (changed) " · Her iki seviye açıldı" else "", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    info.text = "Sözlüğe ulaşılamadı. Bağlantını kontrol et veya elle ekle."
                } finally {
                    submit.isEnabled = true
                    manual.isEnabled = true
                    input.isEnabled = true
                }
            }
        }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE && submit.isEnabled) submit.performClick() else false
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

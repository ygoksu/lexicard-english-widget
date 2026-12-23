package com.lexicard.vocabwidget.tts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object TtsController {

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var isInitializing: Boolean = false
    private val pendingQueue = mutableListOf<PendingSpeech>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private data class PendingSpeech(
        val word: String,
        val sentence: String?,
        val onComplete: (() -> Unit)?
    )

    fun speakWordAndExample(
        context: Context,
        word: String,
        sentence: String? = null,
        onComplete: (() -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val completed = AtomicBoolean(false)
        val safeFinish: () -> Unit = {
            if (completed.compareAndSet(false, true)) {
                onComplete?.invoke()
            }
        }

        // Safety timeout so BroadcastReceiver.goAsync() always finishes within 7.5s
        mainHandler.postDelayed(safeFinish, 7500L)

        mainHandler.post {
            if (tts != null && isReady) {
                performSpeak(word, sentence, safeFinish)
            } else {
                pendingQueue.add(PendingSpeech(word, sentence, safeFinish))
                if (!isInitializing) {
                    initEngine(appContext)
                }
            }
        }
    }

    private fun initEngine(appContext: Context) {
        isInitializing = true
        tts = TextToSpeech(appContext) { status ->
            mainHandler.post {
                isInitializing = false
                val engine = tts
                if (status == TextToSpeech.SUCCESS && engine != null) {
                    val usResult = engine.setLanguage(Locale.US)
                    if (usResult == TextToSpeech.LANG_MISSING_DATA ||
                        usResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.ENGLISH)
                    }
                    engine.setSpeechRate(0.92f)
                    isReady = true
                    val copy = pendingQueue.toList()
                    pendingQueue.clear()
                    if (copy.isNotEmpty()) {
                        // Speak the most recent request
                        for (i in 0 until copy.size - 1) {
                            copy[i].onComplete?.invoke()
                        }
                        val latest = copy.last()
                        performSpeak(latest.word, latest.sentence, latest.onComplete)
                    }
                } else {
                    isReady = false
                    val copy = pendingQueue.toList()
                    pendingQueue.clear()
                    copy.forEach { it.onComplete?.invoke() }
                }
            }
        }
    }

    private fun performSpeak(
        word: String,
        sentence: String?,
        onComplete: (() -> Unit)?
    ) {
        val engine = tts
        if (engine == null) {
            onComplete?.invoke()
            return
        }

        val finalUtteranceId = if (!sentence.isNullOrBlank()) "utt_sentence" else "utt_word"

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                if (utteranceId == finalUtteranceId) {
                    onComplete?.invoke()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onComplete?.invoke()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onComplete?.invoke()
            }
        })

        engine.speak(word, TextToSpeech.QUEUE_FLUSH, null, "utt_word")
        if (!sentence.isNullOrBlank()) {
            engine.playSilentUtterance(350L, TextToSpeech.QUEUE_ADD, "utt_pause")
            engine.speak(sentence, TextToSpeech.QUEUE_ADD, null, "utt_sentence")
        }
    }
}

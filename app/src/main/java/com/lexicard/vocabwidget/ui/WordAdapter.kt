package com.lexicard.vocabwidget.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.text.HtmlCompat
import androidx.recyclerview.widget.RecyclerView
import com.lexicard.vocabwidget.R
import com.lexicard.vocabwidget.model.SentenceFormatter
import com.lexicard.vocabwidget.model.VocabWord
import com.lexicard.vocabwidget.model.WordStatus

class WordAdapter(
    private val onSpeakClick: (VocabWord) -> Unit,
    private val onStatusChange: (VocabWord, WordStatus) -> Unit,
    private val onDeleteCustom: (VocabWord) -> Unit
) : RecyclerView.Adapter<WordAdapter.WordViewHolder>() {

    private var items: List<VocabWord> = emptyList()
    private var statuses: Map<String, WordStatus> = emptyMap()

    fun submitList(newItems: List<VocabWord>, statusMap: Map<String, WordStatus>) {
        items = newItems
        statuses = statusMap
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_word_card, parent, false)
        return WordViewHolder(view)
    }

    override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
        val item = items[position]
        val status = statuses[item.id] ?: WordStatus.NEW
        holder.bind(item, status)
    }

    override fun getItemCount(): Int = items.size

    inner class WordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvLevel: TextView = itemView.findViewById(R.id.tv_item_level)
        private val tvWord: TextView = itemView.findViewById(R.id.tv_item_word)
        private val tvIpa: TextView = itemView.findViewById(R.id.tv_item_ipa)
        private val btnSpeak: ImageView = itemView.findViewById(R.id.btn_item_speak)
        private val tvMeaning: TextView = itemView.findViewById(R.id.tv_item_meaning)
        private val tvExampleEn: TextView = itemView.findViewById(R.id.tv_item_example_en)
        private val tvExampleTr: TextView = itemView.findViewById(R.id.tv_item_example_tr)
        private val btnMarkLearning: TextView = itemView.findViewById(R.id.btn_item_mark_learning)
        private val btnMarkKnown: TextView = itemView.findViewById(R.id.btn_item_mark_known)
        private val btnDeleteCustom: TextView = itemView.findViewById(R.id.btn_item_delete_custom)

        fun bind(word: VocabWord, status: WordStatus) {
            val isC1 = word.level.equals("C1", ignoreCase = true)
            tvLevel.text = word.level.uppercase()
            tvLevel.setBackgroundResource(if (isC1) R.drawable.bg_badge_c1 else R.drawable.bg_badge_b2)
            tvLevel.setTextColor(Color.parseColor(if (isC1) "#DDD6FE" else "#6EE7B7"))

            tvWord.text = word.word
            tvIpa.text = word.ipa

            val posPrefix = if (word.pos.isNotBlank()) "${word.pos} · " else ""
            tvMeaning.text = "$posPrefix${word.meaningTr}"

            val highlighted = SentenceFormatter.formatHighlightedHtml(
                sentence = word.exampleEn,
                highlightTarget = word.highlight,
                fallbackWord = word.word,
                highlightColorHex = "#FBBF24"
            )
            tvExampleEn.text = HtmlCompat.fromHtml("“$highlighted”", HtmlCompat.FROM_HTML_MODE_LEGACY)

            if (word.exampleTr.isNotBlank()) {
                tvExampleTr.visibility = View.VISIBLE
                tvExampleTr.text = listOf(word.exampleTr, word.source).filter { it.isNotBlank() }.joinToString("\n")
            } else {
                tvExampleTr.visibility = View.GONE
            }

            // Highlight active status button
            if (status == WordStatus.LEARNING) {
                btnMarkLearning.setBackgroundResource(R.drawable.bg_btn_learning)
                btnMarkLearning.text = "Öğreniliyor"
            } else {
                btnMarkLearning.setBackgroundResource(R.drawable.bg_chip_unselected)
                btnMarkLearning.text = "Öğreniyorum"
            }

            if (status == WordStatus.KNOWN) {
                btnMarkKnown.setBackgroundResource(R.drawable.bg_btn_known)
                btnMarkKnown.text = "Öğrenildi"
            } else {
                btnMarkKnown.setBackgroundResource(R.drawable.bg_chip_unselected)
                btnMarkKnown.text = "Biliyorum"
            }

            btnSpeak.setOnClickListener { onSpeakClick(word) }

            btnMarkLearning.setOnClickListener {
                val next = if (status == WordStatus.LEARNING) WordStatus.NEW else WordStatus.LEARNING
                onStatusChange(word, next)
            }

            btnMarkKnown.setOnClickListener {
                val next = if (status == WordStatus.KNOWN) WordStatus.NEW else WordStatus.KNOWN
                onStatusChange(word, next)
            }

            if (word.isCustom) {
                btnDeleteCustom.visibility = View.VISIBLE
                btnDeleteCustom.setOnClickListener { onDeleteCustom(word) }
            } else {
                btnDeleteCustom.visibility = View.GONE
            }
        }
    }
}

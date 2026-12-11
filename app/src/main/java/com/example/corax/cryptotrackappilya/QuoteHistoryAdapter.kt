package com.example.corax.cryptotrackappilya

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuoteHistoryAdapter :
    ListAdapter<QuoteRecord, QuoteHistoryAdapter.QuoteViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quote, parent, false)
        return QuoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class QuoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val pairText: TextView = itemView.findViewById(R.id.quotePair)
        private val timeText: TextView = itemView.findViewById(R.id.quoteTime)
        private val priceText: TextView = itemView.findViewById(R.id.quotePrice)

        fun bind(item: QuoteRecord) {
            pairText.text = item.pair
            timeText.text = timeFormat.format(Date(item.timestamp))
            priceText.text = formatPrice(item.price)
        }

        private fun formatPrice(price: Double): String {
            return if (price >= 1) {
                String.format(Locale.US, "%,.2f", price)
            } else {
                String.format(Locale.US, "%,.6f", price)
            }
        }

        companion object {
            private val timeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<QuoteRecord>() {
        override fun areItemsTheSame(oldItem: QuoteRecord, newItem: QuoteRecord): Boolean {
            return oldItem.timestamp == newItem.timestamp &&
                oldItem.pair == newItem.pair &&
                oldItem.price == newItem.price
        }

        override fun areContentsTheSame(oldItem: QuoteRecord, newItem: QuoteRecord): Boolean {
            return oldItem == newItem
        }
    }
}

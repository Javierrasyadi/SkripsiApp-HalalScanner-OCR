package com.example.skripsiapp.HistoryData

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.skripsiapp.R
import java.text.SimpleDateFormat
import java.util.Locale

class HistoryAdapter(
    private val onItemClick: (ScanHistory) -> Unit,
    val onDeleteItem: (ScanHistory) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private var historyList: List<ScanHistory> = emptyList()

    fun submitList(list: List<ScanHistory>) {
        historyList = list
        notifyDataSetChanged()
    }

    fun getItemAt(position: Int): ScanHistory {
        return historyList[position]
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history_scan, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val scanHistory = historyList[position]
        holder.bind(scanHistory)
    }

    override fun getItemCount(): Int = historyList.size

    inner class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.iv_history_image)
        private val ocrTextView: TextView = itemView.findViewById(R.id.tv_history_ocr_text)
//        private val statusTextView: TextView = itemView.findViewById(R.id.tv_history_status)
        private val timestampTextView: TextView = itemView.findViewById(R.id.tv_history_timestamp)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(historyList[position])
                }
            }
        }

        fun bind(scanHistory: ScanHistory) {
            try {
                Glide.with(itemView.context)

                    .load(scanHistory.imageUri)

                    .placeholder(R.drawable.ic_image_placeholder)

                    .error(R.drawable.ic_image_placeholder)

                    .centerCrop()

                    .into(imageView)
            } catch (e: Exception) {
                imageView.setImageResource(R.drawable.ic_image_placeholder) // Fallback jika URI invalid
            }

            // Memastikan teks OCR ditampilkan dengan baik, mengambil 100 karakter pertama
            // dan mengganti newline dengan spasi agar tidak terlalu panjang
            val displayOcrText = scanHistory.ocrText.replace("\n", " ")
            ocrTextView.text = if (displayOcrText.length > 100) {
                displayOcrText.substring(0, 100) + "..."
            } else {
                displayOcrText
            }


            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            timestampTextView.text = dateFormat.format(scanHistory.timestamp)
        }
    }
}
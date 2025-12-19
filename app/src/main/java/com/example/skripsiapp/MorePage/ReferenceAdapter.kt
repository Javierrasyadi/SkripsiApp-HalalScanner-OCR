package com.example.skripsiapp.MorePage

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.skripsiapp.R
import com.google.android.material.card.MaterialCardView

class ReferenceAdapter(private val referenceList: List<ReferenceItem>) :
    RecyclerView.Adapter<ReferenceAdapter.ReferenceViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReferenceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_reference_grid, parent, false)
        return ReferenceViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReferenceViewHolder, position: Int) {
        val item = referenceList[position]
        holder.bind(item)
    }

    override fun getItemCount(): Int = referenceList.size

    inner class ReferenceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val logoImageView: ImageView = itemView.findViewById(R.id.iv_reference_logo)
        private val nameTextView: TextView = itemView.findViewById(R.id.tv_reference_name)

        fun bind(item: ReferenceItem) {
            logoImageView.setImageResource(item.logoResId)
            nameTextView.text = item.name

            // Logika Klik untuk membuka URL
            itemView.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                // Pastikan context tidak null sebelum memulai Activity
                itemView.context.startActivity(intent)
            }
        }
    }
}
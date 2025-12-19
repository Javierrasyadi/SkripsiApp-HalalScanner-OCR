package com.example.skripsiapp.MorePage

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.skripsiapp.R

class MoreMenuAdapter(
    private val menuList: List<MoreMenuItem>,
    private val onItemClick: (MoreMenuItem) -> Unit
) : RecyclerView.Adapter<MoreMenuAdapter.MoreMenuViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoreMenuViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_more_menu, parent, false)
        return MoreMenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: MoreMenuViewHolder, position: Int) {
        val menuItem = menuList[position]
        holder.bind(menuItem)
    }

    override fun getItemCount(): Int = menuList.size

    inner class MoreMenuViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconImageView: ImageView = itemView.findViewById(R.id.iv_menu_icon)
        private val titleTextView: TextView = itemView.findViewById(R.id.tv_menu_title)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(menuList[position])
                }
            }
        }

        fun bind(menuItem: MoreMenuItem) {
            iconImageView.setImageResource(menuItem.iconResId)
            titleTextView.text = menuItem.title
        }
    }
}
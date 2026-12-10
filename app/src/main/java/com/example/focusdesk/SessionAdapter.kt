package com.example.focusdesk

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class SessionAdapter(
    private var items: List<FocusSessionItem>,
    private val onEditClick: (FocusSessionItem) -> Unit,
    private val onDeleteClick: (FocusSessionItem) -> Unit
) : RecyclerView.Adapter<SessionAdapter.SessionViewHolder>() {

    class SessionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvItemTitle)
        val tvNote: TextView = view.findViewById(R.id.tvItemNote)
        val tvMeta: TextView = view.findViewById(R.id.tvItemMeta)
        val btnEdit: MaterialButton = view.findViewById(R.id.btnEditItem)
        val btnDelete: MaterialButton = view.findViewById(R.id.btnDeleteItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitle.text = item.title
        holder.tvNote.text = if (item.note.isNotBlank()) item.note else "Fără notițe suplimentare"

        val min = item.durationSec / 60
        val sec = item.durationSec % 60
        val durText = if (min > 0) "${min}m ${sec}s" else "${sec}s"

        val statusLabel = if (item.completed) "✅ Finalizată" else "⚠️ Întreruptă"
        holder.tvMeta.text = "$statusLabel • $durText • ${item.timestamp}"
        holder.tvMeta.setTextColor(
            if (item.completed) Color.parseColor("#22C55E") else Color.parseColor("#F59E0B")
        )

        holder.btnEdit.setOnClickListener { onEditClick(item) }
        holder.btnDelete.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<FocusSessionItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
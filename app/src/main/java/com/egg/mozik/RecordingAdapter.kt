package com.egg.mozik

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordingAdapter(
    private val items: MutableList<File>,
    private val onItemClick: (File) -> Unit
) : RecyclerView.Adapter<RecordingAdapter.ViewHolder>() {

    var playingFile: File? = null

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvRecordingName)
        val tvDate: TextView = view.findViewById(R.id.tvRecordingDate)
        val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recording, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val file = items[position]
        holder.tvName.text = file.nameWithoutExtension
        val sdf = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
        holder.tvDate.text = sdf.format(Date(file.lastModified()))
        holder.ivIcon.setImageResource(
            if (file == playingFile) R.drawable.ic_stop else R.drawable.ic_mic
        )
        holder.itemView.setOnClickListener { onItemClick(file) }
    }

    override fun getItemCount() = items.size

    fun updateList(newList: MutableList<File>) {
        items.clear()
        items.addAll(newList)
        notifyDataSetChanged()
    }
}

package com.example.processstopper.ui

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.processstopper.databinding.ItemAppBinding
import com.example.processstopper.model.AppProcessInfo

class AppListAdapter(
    private val onStopClicked: (AppProcessInfo) -> Unit
) : RecyclerView.Adapter<AppListAdapter.AppViewHolder>() {

    private val items = mutableListOf<AppProcessInfo>()

    fun submitList(newItems: List<AppProcessInfo>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AppViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class AppViewHolder(
        private val binding: ItemAppBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AppProcessInfo) {
            binding.appName.text = item.appName
            binding.packageName.text = item.packageName
            binding.appIcon.setImageDrawable(item.icon)
            binding.lastActive.text = if (item.lastTimeUsed > 0L) {
                "Last active: " + DateUtils.getRelativeTimeSpanString(item.lastTimeUsed)
            } else {
                "Installed app"
            }
            binding.btnStop.setOnClickListener { onStopClicked(item) }
        }
    }
}

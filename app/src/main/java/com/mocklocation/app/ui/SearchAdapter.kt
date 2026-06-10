package com.mocklocation.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mocklocation.app.data.LocationItem
import com.mocklocation.app.databinding.ItemSearchResultBinding

class SearchAdapter(
    private val onItemClick: (LocationItem) -> Unit
) : RecyclerView.Adapter<SearchAdapter.ViewHolder>() {

    private val items = mutableListOf<LocationItem>()

    fun submitList(newItems: List<LocationItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSearchResultBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(
        private val binding: ItemSearchResultBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(location: LocationItem) {
            binding.resultName.text = location.name.ifEmpty { "未命名位置" }
            binding.resultAddress.text = location.address.ifEmpty { location.coordinateString }
            binding.resultCoords.text = location.coordinateString
            binding.root.setOnClickListener { onItemClick(location) }
        }
    }
}

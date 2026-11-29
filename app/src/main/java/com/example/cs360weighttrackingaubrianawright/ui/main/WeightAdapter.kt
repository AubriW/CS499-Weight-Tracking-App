// draws each row of the weight history list
package com.example.cs360weighttrackingaubrianawright.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.cs360weighttrackingaubrianawright.R
import com.example.cs360weighttrackingaubrianawright.data.WeightEntry
import com.example.cs360weighttrackingaubrianawright.databinding.ItemWeightEntryBinding
import com.example.cs360weighttrackingaubrianawright.domain.DateFormats

/**
 * this replaces createweightrow(), which built every row by hand and redrew the
 * whole list after every change. the recyclerview only makes enough rows to fill
 * the screen and reuses them while scrolling, and diffutil only redraws the rows
 * that actually changed.
 */
class WeightAdapter(
    private val onRemoveClicked: (WeightEntry) -> Unit
) : ListAdapter<WeightEntry, WeightAdapter.WeightViewHolder>(DIFF) {

    class WeightViewHolder(val binding: ItemWeightEntryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WeightViewHolder {
        val binding = ItemWeightEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WeightViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WeightViewHolder, position: Int) {
        val entry = getItem(position)
        with(holder.binding) {
            dateText.text = DateFormats.toDisplay(entry.date)
            weightText.text = root.context.getString(R.string.weight_lbs, entry.weight)
            removeButton.setOnClickListener { onRemoveClicked(entry) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<WeightEntry>() {
            override fun areItemsTheSame(old: WeightEntry, new: WeightEntry) = old.id == new.id
            override fun areContentsTheSame(old: WeightEntry, new: WeightEntry) = old == new
        }
    }
}

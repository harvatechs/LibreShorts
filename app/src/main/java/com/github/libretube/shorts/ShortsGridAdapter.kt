package com.github.libretube.shorts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.github.libretube.databinding.ItemShortGridBinding

class ShortsGridAdapter(
    private val onClick: (List<ValidatedShort>, Int) -> Unit,
    private val onLongClick: ((ValidatedShort) -> Unit)? = null
) : ListAdapter<ValidatedShort, ShortsGridAdapter.Holder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemShortGridBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position), position)
    }

    inner class Holder(
        private val binding: ItemShortGridBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            ShortsMotionHelper.attachPressFeedback(binding.root)
        }

        fun bind(item: ValidatedShort, position: Int) {
            binding.shortThumbnail.load(item.thumbnailUrl) {
                crossfade(true)
            }
            binding.shortTitle.text = item.title
            binding.root.contentDescription = "${item.title}, by ${item.creatorName}"
            binding.root.setOnClickListener {
                ShortsMotionHelper.performLightHaptic(it)
                onClick(currentList, position)
            }
            binding.root.setOnLongClickListener {
                onLongClick?.let { cb ->
                    ShortsMotionHelper.performLightHaptic(it)
                    cb(item)
                    true
                } ?: false
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<ValidatedShort>() {
            override fun areItemsTheSame(oldItem: ValidatedShort, newItem: ValidatedShort): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ValidatedShort, newItem: ValidatedShort): Boolean =
                oldItem == newItem
        }
    }
}

package com.github.libretube.shorts

import android.annotation.SuppressLint
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.github.libretube.R
import com.github.libretube.databinding.ItemShortPageBinding
import com.github.libretube.extensions.formatShort

class ShortsPagerAdapter(
    private val callbacks: Callbacks
) : ListAdapter<ValidatedShort, ShortsPagerAdapter.ShortViewHolder>(DiffCallback) {

    interface Callbacks {
        fun isSavedOrLiked(videoId: String): Boolean
        fun isFollowed(creatorId: String): Boolean
        fun isSequenceMode(): Boolean
        fun onSingleTap()
        fun onDoubleTapSave(short: ValidatedShort)
        fun onHoldSpeedStart()
        fun onHoldSpeedEnd()
        fun onOptionsClick(short: ValidatedShort)
        fun onHeartSaveClick(short: ValidatedShort)
        fun onCommentsClick(short: ValidatedShort)
        fun onFollowClick(short: ValidatedShort)
        fun onCreatorClick(short: ValidatedShort)
        fun onSeekTo(positionMs: Long)
        fun onRetryClip(short: ValidatedShort)
        fun onSkipClip()
        fun onNextAccessibilityAction()
        fun onPreviousAccessibilityAction()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShortViewHolder {
        val binding = ItemShortPageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ShortViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ShortViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: ShortViewHolder) {
        super.onViewRecycled(holder)
        holder.clearPlayerSurface()
    }

    inner class ShortViewHolder(
        val binding: ItemShortPageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var isDescriptionExpanded = false
        private var isBoosted = false

        init {
            ShortsMotionHelper.attachPressFeedback(binding.likeButton)
            ShortsMotionHelper.attachPressFeedback(binding.commentsButton)
            ShortsMotionHelper.attachPressFeedback(binding.optionsButton)
            ShortsMotionHelper.attachPressFeedback(binding.followBadgeButton)

            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val sysBottom = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                ).bottom
                val density = binding.root.resources.displayMetrics.density
                val navClearance = if (callbacks.isSequenceMode()) 16 else 84
                val scrubberMargin = sysBottom + (navClearance * density).toInt()
                val contentMargin = scrubberMargin + (28 * density).toInt()

                (binding.scrubber.layoutParams as ViewGroup.MarginLayoutParams).let { lp ->
                    if (lp.bottomMargin != scrubberMargin) {
                        lp.bottomMargin = scrubberMargin
                        binding.scrubber.layoutParams = lp
                    }
                }
                (binding.actionRail.layoutParams as ViewGroup.MarginLayoutParams).let { lp ->
                    if (lp.bottomMargin != contentMargin) {
                        lp.bottomMargin = contentMargin
                        binding.actionRail.layoutParams = lp
                    }
                }
                (binding.metadataContainer.layoutParams as ViewGroup.MarginLayoutParams).let { lp ->
                    if (lp.bottomMargin != contentMargin) {
                        lp.bottomMargin = contentMargin
                        binding.metadataContainer.layoutParams = lp
                    }
                }
                insets
            }
        }

        fun clearPlayerSurface() {
            binding.playerContainer.removeAllViews()
            binding.posterImage.alpha = 1f
            binding.posterImage.isVisible = true
            binding.playPauseIndicator.isVisible = false
            binding.clipErrorOverlay.isVisible = false
        }

        @SuppressLint("ClickableViewAccessibility")
        fun bind(item: ValidatedShort) {
            isDescriptionExpanded = false
            isBoosted = false
            binding.shortDescription.maxLines = 2
            binding.clipErrorOverlay.isVisible = false
            binding.playPauseIndicator.isVisible = false
            binding.doubleTapHeart.isVisible = false

            binding.posterImage.alpha = 1f
            binding.posterImage.isVisible = true
            binding.posterImage.load(item.thumbnailUrl) {
                crossfade(false)
            }

            binding.creatorName.text = if (item.creatorName.startsWith("@")) {
                item.creatorName
            } else {
                "@${item.creatorName}"
            }
            binding.shortDescription.text = item.description?.takeIf { it.isNotBlank() } ?: item.title
            binding.soundAttribution.isVisible = !item.soundAttribution.isNullOrBlank()
            binding.soundAttribution.text = item.soundAttribution.orEmpty()

            binding.creatorAvatar.load(item.creatorAvatarUrl) {
                crossfade(true)
            }

            updateSocialStates(item)

            binding.shortDescription.setOnClickListener {
                isDescriptionExpanded = !isDescriptionExpanded
                binding.shortDescription.maxLines = if (isDescriptionExpanded) 8 else 2
            }

            binding.creatorName.setOnClickListener { callbacks.onCreatorClick(item) }
            binding.creatorAvatar.setOnClickListener { callbacks.onCreatorClick(item) }
            binding.followBadgeButton.setOnClickListener {
                ShortsMotionHelper.performConfirmHaptic(it)
                callbacks.onFollowClick(item)
            }
            binding.likeButton.setOnClickListener {
                ShortsMotionHelper.performLightHaptic(it)
                callbacks.onHeartSaveClick(item)
            }
            binding.commentsButton.setOnClickListener {
                ShortsMotionHelper.performLightHaptic(it)
                callbacks.onCommentsClick(item)
            }
            binding.optionsButton.setOnClickListener {
                ShortsMotionHelper.performLightHaptic(it)
                callbacks.onOptionsClick(item)
            }
            binding.retryClipButton.setOnClickListener { callbacks.onRetryClip(item) }
            binding.skipClipButton.setOnClickListener { callbacks.onSkipClip() }

            binding.scrubber.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = Unit
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    seekBar?.let { callbacks.onSeekTo(it.progress.toLong()) }
                }
            })

            val detector = GestureDetector(
                binding.root.context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        callbacks.onSingleTap()
                        return true
                    }

                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        ShortsMotionHelper.performConfirmHaptic(binding.root)
                        ShortsMotionHelper.animateSwirlHeart(binding.doubleTapHeart, e.x, e.y)
                        callbacks.onDoubleTapSave(item)
                        return true
                    }

                    override fun onLongPress(e: MotionEvent) {
                        isBoosted = true
                        ShortsMotionHelper.performLightHaptic(binding.root)
                        callbacks.onHoldSpeedStart()
                    }
                }
            )

            val touchListener = android.view.View.OnTouchListener { _, event ->
                detector.onTouchEvent(event)
                if (isBoosted && (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL)) {
                    isBoosted = false
                    callbacks.onHoldSpeedEnd()
                }
                true
            }
            binding.playerContainer.setOnTouchListener(touchListener)
            binding.posterImage.setOnTouchListener(touchListener)

            binding.root.contentDescription = "${item.title}, by ${item.creatorName}"
            ViewCompat.replaceAccessibilityAction(
                binding.root,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_SCROLL_FORWARD,
                binding.root.context.getString(R.string.next)
            ) { _, _ ->
                callbacks.onNextAccessibilityAction()
                true
            }
            ViewCompat.replaceAccessibilityAction(
                binding.root,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_SCROLL_BACKWARD,
                binding.root.context.getString(R.string.previous)
            ) { _, _ ->
                callbacks.onPreviousAccessibilityAction()
                true
            }
        }

        fun updateSocialStates(item: ValidatedShort) {
            val ctx = binding.root.context
            val saved = callbacks.isSavedOrLiked(item.id)
            val followed = callbacks.isFollowed(item.creatorId)

            binding.likeIcon.setImageResource(
                if (saved) R.drawable.ic_ls_heart_filled else R.drawable.ic_ls_heart_outline
            )
            binding.likeIcon.setColorFilter(
                ctx.getColor(if (saved) R.color.ls_pink else R.color.ls_text)
            )
            binding.likeCount.text = item.likes?.takeIf { it > 0 }?.formatShort()
                ?: ctx.getString(if (saved) R.string.saved else R.string.save)
            binding.likeButton.contentDescription = if (saved) {
                "${ctx.getString(R.string.saved)}, ${ctx.getString(R.string.device_only_action)}"
            } else {
                "${ctx.getString(R.string.save)}, ${ctx.getString(R.string.device_only_action)}"
            }

            binding.followBadgeButton.isVisible = !followed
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

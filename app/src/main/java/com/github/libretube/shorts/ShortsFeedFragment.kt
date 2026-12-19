package com.github.libretube.shorts

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.github.libretube.NavDirections
import com.github.libretube.R
import com.github.libretube.databinding.FragmentShortsFeedBinding
import com.github.libretube.obj.ChannelIdentifier
import com.github.libretube.ui.dialogs.ShareDialog.Companion.YOUTUBE_FRONTEND_URL
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShortsFeedFragment : Fragment(R.layout.fragment_shorts_feed) {
    private var _binding: FragmentShortsFeedBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ShortsViewModel by activityViewModels()
    private lateinit var playerManager: ShortsPlayerManager
    private lateinit var adapter: ShortsPagerAdapter

    private var sequenceItems: List<ValidatedShort>? = null
    private var initialSequenceIndex: Int = 0
    private var settledPosition: Int = -1
    private var skeletonAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        sequenceItems = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelableArrayList(ARG_SEQUENCE_ITEMS, ValidatedShort::class.java)
        } else {
            arguments?.getParcelableArrayList(ARG_SEQUENCE_ITEMS)
        }
        initialSequenceIndex = arguments?.getInt(ARG_INITIAL_INDEX, 0) ?: 0
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentShortsFeedBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        settledPosition = -1
        ShortsMotionHelper.applySafeTopPadding(binding.topBar, extraTopDp = 8)

        playerManager = ShortsPlayerManager(
            context = requireContext(),
            scope = viewLifecycleOwner.lifecycleScope,
            onClipError = { short, message ->
                showClipErrorOnCurrentPage(short, message)
            },
            onClipEndedForAutoSwipe = {
                if (isAdded && _binding != null) {
                    val next = binding.shortsPager.currentItem + 1
                    if (next < adapter.itemCount) {
                        binding.shortsPager.setCurrentItem(next, true)
                    }
                }
            }
        )

        adapter = ShortsPagerAdapter(object : ShortsPagerAdapter.Callbacks {
            override fun isSavedOrLiked(videoId: String): Boolean =
                videoId in viewModel.savedIds.value || videoId in viewModel.likedIds.value

            override fun isFollowed(creatorId: String): Boolean =
                creatorId in viewModel.followedCreatorIds.value

            override fun isSequenceMode(): Boolean = sequenceItems != null

            override fun onSingleTap() {
                val nowPlaying = playerManager.togglePlayPause()
                val holder = findViewHolder(binding.shortsPager.currentItem)
                holder?.binding?.playPauseIndicator?.let { indicator ->
                    indicator.setImageResource(if (nowPlaying) R.drawable.ic_play else R.drawable.ic_pause)
                    indicator.isVisible = !nowPlaying
                }
            }

            override fun onDoubleTapSave(short: ValidatedShort) {
                viewLifecycleOwner.lifecycleScope.launch {
                    ShortsRepository.likeOnce(short)
                    ShortsRepository.setSaved(short, true)
                    refreshCurrentHolderSocial(short)
                }
            }

            override fun onHoldSpeedStart() {
                playerManager.setTemporarySpeed(2.0f)
                binding.speedBoostPill.isVisible = true
            }

            override fun onHoldSpeedEnd() {
                playerManager.setTemporarySpeed(null)
                binding.speedBoostPill.isVisible = false
            }

            override fun onOptionsClick(short: ValidatedShort) {
                showOptionsDialog(short)
            }

            override fun onHeartSaveClick(short: ValidatedShort) {
                viewLifecycleOwner.lifecycleScope.launch {
                    val nowSaved = ShortsRepository.toggleSave(short)
                    if (nowSaved) {
                        ShortsRepository.likeOnce(short)
                    } else if (ShortsRepository.isLiked(short.id)) {
                        ShortsRepository.toggleLike(short)
                    }
                    refreshCurrentHolderSocial(short)
                }
            }

            override fun onCommentsClick(short: ValidatedShort) {
                playerManager.pauseForOverlay()
                val sheet = ShortsCommentsBottomSheet.newInstance(short.id, short.creatorName)
                sheet.onSheetDismissed = {
                    if (isResumed) playerManager.resumeAfterOverlay()
                }
                sheet.show(childFragmentManager, "shorts_comments")
            }

            override fun onFollowClick(short: ValidatedShort) {
                viewModel.toggleFollow(short)
                refreshCurrentHolderSocial(short)
            }

            override fun onCreatorClick(short: ValidatedShort) {
                val raw = short.creatorId.trim()
                if (raw.isBlank()) return
                val identifier = when {
                    raw.startsWith("@") -> ChannelIdentifier.Handle(raw.removePrefix("@"))
                    else -> ChannelIdentifier.Id(raw.trimStart('/'))
                }
                playerManager.pauseForOverlay()
                runCatching {
                    findNavController().navigate(NavDirections.openChannel(identifier))
                }
            }

            override fun onSeekTo(positionMs: Long) {
                playerManager.seekTo(positionMs)
            }

            override fun onRetryClip(short: ValidatedShort) {
                attachPlayerToPosition(binding.shortsPager.currentItem)
            }

            override fun onSkipClip() {
                val next = binding.shortsPager.currentItem + 1
                if (next < adapter.itemCount) {
                    binding.shortsPager.setCurrentItem(next, true)
                }
            }

            override fun onNextAccessibilityAction() {
                val next = binding.shortsPager.currentItem + 1
                if (next < adapter.itemCount) binding.shortsPager.setCurrentItem(next, true)
            }

            override fun onPreviousAccessibilityAction() {
                val prev = binding.shortsPager.currentItem - 1
                if (prev >= 0) binding.shortsPager.setCurrentItem(prev, true)
            }
        })

        binding.shortsPager.adapter = adapter
        binding.shortsPager.offscreenPageLimit = 1
        binding.shortsPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrollStateChanged(state: Int) {
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    val pos = binding.shortsPager.currentItem
                    if (pos != settledPosition) {
                        settledPosition = pos
                        saveTabPosition(pos)
                        attachPlayerToPosition(pos)
                        maybePrefetchMore(pos)
                    }
                }
            }
        })

        startUsageTimerLoop()

        if (sequenceItems != null) {
            setupSequenceMode()
        } else {
            setupHomeTabs()
            observeHomeState()
        }
    }

    private fun startUsageTimerLoop() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val enabled = LibreShortsPreferences.isUsageTimerEnabled
                    binding.usageTimerPill.isVisible = enabled
                    if (enabled) {
                        binding.usageTimerText.text = LibreShortsPreferences.formatUsageTime(
                            LibreShortsPreferences.getUsageSecondsToday()
                        )
                    }
                    delay(5_000L)
                }
            }
        }
    }

    private fun setupSequenceMode() {
        val items = sequenceItems.orEmpty()
        binding.tabFollowingContainer.isVisible = false
        binding.tabForYouContainer.isVisible = false
        binding.infoButton.setImageResource(R.drawable.ic_arrow_back)
        binding.infoButton.contentDescription = getString(R.string.back)
        binding.infoButton.setOnClickListener { findNavController().navigateUp() }
        binding.searchButton.isVisible = false

        if (items.isEmpty()) {
            showState(loading = false, title = getString(R.string.emptyList), body = "", actionText = null)
        } else {
            hideSkeletonAndState()
            adapter.submitList(items) {
                val target = initialSequenceIndex.coerceIn(0, items.lastIndex)
                binding.shortsPager.setCurrentItem(target, false)
                binding.shortsPager.post {
                    settledPosition = target
                    attachPlayerToPosition(target)
                }
            }
        }
    }

    private fun setupHomeTabs() {
        if (LibreShortsPreferences.isAutoFeedFollowingOnly) {
            viewModel.selectTab(FeedTab.FOLLOWING)
        }
        binding.tabFollowingContainer.setOnClickListener {
            ShortsMotionHelper.performLightHaptic(it)
            viewModel.selectTab(FeedTab.FOLLOWING)
        }
        binding.tabForYouContainer.setOnClickListener {
            ShortsMotionHelper.performLightHaptic(it)
            viewModel.selectTab(FeedTab.FOR_YOU)
        }
        binding.searchButton.setOnClickListener {
            findNavController().navigate(R.id.exploreFragment)
        }
        binding.infoButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.local_ranking_title)
                .setMessage(R.string.local_ranking_body)
                .setPositiveButton(R.string.okay, null)
                .show()
        }
    }

    private fun observeHomeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.activeTab.collect { tab ->
                        updateTabIndicators(tab)
                        renderActiveTabState(tab)
                    }
                }
                launch {
                    viewModel.forYouState.collect {
                        if (viewModel.activeTab.value == FeedTab.FOR_YOU) {
                            renderActiveTabState(FeedTab.FOR_YOU)
                        }
                    }
                }
                launch {
                    viewModel.followingState.collect {
                        if (viewModel.activeTab.value == FeedTab.FOLLOWING) {
                            renderActiveTabState(FeedTab.FOLLOWING)
                        }
                    }
                }
            }
        }
    }

    private fun updateTabIndicators(tab: FeedTab) {
        val isForYou = tab == FeedTab.FOR_YOU
        binding.tabForYouText.setTextColor(requireContext().getColor(if (isForYou) R.color.ls_text else R.color.ls_secondary))
        binding.tabFollowingText.setTextColor(requireContext().getColor(if (!isForYou) R.color.ls_text else R.color.ls_secondary))
        binding.tabForYouUnderline.visibility = if (isForYou) View.VISIBLE else View.INVISIBLE
        binding.tabFollowingUnderline.visibility = if (!isForYou) View.VISIBLE else View.INVISIBLE
    }

    private fun renderActiveTabState(tab: FeedTab) {
        val state = if (tab == FeedTab.FOR_YOU) viewModel.forYouState.value else viewModel.followingState.value
        when (state) {
            is FeedUiState.Loading -> {
                showState(loading = true, title = "", body = "", actionText = null)
            }
            is FeedUiState.EmptyFollowing -> {
                showState(
                    loading = false,
                    title = getString(R.string.following_empty_title),
                    body = getString(R.string.following_empty_body),
                    actionText = getString(R.string.find_creators)
                ) {
                    findNavController().navigate(R.id.exploreFragment)
                }
            }
            is FeedUiState.EmptyResults -> {
                showState(
                    loading = false,
                    title = getString(R.string.feed_exhausted),
                    body = getString(R.string.emptyList),
                    actionText = getString(R.string.retry)
                ) {
                    if (tab == FeedTab.FOR_YOU) viewModel.loadForYou(forceRefresh = true)
                    else viewModel.loadFollowing(forceRefresh = true)
                }
            }
            is FeedUiState.Error -> {
                showState(
                    loading = false,
                    title = getString(R.string.error),
                    body = state.message,
                    actionText = getString(R.string.retry)
                ) {
                    if (tab == FeedTab.FOR_YOU) viewModel.loadForYou(forceRefresh = true)
                    else viewModel.loadFollowing(forceRefresh = true)
                }
            }
            is FeedUiState.Ready -> {
                hideSkeletonAndState()
                val targetPos = if (tab == FeedTab.FOR_YOU) viewModel.forYouPosition else viewModel.followingPosition
                adapter.submitList(state.items) {
                    val clamped = targetPos.coerceIn(0, (state.items.size - 1).coerceAtLeast(0))
                    if (binding.shortsPager.currentItem != clamped) {
                        binding.shortsPager.setCurrentItem(clamped, false)
                    }
                    binding.shortsPager.post {
                        if (isAdded && settledPosition != clamped) {
                            settledPosition = clamped
                            attachPlayerToPosition(clamped)
                        }
                    }
                }
            }
        }
    }

    private fun showState(
        loading: Boolean,
        title: String,
        body: String,
        actionText: String?,
        onAction: (() -> Unit)? = null
    ) {
        if (loading) {
            binding.stateContainer.isVisible = false
            binding.skeletonOverlay.isVisible = true
            startSkeletonPulse()
            return
        }
        stopSkeletonPulse()
        binding.skeletonOverlay.isVisible = false
        binding.stateContainer.isVisible = true
        binding.loadingIndicator.isVisible = false
        binding.stateTitle.isVisible = title.isNotBlank()
        binding.stateTitle.text = title
        binding.stateBody.isVisible = body.isNotBlank()
        binding.stateBody.text = body
        binding.stateActionButton.isVisible = !actionText.isNullOrBlank()
        binding.stateActionButton.text = actionText.orEmpty()
        binding.stateActionButton.setOnClickListener { onAction?.invoke() }
    }

    private fun hideSkeletonAndState() {
        stopSkeletonPulse()
        binding.skeletonOverlay.isVisible = false
        binding.stateContainer.isVisible = false
    }

    private fun startSkeletonPulse() {
        if (ShortsMotionHelper.isReduceMotionEnabled(requireContext())) return
        if (skeletonAnimator?.isRunning == true) return
        skeletonAnimator = ObjectAnimator.ofFloat(binding.skeletonPulseGroup, View.ALPHA, 0.45f, 0.95f).apply {
            duration = 850L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    private fun stopSkeletonPulse() {
        skeletonAnimator?.cancel()
        skeletonAnimator = null
    }

    private fun saveTabPosition(pos: Int) {
        if (sequenceItems != null) return
        if (viewModel.activeTab.value == FeedTab.FOR_YOU) {
            viewModel.forYouPosition = pos
        } else {
            viewModel.followingPosition = pos
        }
    }

    private fun maybePrefetchMore(pos: Int) {
        if (sequenceItems != null) return
        if (viewModel.activeTab.value == FeedTab.FOR_YOU && adapter.itemCount - pos <= 4) {
            viewModel.loadMoreForYou()
        }
    }

    private fun attachPlayerToPosition(position: Int) {
        if (position < 0 || position >= adapter.itemCount) return
        val item = adapter.currentList[position]
        val holder = findViewHolder(position) ?: return
        holder.binding.clipErrorOverlay.isVisible = false
        playerManager.attachAndPlay(
            short = item,
            container = holder.binding.playerContainer,
            poster = holder.binding.posterImage,
            scrubber = holder.binding.scrubber
        )
        playerManager.prefetchAdjacent(adapter.currentList, position)
    }

    private fun showClipErrorOnCurrentPage(short: ValidatedShort, message: String) {
        val pos = binding.shortsPager.currentItem
        if (pos < 0 || pos >= adapter.itemCount) return
        if (adapter.currentList[pos].id != short.id) return
        val holder = findViewHolder(pos) ?: return
        holder.binding.clipErrorText.text = message
        holder.binding.clipErrorOverlay.isVisible = true
    }

    private fun refreshCurrentHolderSocial(short: ValidatedShort) {
        val pos = binding.shortsPager.currentItem
        findViewHolder(pos)?.updateSocialStates(short)
    }

    private fun findViewHolder(position: Int): ShortsPagerAdapter.ShortViewHolder? {
        val rv = binding.shortsPager.getChildAt(0) as? RecyclerView ?: return null
        return rv.findViewHolderForAdapterPosition(position) as? ShortsPagerAdapter.ShortViewHolder
    }

    private fun showOptionsDialog(short: ValidatedShort) {
        playerManager.pauseForOverlay()
        val muteLabel = getString(if (playerManager.isMuted) R.string.unmute else R.string.mute)
        val captionsLabel = "${getString(R.string.captions)}: ${if (playerManager.captionsEnabled) "On" else "Off"}"
        val speedLabel = "${getString(R.string.playback_speed)}: ${playerManager.playbackSpeed}x"
        val options = arrayOf(
            captionsLabel,
            speedLabel,
            muteLabel,
            getString(R.string.hide_clip),
            getString(R.string.hide_creator)
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(short.title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> playerManager.setCaptionsEnabled(!playerManager.captionsEnabled)
                    1 -> showSpeedPicker()
                    2 -> playerManager.setMuted(!playerManager.isMuted)
                    3 -> hideClipWithUndo(short)
                    4 -> hideCreatorWithUndo(short)
                }
            }
            .setOnDismissListener {
                if (isResumed) playerManager.resumeAfterOverlay()
            }
            .show()
    }

    private fun showSpeedPicker() {
        val speeds = floatArrayOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
        val labels = arrayOf("0.5x", "1.0x", "1.25x", "1.5x", "2.0x")
        val checked = speeds.indexOfFirst { it == playerManager.playbackSpeed }.coerceAtLeast(1)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.playback_speed)
            .setSingleChoiceItems(labels, checked) { dialog, idx ->
                playerManager.setSpeed(speeds[idx])
                dialog.dismiss()
            }
            .show()
    }

    private fun hideClipWithUndo(short: ValidatedShort) {
        viewLifecycleOwner.lifecycleScope.launch {
            ShortsRepository.hideShort(short.id)
            viewModel.removeClipFromCurrentFeed(short.id)
            Snackbar.make(binding.root, R.string.clip_hidden, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        ShortsRepository.unhideShort(short.id)
                        viewModel.loadForYou(forceRefresh = true)
                    }
                }
                .show()
        }
    }

    private fun hideCreatorWithUndo(short: ValidatedShort) {
        viewLifecycleOwner.lifecycleScope.launch {
            ShortsRepository.hideCreator(short.creatorId, short.creatorName)
            viewModel.removeCreatorFromCurrentFeed(short.creatorId)
            Snackbar.make(binding.root, R.string.creator_hidden, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        ShortsRepository.unhideCreator(short.creatorId)
                        viewModel.loadForYou(forceRefresh = true)
                    }
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        playerManager.resumeFromForeground()
    }

    override fun onPause() {
        super.onPause()
        playerManager.pauseForBackground()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        settledPosition = -1
        stopSkeletonPulse()
        playerManager.release()
        _binding = null
    }

    companion object {
        const val ARG_SEQUENCE_ITEMS = "sequence_items"
        const val ARG_INITIAL_INDEX = "initial_index"

        fun createSequenceArgs(items: List<ValidatedShort>, initialIndex: Int) = bundleOf(
            ARG_SEQUENCE_ITEMS to ArrayList(items),
            ARG_INITIAL_INDEX to initialIndex
        )
    }
}

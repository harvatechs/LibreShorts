package com.github.libretube.shorts

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.github.libretube.NavDirections
import com.github.libretube.R
import com.github.libretube.api.SubscriptionHelper
import com.github.libretube.databinding.FragmentProfileShortsBinding
import com.github.libretube.db.DatabaseHolder.Database
import com.github.libretube.extensions.toID
import com.github.libretube.obj.ChannelIdentifier
import com.github.libretube.ui.activities.SettingsActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileShortsFragment : Fragment(R.layout.fragment_profile_shorts) {
    private var _binding: FragmentProfileShortsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ShortsGridAdapter
    private var likedShorts: List<ValidatedShort> = emptyList()
    private var historyShorts: List<ValidatedShort> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentProfileShortsBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        ShortsMotionHelper.applySafeTopPadding(binding.profileHeader, extraTopDp = 12)
        ShortsMotionHelper.applySafeBottomPadding(binding.profileGrid, extraBottomDp = 104)

        adapter = ShortsGridAdapter(
            onClick = { items, index ->
                findNavController().navigate(
                    R.id.shortsSequenceFragment,
                    ShortsFeedFragment.createSequenceArgs(items, index)
                )
            }
        )

        val widthDp = resources.configuration.screenWidthDp
        val spanCount = when {
            widthDp < 340 -> 2
            widthDp >= 600 -> (widthDp / 160).coerceIn(4, 6)
            else -> 3
        }
        binding.profileGrid.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.profileGrid.adapter = adapter

        binding.settingsButton.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        binding.followingListButton.setOnClickListener { showFollowingDialog() }
        binding.hiddenCreatorsButton.setOnClickListener { showHiddenCreatorsDialog() }

        binding.profileTabGroup.setOnCheckedStateChangeListener { _, _ ->
            renderSelectedTab()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    ShortsRepository.observeLikedShorts().collect { items ->
                        likedShorts = items
                        if (binding.chipLiked.isChecked) renderSelectedTab()
                    }
                }
                launch {
                    refreshHistory()
                }
            }
        }
    }

    private suspend fun refreshHistory() {
        val history = withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            Database.watchHistoryDao().getAll()
                .filter { it.isShort && ShortsPolicy.isValidVideoId(it.videoId) }
                .mapNotNull { item ->
                    val ev = ShortsPolicy.ShortsEvidence(
                        videoId = item.videoId,
                        source = "local_cache",
                        evidenceType = ShortsPolicy.EvidenceType.EXPLICIT_SHORT_FLAG,
                        classifiedAtMillis = now,
                        providerContext = "watch_history"
                    )
                    ShortsPolicy.validateOrNull(
                        ShortsPolicy.CandidateShort(
                            id = item.videoId,
                            source = "local_cache",
                            title = item.title.orEmpty(),
                            creatorId = item.uploaderUrl.orEmpty().toID(),
                            creatorName = item.uploader.orEmpty(),
                            creatorAvatarUrl = item.uploaderAvatar,
                            thumbnailUrl = item.thumbnailUrl,
                            durationSeconds = item.duration,
                            explicitIsShort = true
                        ),
                        ev,
                        now
                    )
                }
                .reversed()
        }
        historyShorts = history
        if (binding.chipHistory.isChecked) renderSelectedTab()
    }

    private fun renderSelectedTab() {
        val list = if (binding.chipLiked.isChecked) likedShorts else historyShorts
        adapter.submitList(list)
        binding.profileEmptyText.isVisible = list.isEmpty()
        binding.profileGrid.isVisible = list.isNotEmpty()
    }

    private fun showFollowingDialog() {
        viewLifecycleOwner.lifecycleScope.launch {
            val subs = withContext(Dispatchers.IO) { SubscriptionHelper.getSubscriptions() }
            if (!isAdded) return@launch
            if (subs.isEmpty()) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.following)
                    .setMessage(R.string.following_empty_title)
                    .setPositiveButton(R.string.find_creators) { _, _ ->
                        findNavController().navigate(R.id.exploreFragment)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
                return@launch
            }
            val names = subs.map { it.name }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("${getString(R.string.following)} (${subs.size})")
                .setItems(names) { _, which ->
                    val channelId = subs[which].url.toID()
                    findNavController().navigate(
                        NavDirections.openChannel(ChannelIdentifier.Id(channelId))
                    )
                }
                .setPositiveButton(R.string.okay, null)
                .show()
        }
    }

    private fun showHiddenCreatorsDialog() {
        viewLifecycleOwner.lifecycleScope.launch {
            val hidden = withContext(Dispatchers.IO) { Database.shortsDao().getHiddenCreators() }
            if (!isAdded) return@launch
            if (hidden.isEmpty()) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.hidden_creators)
                    .setMessage(R.string.emptyList)
                    .setPositiveButton(R.string.okay, null)
                    .show()
                return@launch
            }
            val names = hidden.map { "Unhide ${it.creatorName}" }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.hidden_creators)
                .setItems(names) { _, which ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        ShortsRepository.unhideCreator(hidden[which].creatorId)
                    }
                }
                .setPositiveButton(R.string.okay, null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.github.libretube.ui.fragments

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.github.libretube.R
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.obj.ChannelTab
import com.github.libretube.api.obj.StreamItem
import com.github.libretube.constants.IntentData
import com.github.libretube.databinding.FragmentChannelContentBinding
import com.github.libretube.extensions.parcelable
import com.github.libretube.extensions.toID
import com.github.libretube.shorts.ShortsFeedFragment
import com.github.libretube.shorts.ShortsGridAdapter
import com.github.libretube.shorts.ShortsPolicy
import com.github.libretube.shorts.ValidatedShort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChannelContentFragment : Fragment(R.layout.fragment_channel_content) {
    private var _binding: FragmentChannelContentBinding? = null
    private val binding get() = _binding!!

    private lateinit var tab: ChannelTab
    private lateinit var adapter: ShortsGridAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentChannelContentBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        tab = requireArguments().parcelable<ChannelTab>(IntentData.tabData)!!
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
        binding.channelRecView.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.channelRecView.adapter = adapter
        binding.sortingChipsContainer.isVisible = false

        loadCreatorShorts()
    }

    private fun loadCreatorShorts() {
        binding.progressBar.isVisible = true
        viewLifecycleOwner.lifecycleScope.launch {
            val validated = runCatching {
                withContext(Dispatchers.IO) {
                    val resp = MediaServiceRepository.instance.getChannelTab(tab.data, null)
                    val now = System.currentTimeMillis()
                    resp.content.mapNotNull { item ->
                        if (item.type != StreamItem.TYPE_STREAM) return@mapNotNull null
                        val id = item.url.toID()
                        val isLive = item.uploaded > now
                        val kind = if (isLive) ShortsPolicy.ItemKind.LIVE else ShortsPolicy.ItemKind.VIDEO
                        val evidence = ShortsPolicy.ShortsEvidence(
                            videoId = id,
                            source = "newpipe",
                            evidenceType = ShortsPolicy.EvidenceType.NATIVE_SHORTS_TAB,
                            kind = kind,
                            classifiedAtMillis = now,
                            providerContext = "channel_shorts_tab"
                        )
                        val candidate = ShortsPolicy.CandidateShort(
                            id = id,
                            source = "newpipe",
                            title = item.title.orEmpty(),
                            creatorId = item.uploaderUrl?.toID().orEmpty(),
                            creatorName = item.uploaderName.orEmpty(),
                            creatorAvatarUrl = item.uploaderAvatar,
                            creatorVerified = item.uploaderVerified == true,
                            thumbnailUrl = item.thumbnail.takeIf { it.isNotBlank() },
                            description = item.shortDescription,
                            durationSeconds = item.duration.takeIf { it > 0L },
                            views = item.views.takeIf { it >= 0L },
                            uploadedMillis = item.uploaded,
                            explicitIsShort = item.isShort,
                            kind = kind
                        )
                        ShortsPolicy.validateOrNull(candidate, evidence, now)
                    }
                }
            }.getOrDefault(emptyList())

            if (!isAdded || _binding == null) return@launch
            binding.progressBar.isVisible = false
            adapter.submitList(validated)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

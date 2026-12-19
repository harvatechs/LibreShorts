package com.github.libretube.shorts

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.github.libretube.NavDirections
import com.github.libretube.R
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.obj.ContentItem
import com.github.libretube.api.obj.StreamItem
import com.github.libretube.databinding.FragmentExploreShortsBinding
import com.github.libretube.databinding.ItemCreatorRowBinding
import com.github.libretube.db.DatabaseHelper
import com.github.libretube.db.obj.SearchHistoryItem
import com.github.libretube.extensions.formatShort
import com.github.libretube.extensions.toID
import com.github.libretube.obj.ChannelIdentifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class ExploreShortsFragment : Fragment(R.layout.fragment_explore_shorts) {
    private var _binding: FragmentExploreShortsBinding? = null
    private val binding get() = _binding!!

    private var currentQuery: String = ""
    private var showCreators: Boolean = false
    private var searchJob: Job? = null
    private var suggestionsJob: Job? = null
    private var querySeq: Long = 0L
    private var skeletonAnimator: ObjectAnimator? = null

    private lateinit var shortsAdapter: ShortsGridAdapter
    private val creators = mutableListOf<ContentItem>()
    private lateinit var creatorsAdapter: CreatorsAdapter
    private val suggestions = mutableListOf<String>()
    private lateinit var suggestionsAdapter: SuggestionsAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentExploreShortsBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        ShortsMotionHelper.applySafeTopPadding(binding.searchBarContainer, extraTopDp = 12)
        ShortsMotionHelper.applySafeBottomPadding(binding.exploreGrid, extraBottomDp = 104)

        shortsAdapter = ShortsGridAdapter(
            onClick = { items, index ->
                findNavController().navigate(
                    R.id.shortsSequenceFragment,
                    ShortsFeedFragment.createSequenceArgs(items, index)
                )
            }
        )
        creatorsAdapter = CreatorsAdapter(creators) { creator ->
            findNavController().navigate(
                NavDirections.openChannel(ChannelIdentifier.Id(creator.url.toID()))
            )
        }
        suggestionsAdapter = SuggestionsAdapter(suggestions) { chosen ->
            binding.searchInput.setText(chosen)
            binding.searchInput.setSelection(chosen.length)
            submitSearch(chosen)
        }

        binding.suggestionsRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.suggestionsRecycler.adapter = suggestionsAdapter

        updateTabStyles()
        setupGridLayout()

        binding.tabShorts.setOnClickListener {
            if (showCreators) {
                ShortsMotionHelper.performLightHaptic(it)
                showCreators = false
                binding.suggestionsRecycler.isVisible = false
                updateTabStyles()
                if (currentQuery.isNotBlank()) submitSearch(currentQuery) else setupGridLayout()
            }
        }
        binding.tabCreators.setOnClickListener {
            if (!showCreators) {
                ShortsMotionHelper.performLightHaptic(it)
                showCreators = true
                binding.suggestionsRecycler.isVisible = false
                updateTabStyles()
                if (currentQuery.isNotBlank()) submitSearch(currentQuery) else setupGridLayout()
            }
        }

        binding.clearSearchButton.setOnClickListener {
            binding.searchInput.setText("")
            currentQuery = ""
            binding.suggestionsRecycler.isVisible = false
            loadDiscoveryGrid()
        }

        binding.searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch(binding.searchInput.text?.toString().orEmpty())
                true
            } else {
                false
            }
        }

        binding.searchInput.doAfterTextChanged { editable ->
            val text = editable?.toString().orEmpty()
            binding.clearSearchButton.isVisible = text.isNotEmpty()
            if (binding.searchInput.hasFocus() && text.trim() != currentQuery) {
                fetchSuggestionsDebounced(text)
            }
        }

        if (shortsAdapter.currentList.isEmpty() && creators.isEmpty()) {
            loadDiscoveryGrid()
        }
    }

    private fun updateTabStyles() {
        val ctx = requireContext()
        binding.tabShorts.setBackgroundResource(if (!showCreators) R.drawable.bg_coral_pink_pill else R.drawable.bg_search_pill)
        binding.tabShorts.setTextColor(ctx.getColor(if (!showCreators) R.color.ls_text else R.color.ls_secondary))
        binding.tabCreators.setBackgroundResource(if (showCreators) R.drawable.bg_coral_pink_pill else R.drawable.bg_search_pill)
        binding.tabCreators.setTextColor(ctx.getColor(if (showCreators) R.color.ls_text else R.color.ls_secondary))
    }

    private fun computeSpanCount(): Int {
        val widthDp = resources.configuration.screenWidthDp
        return when {
            widthDp < 340 -> 2
            widthDp >= 600 -> (widthDp / 160).coerceIn(4, 6)
            else -> 3
        }
    }

    private fun setupGridLayout() {
        binding.exploreGrid.layoutManager = if (showCreators) {
            LinearLayoutManager(requireContext())
        } else {
            GridLayoutManager(requireContext(), computeSpanCount())
        }
        binding.exploreGrid.adapter = if (showCreators) creatorsAdapter else shortsAdapter
    }

    private fun fetchSuggestionsDebounced(raw: String) {
        suggestionsJob?.cancel()
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            binding.suggestionsRecycler.isVisible = false
            return
        }
        suggestionsJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(280L)
            val list = runCatching {
                withTimeoutOrNull(4_000L) {
                    withContext(Dispatchers.IO) {
                        MediaServiceRepository.instance.getSuggestions(trimmed)
                    }
                }.orEmpty()
            }.getOrDefault(emptyList())
            if (!isAdded || _binding == null) return@launch
            if (!binding.searchInput.hasFocus() || binding.searchInput.text?.toString()?.trim() != trimmed) {
                return@launch
            }
            suggestions.clear()
            suggestions.addAll(list.take(6))
            suggestionsAdapter.notifyDataSetChanged()
            binding.suggestionsRecycler.isVisible = suggestions.isNotEmpty()
        }
    }

    private fun hideKeyboard() {
        binding.searchInput.clearFocus()
        requireContext().getSystemService<InputMethodManager>()
            ?.hideSoftInputFromWindow(binding.searchInput.windowToken, 0)
    }

    private fun loadDiscoveryGrid() {
        val token = ++querySeq
        searchJob?.cancel()
        suggestionsJob?.cancel()
        binding.suggestionsRecycler.isVisible = false
        setSkeletonVisible(true)
        binding.exploreProgress.isVisible = false
        binding.exploreEmpty.isVisible = false
        setupGridLayout()

        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            val items = runCatching {
                withTimeoutOrNull(12_000L) {
                    ShortsRepository.fetchForYouFeed()
                }.orEmpty()
            }.getOrDefault(emptyList())

            if (!isAdded || _binding == null || token != querySeq) return@launch
            setSkeletonVisible(false)
            shortsAdapter.submitList(items)
            binding.exploreEmpty.isVisible = items.isEmpty()
        }
    }

    private fun submitSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            loadDiscoveryGrid()
            return
        }
        currentQuery = query
        hideKeyboard()
        suggestionsJob?.cancel()
        binding.suggestionsRecycler.isVisible = false
        val token = ++querySeq
        searchJob?.cancel()
        setSkeletonVisible(!showCreators)
        binding.exploreProgress.isVisible = showCreators
        binding.exploreEmpty.isVisible = false
        setupGridLayout()

        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            launch(Dispatchers.IO) {
                runCatching { DatabaseHelper.addToSearchHistory(SearchHistoryItem(query)) }
            }
            if (showCreators) {
                val res = runCatching {
                    withTimeoutOrNull(10_000L) {
                        withContext(Dispatchers.IO) {
                            MediaServiceRepository.instance.getSearchResults(query, "channels")
                        }
                    }
                }.getOrNull()
                if (!isAdded || _binding == null || token != querySeq) return@launch
                setSkeletonVisible(false)
                binding.exploreProgress.isVisible = false
                creators.clear()
                res?.items?.filter { it.type == StreamItem.TYPE_CHANNEL }?.let { creators.addAll(it) }
                creatorsAdapter.notifyDataSetChanged()
                binding.exploreEmpty.isVisible = creators.isEmpty()
            } else {
                val res = runCatching {
                    withTimeoutOrNull(12_000L) {
                        ShortsRepository.searchShorts(query, maxPages = 1)
                    }
                }.getOrNull()
                if (!isAdded || _binding == null || token != querySeq) return@launch
                setSkeletonVisible(false)
                binding.exploreProgress.isVisible = false
                val items = res?.items.orEmpty()
                shortsAdapter.submitList(items)
                binding.exploreEmpty.isVisible = items.isEmpty()
            }
        }
    }

    private fun setSkeletonVisible(visible: Boolean) {
        binding.exploreSkeletonGrid.isVisible = visible
        if (visible) {
            if (!ShortsMotionHelper.isReduceMotionEnabled(requireContext()) && skeletonAnimator?.isRunning != true) {
                skeletonAnimator = ObjectAnimator.ofFloat(
                    binding.exploreSkeletonGrid, View.ALPHA, 0.45f, 0.95f
                ).apply {
                    duration = 850L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    start()
                }
            }
        } else {
            skeletonAnimator?.cancel()
            skeletonAnimator = null
            binding.exploreSkeletonGrid.alpha = 1f
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        skeletonAnimator?.cancel()
        skeletonAnimator = null
        _binding = null
    }

    private class CreatorsAdapter(
        private val items: List<ContentItem>,
        private val onClick: (ContentItem) -> Unit
    ) : RecyclerView.Adapter<CreatorsAdapter.Holder>() {

        class Holder(val binding: ItemCreatorRowBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemCreatorRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.binding.creatorAvatar.load(item.thumbnail)
            holder.binding.creatorTitle.text = item.name ?: item.title.orEmpty()
            val subs = item.subscribers.takeIf { it >= 0 }?.let {
                holder.binding.root.context.getString(R.string.subscribers, it.formatShort())
            }.orEmpty()
            holder.binding.creatorSubtitle.text = subs
            holder.binding.root.setOnClickListener { onClick(item) }
        }
    }

    private class SuggestionsAdapter(
        private val items: List<String>,
        private val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<SuggestionsAdapter.Holder>() {

        class Holder(val text: TextView) : RecyclerView.ViewHolder(text)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val tv = TextView(parent.context).apply {
                setPadding(48, 30, 48, 30)
                setTextColor(context.getColor(R.color.ls_text))
                textSize = 15f
            }
            return Holder(tv)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val s = items[position]
            holder.text.text = s
            holder.text.setOnClickListener { onClick(s) }
        }
    }
}

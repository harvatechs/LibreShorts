package com.github.libretube.shorts

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.github.libretube.R
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.obj.Comment
import com.github.libretube.databinding.ItemShortCommentBinding
import com.github.libretube.databinding.SheetShortsCommentsBinding
import com.github.libretube.extensions.formatShort
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShortsCommentsBottomSheet : BottomSheetDialogFragment() {
    private var _binding: SheetShortsCommentsBinding? = null
    private val binding get() = _binding!!

    private var videoId: String = ""
    private var creatorName: String = ""
    private var nextPage: String? = null
    private var isLoadingMore = false
    private val comments = mutableListOf<Comment>()
    private lateinit var adapter: SimpleCommentsAdapter

    var onSheetDismissed: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        videoId = arguments?.getString(ARG_VIDEO_ID).orEmpty()
        creatorName = arguments?.getString(ARG_CREATOR_NAME).orEmpty()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetShortsCommentsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.creatorContext.text = creatorName
        binding.closeButton.setOnClickListener { dismiss() }

        adapter = SimpleCommentsAdapter(comments)
        val layoutManager = LinearLayoutManager(requireContext())
        binding.commentsRecycler.layoutManager = layoutManager
        binding.commentsRecycler.adapter = adapter
        binding.commentsRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                if (!isLoadingMore && nextPage != null && lastVisible >= comments.size - 4) {
                    loadMore()
                }
            }
        })

        loadInitial()
    }

    private fun loadInitial() {
        binding.commentsLoading.isVisible = true
        binding.commentsStatus.isVisible = false
        binding.commentsRecycler.isVisible = false

        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    MediaServiceRepository.instance.getComments(videoId)
                }
            }.onSuccess { page ->
                binding.commentsLoading.isVisible = false
                if (page.disabled) {
                    binding.commentsStatus.text = getString(R.string.comments_disabled)
                    binding.commentsStatus.isVisible = true
                    return@onSuccess
                }
                if (page.comments.isEmpty()) {
                    binding.commentsStatus.text = getString(R.string.emptyList)
                    binding.commentsStatus.isVisible = true
                    return@onSuccess
                }
                page.commentCount.takeIf { it > 0 }?.let { count ->
                    binding.commentsTitle.text = getString(R.string.comments_count, count.formatShort())
                }
                nextPage = page.nextpage
                comments.clear()
                comments.addAll(page.comments)
                adapter.notifyDataSetChanged()
                binding.commentsRecycler.isVisible = true
            }.onFailure {
                binding.commentsLoading.isVisible = false
                binding.commentsStatus.text = getString(R.string.error)
                binding.commentsStatus.isVisible = true
            }
        }
    }

    private fun loadMore() {
        val pageToken = nextPage ?: return
        isLoadingMore = true
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    MediaServiceRepository.instance.getCommentsNextPage(videoId, pageToken)
                }
            }.onSuccess { page ->
                nextPage = page.nextpage
                val start = comments.size
                comments.addAll(page.comments)
                adapter.notifyItemRangeInserted(start, page.comments.size)
            }
            isLoadingMore = false
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        onSheetDismissed?.invoke()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class SimpleCommentsAdapter(
        private val items: List<Comment>
    ) : RecyclerView.Adapter<SimpleCommentsAdapter.Holder>() {

        class Holder(val binding: ItemShortCommentBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemShortCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.binding.commentAvatar.load(item.thumbnail)
            holder.binding.commentAuthor.text = item.author
            holder.binding.commentBody.text = item.commentText
            val likesText = if (item.likeCount > 0) " • ${item.likeCount.formatShort()}" else ""
            holder.binding.commentMeta.text = "${item.commentedTime.orEmpty()}$likesText"
        }
    }

    companion object {
        private const val ARG_VIDEO_ID = "video_id"
        private const val ARG_CREATOR_NAME = "creator_name"

        fun newInstance(videoId: String, creatorName: String) = ShortsCommentsBottomSheet().apply {
            arguments = bundleOf(
                ARG_VIDEO_ID to videoId,
                ARG_CREATOR_NAME to creatorName
            )
        }
    }
}

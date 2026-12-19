package com.github.libretube.shorts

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
import com.github.libretube.R
import com.github.libretube.databinding.FragmentSavedShortsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class SavedShortsFragment : Fragment(R.layout.fragment_saved_shorts) {
    private var _binding: FragmentSavedShortsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ShortsGridAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentSavedShortsBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        ShortsMotionHelper.applySafeTopPadding(binding.savedHeader, extraTopDp = 12)
        ShortsMotionHelper.applySafeBottomPadding(binding.savedGrid, extraBottomDp = 104)

        adapter = ShortsGridAdapter(
            onClick = { items, index ->
                findNavController().navigate(
                    R.id.shortsSequenceFragment,
                    ShortsFeedFragment.createSequenceArgs(items, index)
                )
            },
            onLongClick = { short ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(short.title)
                    .setItems(arrayOf(getString(R.string.remove_from_bookmarks))) { _, _ ->
                        removeWithUndo(short)
                    }
                    .show()
            }
        )

        val widthDp = resources.configuration.screenWidthDp
        val spanCount = when {
            widthDp < 340 -> 2
            widthDp >= 600 -> (widthDp / 160).coerceIn(4, 6)
            else -> 3
        }
        binding.savedGrid.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.savedGrid.adapter = adapter

        binding.exploreCtaButton.setOnClickListener {
            findNavController().navigate(R.id.exploreFragment)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                ShortsRepository.observeSavedShorts().collect { items ->
                    adapter.submitList(items)
                    binding.savedEmptyContainer.isVisible = items.isEmpty()
                    binding.savedGrid.isVisible = items.isNotEmpty()
                }
            }
        }
    }

    private fun removeWithUndo(short: ValidatedShort) {
        viewLifecycleOwner.lifecycleScope.launch {
            ShortsRepository.setSaved(short, false)
            Snackbar.make(binding.root, R.string.removed_from_bookmarks, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        ShortsRepository.setSaved(short, true)
                    }
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

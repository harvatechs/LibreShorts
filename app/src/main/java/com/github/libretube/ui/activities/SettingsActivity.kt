package com.github.libretube.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.github.libretube.R
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.databinding.ActivitySettingsLibreshortsBinding
import com.github.libretube.db.DatabaseHolder.Database
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.shorts.LibreShortsPreferences
import com.github.libretube.shorts.ShortsMotionHelper
import com.github.libretube.ui.base.BaseActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : BaseActivity() {
    private lateinit var binding: ActivitySettingsLibreshortsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivitySettingsLibreshortsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsToolbar) { v, insets ->
            val top = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            v.setPadding(v.paddingLeft, top + 12, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsScroll) { v, insets ->
            val bottom = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).bottom
            val extra = (24 * resources.displayMetrics.density).toInt()
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottom + extra)
            insets
        }

        binding.backButton.setOnClickListener { finish() }

        // Feed & Discovery
        binding.switchAutoFeed.isChecked = LibreShortsPreferences.isAutoFeedFollowingOnly
        binding.switchAutoFeed.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            LibreShortsPreferences.isAutoFeedFollowingOnly = isChecked
        }

        updateTopicsSummary()
        binding.rowAutoFeedTopics.setOnClickListener { showTopicsDialog() }

        // Playback & Experience
        binding.switchTvMode.isChecked = LibreShortsPreferences.isTvModeAutoSwipeEnabled
        binding.switchTvMode.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            LibreShortsPreferences.isTvModeAutoSwipeEnabled = isChecked
        }

        binding.switchDataSaver.isChecked = PreferenceHelper.getBoolean(PreferenceKeys.DATA_SAVER_MODE, false)
        binding.switchDataSaver.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            PreferenceHelper.putBoolean(PreferenceKeys.DATA_SAVER_MODE, isChecked)
        }

        // Safety & Wellbeing
        binding.switchParentalMode.isChecked = LibreShortsPreferences.isParentalModeEnabled
        binding.switchParentalMode.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            LibreShortsPreferences.isParentalModeEnabled = isChecked
        }

        binding.switchUsageTimer.isChecked = LibreShortsPreferences.isUsageTimerEnabled
        updateUsageTimerSummary()
        binding.switchUsageTimer.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            LibreShortsPreferences.isUsageTimerEnabled = isChecked
            updateUsageTimerSummary()
        }

        // Privacy & Data
        binding.switchWatchHistory.isChecked = PreferenceHelper.getBoolean(PreferenceKeys.WATCH_HISTORY_TOGGLE, true)
        binding.switchWatchHistory.setOnCheckedChangeListener { button, isChecked ->
            ShortsMotionHelper.performLightHaptic(button)
            PreferenceHelper.putBoolean(PreferenceKeys.WATCH_HISTORY_TOGGLE, isChecked)
        }

        binding.rowClearHistory.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_history)
                .setMessage(R.string.clear_history_confirm_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.okay) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            Database.watchHistoryDao().deleteAll()
                            Database.searchHistoryDao().deleteAll()
                        }
                        Snackbar.make(binding.root, R.string.success, Snackbar.LENGTH_SHORT).show()
                    }
                }
                .show()
        }

        binding.rowResetRecommendations.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_recommendations)
                .setMessage(R.string.reset_recommendations_confirm_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.okay) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            Database.watchHistoryDao().deleteAll()
                            Database.shortsDao().clearHiddenShorts()
                            Database.shortsDao().purgeStaleEvidence(0, Long.MAX_VALUE)
                        }
                        Snackbar.make(binding.root, R.string.success, Snackbar.LENGTH_SHORT).show()
                    }
                }
                .show()
        }

        binding.rowClearCache.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_cache)
                .setMessage(R.string.clear_cache_confirm_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.okay) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            cacheDir.deleteRecursively()
                        }
                        Snackbar.make(binding.root, R.string.success, Snackbar.LENGTH_SHORT).show()
                    }
                }
                .show()
        }

        binding.rowAbout.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun updateTopicsSummary() {
        val selected = LibreShortsPreferences.getSelectedTopics()
        binding.autoFeedTopicsSummary.text = if (selected.isEmpty()) {
            getString(R.string.settings_auto_feed_topics_summary)
        } else {
            selected.joinToString(", ")
        }
    }

    private fun updateUsageTimerSummary() {
        binding.usageTimerSummary.text = if (LibreShortsPreferences.isUsageTimerEnabled) {
            val formatted = LibreShortsPreferences.formatUsageTime(LibreShortsPreferences.getUsageSecondsToday())
            "${getString(R.string.settings_usage_timer_summary)} ($formatted today)"
        } else {
            getString(R.string.settings_usage_timer_summary)
        }
    }

    private fun showTopicsDialog() {
        val topics = LibreShortsPreferences.AVAILABLE_TOPICS.toTypedArray()
        val current = LibreShortsPreferences.getSelectedTopics().toMutableSet()
        val checked = BooleanArray(topics.size) { i -> topics[i] in current }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_auto_feed_topics)
            .setMultiChoiceItems(topics, checked) { _, which, isChecked ->
                if (isChecked) current.add(topics[which]) else current.remove(topics[which])
            }
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.okay) { _, _ ->
                LibreShortsPreferences.setSelectedTopics(current)
                updateTopicsSummary()
            }
            .show()
    }
}

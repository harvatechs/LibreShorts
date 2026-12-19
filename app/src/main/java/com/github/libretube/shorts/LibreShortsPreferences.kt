package com.github.libretube.shorts

import com.github.libretube.helpers.PreferenceHelper
import java.time.LocalDate

/**
 * Clean, centralized preferences for LibreShorts features:
 * - Auto Feed (Following-only mode)
 * - Auto-Feed Setup (selected topic interests)
 * - Parental Mode (filter mature/adult content)
 * - Television Mode (auto-swipe on clip end)
 * - Usage Timer (disabled by default)
 */
object LibreShortsPreferences {
    private const val KEY_AUTO_FEED_FOLLOWING = "ls_auto_feed_following_only"
    private const val KEY_PARENTAL_MODE = "ls_parental_mode"
    private const val KEY_TV_MODE_AUTO_SWIPE = "ls_tv_mode_auto_swipe"
    private const val KEY_AUTO_FEED_TOPICS = "ls_auto_feed_topics"
    private const val KEY_USAGE_TIMER_ENABLED = "ls_usage_timer_enabled"
    private const val KEY_USAGE_SECONDS_TODAY = "ls_usage_seconds_today"
    private const val KEY_USAGE_DATE = "ls_usage_date"

    val AVAILABLE_TOPICS = listOf(
        "Music",
        "Gaming",
        "Tech",
        "Comedy",
        "Art",
        "Science",
        "Sports",
        "Cooking",
        "DIY",
        "Nature"
    )

    private val ADULT_FILTER_KEYWORDS = listOf(
        "nsfw", "18+", "onlyfans", "porn", "xxx", "erotic", "explicit", "nudity", "sex", "hentai"
    )

    var isAutoFeedFollowingOnly: Boolean
        get() = PreferenceHelper.getBoolean(KEY_AUTO_FEED_FOLLOWING, false)
        set(value) = PreferenceHelper.putBoolean(KEY_AUTO_FEED_FOLLOWING, value)

    var isParentalModeEnabled: Boolean
        get() = PreferenceHelper.getBoolean(KEY_PARENTAL_MODE, false)
        set(value) = PreferenceHelper.putBoolean(KEY_PARENTAL_MODE, value)

    var isTvModeAutoSwipeEnabled: Boolean
        get() = PreferenceHelper.getBoolean(KEY_TV_MODE_AUTO_SWIPE, false)
        set(value) = PreferenceHelper.putBoolean(KEY_TV_MODE_AUTO_SWIPE, value)

    var isUsageTimerEnabled: Boolean
        get() = PreferenceHelper.getBoolean(KEY_USAGE_TIMER_ENABLED, false)
        set(value) = PreferenceHelper.putBoolean(KEY_USAGE_TIMER_ENABLED, value)

    fun getSelectedTopics(): Set<String> {
        val raw = PreferenceHelper.getString(KEY_AUTO_FEED_TOPICS, "")
        if (raw.isBlank()) return emptySet()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun setSelectedTopics(topics: Set<String>) {
        PreferenceHelper.putString(KEY_AUTO_FEED_TOPICS, topics.joinToString(","))
    }

    fun isContentAllowedByParentalMode(title: String, description: String?): Boolean {
        if (!isParentalModeEnabled) return true
        val haystack = "${title.lowercase()} ${description.orEmpty().lowercase()}"
        return ADULT_FILTER_KEYWORDS.none { kw -> haystack.contains(kw) }
    }

    fun getUsageSecondsToday(): Long {
        val today = LocalDate.now().toString()
        val savedDate = PreferenceHelper.getString(KEY_USAGE_DATE, "")
        if (savedDate != today) {
            PreferenceHelper.putString(KEY_USAGE_DATE, today)
            PreferenceHelper.putLong(KEY_USAGE_SECONDS_TODAY, 0L)
            return 0L
        }
        return PreferenceHelper.getLong(KEY_USAGE_SECONDS_TODAY, 0L)
    }

    fun addUsageSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        val current = getUsageSecondsToday()
        PreferenceHelper.putLong(KEY_USAGE_SECONDS_TODAY, current + deltaSeconds)
    }

    fun formatUsageTime(totalSeconds: Long): String {
        val mins = totalSeconds / 60L
        val hours = mins / 60L
        val remMins = mins % 60L
        return when {
            hours > 0 -> "${hours}h ${remMins}m"
            mins > 0 -> "${mins}m"
            else -> "${totalSeconds}s"
        }
    }
}

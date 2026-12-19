package com.github.libretube.shorts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.libretube.api.SubscriptionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FeedTab {
    FOR_YOU,
    FOLLOWING
}

sealed class FeedUiState {
    data object Loading : FeedUiState()
    data class Ready(val items: List<ValidatedShort>, val exhausted: Boolean = false) : FeedUiState()
    data object EmptyFollowing : FeedUiState()
    data object EmptyResults : FeedUiState()
    data class Error(val message: String) : FeedUiState()
}

class ShortsViewModel : ViewModel() {
    private val _activeTab = MutableStateFlow(FeedTab.FOR_YOU)
    val activeTab: StateFlow<FeedTab> = _activeTab.asStateFlow()

    private val _forYouState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val forYouState: StateFlow<FeedUiState> = _forYouState.asStateFlow()

    private val _followingState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val followingState: StateFlow<FeedUiState> = _followingState.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _savedIds = MutableStateFlow<Set<String>>(emptySet())
    val savedIds: StateFlow<Set<String>> = _savedIds.asStateFlow()

    private val _followedCreatorIds = MutableStateFlow<Set<String>>(emptySet())
    val followedCreatorIds: StateFlow<Set<String>> = _followedCreatorIds.asStateFlow()

    var forYouPosition: Int = 0
    var followingPosition: Int = 0

    init {
        refreshUserSignals()
        loadForYou()
    }

    fun selectTab(tab: FeedTab) {
        if (_activeTab.value == tab) return
        _activeTab.value = tab
        if (tab == FeedTab.FOLLOWING && _followingState.value is FeedUiState.Loading) {
            loadFollowing()
        }
    }

    fun refreshUserSignals() {
        viewModelScope.launch {
            runCatching {
                _followedCreatorIds.value = SubscriptionHelper.getSubscriptionChannelIds().toSet()
            }
        }
        viewModelScope.launch {
            ShortsRepository.observeLikedShorts().collect { list ->
                _likedIds.value = list.map { it.id }.toSet()
            }
        }
        viewModelScope.launch {
            ShortsRepository.observeSavedShorts().collect { list ->
                _savedIds.value = list.map { it.id }.toSet()
            }
        }
    }

    fun loadForYou(forceRefresh: Boolean = false) {
        if (!forceRefresh && _forYouState.value is FeedUiState.Ready) return
        _forYouState.value = FeedUiState.Loading
        viewModelScope.launch {
            runCatching {
                ShortsRepository.purgeExpiredEvidence()
                ShortsRepository.fetchForYouFeed()
            }.onSuccess { items ->
                if (items.isEmpty()) {
                    _forYouState.value = FeedUiState.EmptyResults
                } else {
                    if (forceRefresh) forYouPosition = 0
                    _forYouState.value = FeedUiState.Ready(items)
                }
            }.onFailure { err ->
                _forYouState.value = FeedUiState.Error(err.localizedMessage ?: "Failed to load Shorts")
            }
        }
    }

    fun loadFollowing(forceRefresh: Boolean = false) {
        if (!forceRefresh && _followingState.value is FeedUiState.Ready) return
        _followingState.value = FeedUiState.Loading
        viewModelScope.launch {
            runCatching {
                val subs = SubscriptionHelper.getSubscriptionChannelIds()
                if (subs.isEmpty()) {
                    _followingState.value = FeedUiState.EmptyFollowing
                    return@launch
                }
                ShortsRepository.fetchFollowingShorts()
            }.onSuccess { items ->
                if (_followingState.value is FeedUiState.EmptyFollowing) return@onSuccess
                if (items.isEmpty()) {
                    _followingState.value = FeedUiState.EmptyResults
                } else {
                    if (forceRefresh) followingPosition = 0
                    _followingState.value = FeedUiState.Ready(items)
                }
            }.onFailure { err ->
                _followingState.value = FeedUiState.Error(err.localizedMessage ?: "Failed to load Following")
            }
        }
    }

    fun loadMoreForYou() {
        val current = (_forYouState.value as? FeedUiState.Ready)?.items.orEmpty()
        viewModelScope.launch {
            runCatching {
                val more = ShortsRepository.fetchForYouFeed(
                    queries = listOf("viral shorts", "science shorts", "art shorts"),
                    seed = System.currentTimeMillis()
                )
                val existingIds = current.map { it.id }.toSet()
                val appended = more.filter { it.id !in existingIds }
                _forYouState.value = FeedUiState.Ready(
                    items = current + appended,
                    exhausted = appended.isEmpty()
                )
            }
        }
    }

    fun removeClipFromCurrentFeed(videoId: String) {
        removeWhere { it.id == videoId }
    }

    fun removeCreatorFromCurrentFeed(creatorId: String) {
        removeWhere { it.creatorId == creatorId }
    }

    private fun removeWhere(predicate: (ValidatedShort) -> Boolean) {
        (_forYouState.value as? FeedUiState.Ready)?.let { state ->
            val filtered = state.items.filterNot(predicate)
            _forYouState.value = if (filtered.isEmpty()) FeedUiState.EmptyResults else state.copy(items = filtered)
        }
        (_followingState.value as? FeedUiState.Ready)?.let { state ->
            val filtered = state.items.filterNot(predicate)
            _followingState.value = if (filtered.isEmpty()) FeedUiState.EmptyResults else state.copy(items = filtered)
        }
    }

    fun toggleFollow(short: ValidatedShort) {
        viewModelScope.launch {
            val isCurrentlyFollowed = short.creatorId in _followedCreatorIds.value
            if (isCurrentlyFollowed) {
                SubscriptionHelper.unsubscribe(short.creatorId)
                _followedCreatorIds.value = _followedCreatorIds.value - short.creatorId
            } else {
                SubscriptionHelper.subscribe(
                    channelId = short.creatorId,
                    name = short.creatorName,
                    uploaderAvatar = short.creatorAvatarUrl,
                    verified = short.creatorVerified
                )
                _followedCreatorIds.value = _followedCreatorIds.value + short.creatorId
                // Immediately refresh Following feed so newly followed creator's Shorts appear
                val currentFollowing = (_followingState.value as? FeedUiState.Ready)?.items.orEmpty()
                if (currentFollowing.none { it.id == short.id }) {
                    _followingState.value = FeedUiState.Ready(listOf(short) + currentFollowing)
                }
                loadFollowing(forceRefresh = true)
            }
        }
    }
}

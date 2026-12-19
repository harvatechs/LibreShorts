package com.github.libretube.shorts

import android.net.Uri
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.SubscriptionHelper
import com.github.libretube.api.obj.ContentItem
import com.github.libretube.api.obj.StreamItem
import com.github.libretube.api.obj.Streams
import com.github.libretube.api.toTabDataString
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.db.DatabaseHolder.Database
import com.github.libretube.db.obj.HiddenCreatorEntity
import com.github.libretube.db.obj.HiddenShortEntity
import com.github.libretube.db.obj.LikedShortEntity
import com.github.libretube.db.obj.SavedShortEntity
import com.github.libretube.db.obj.ShortsEvidenceEntity
import com.github.libretube.db.obj.WatchHistoryItem
import com.github.libretube.extensions.toID
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.obj.ChannelIdentifier
import com.github.libretube.ui.dialogs.ShareDialog.Companion.YOUTUBE_FRONTEND_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler

/**
 * Central repository for Shorts discovery, eligibility verification, caching,
 * and local library actions (saves, likes, hidden items/creators, history).
 */
object ShortsRepository {
    private const val MAX_PAGES_PER_REFILL = 3
    private const val MAX_CONCURRENT_CHECKS = 2
    private const val STREAM_CACHE_MAX_SIZE = 30
    private const val STREAM_CACHE_TTL_MS = 10L * 60L * 1000L
    private const val SEARCH_CACHE_TTL_MS = 5L * 60L * 1000L

    private data class CachedPlayback(val resolution: PlaybackResolution, val cachedAtMs: Long)
    private data class CachedSearch(val result: FeedPageResult, val cachedAtMs: Long)

    private val playbackCache = object : LinkedHashMap<String, CachedPlayback>(STREAM_CACHE_MAX_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedPlayback>?): Boolean =
            size > STREAM_CACHE_MAX_SIZE
    }
    private val searchCache = HashMap<String, CachedSearch>()
    private val cacheLock = Any()

    private val dao get() = Database.shortsDao()
    private val mediaRepo get() = MediaServiceRepository.instance

    data class FeedPageResult(
        val items: List<ValidatedShort>,
        val exhausted: Boolean,
        val nextCursor: String? = null
    )

    data class PlaybackResolution(
        val short: ValidatedShort,
        val streams: Streams
    )

    fun observeSavedShorts(): Flow<List<ValidatedShort>> =
        dao.observeSavedShorts().map { list -> list.map { it.toValidatedShort() } }

    fun observeLikedShorts(): Flow<List<ValidatedShort>> =
        dao.observeLikedShorts().map { list -> list.map { it.toValidatedShort() } }

    fun observeHiddenCreators(): Flow<List<HiddenCreatorEntity>> =
        dao.observeHiddenCreators()

    suspend fun isSaved(videoId: String): Boolean = withContext(Dispatchers.IO) {
        dao.isSaved(videoId)
    }

    suspend fun isLiked(videoId: String): Boolean = withContext(Dispatchers.IO) {
        dao.isLiked(videoId)
    }

    suspend fun toggleSave(short: ValidatedShort): Boolean = withContext(Dispatchers.IO) {
        if (dao.isSaved(short.id)) {
            dao.unsaveShort(short.id)
            false
        } else {
            dao.saveShort(SavedShortEntity.fromValidated(short, System.currentTimeMillis()))
            true
        }
    }

    suspend fun setSaved(short: ValidatedShort, saved: Boolean) = withContext(Dispatchers.IO) {
        if (saved) {
            dao.saveShort(SavedShortEntity.fromValidated(short, System.currentTimeMillis()))
        } else {
            dao.unsaveShort(short.id)
        }
    }

    suspend fun likeOnce(short: ValidatedShort): Boolean = withContext(Dispatchers.IO) {
        if (!dao.isLiked(short.id)) {
            dao.likeShort(LikedShortEntity.fromValidated(short, System.currentTimeMillis()))
        }
        true
    }

    suspend fun toggleLike(short: ValidatedShort): Boolean = withContext(Dispatchers.IO) {
        if (dao.isLiked(short.id)) {
            dao.unlikeShort(short.id)
            false
        } else {
            dao.likeShort(LikedShortEntity.fromValidated(short, System.currentTimeMillis()))
            true
        }
    }

    suspend fun hideShort(videoId: String) = withContext(Dispatchers.IO) {
        dao.hideShort(HiddenShortEntity(videoId, System.currentTimeMillis()))
    }

    suspend fun unhideShort(videoId: String) = withContext(Dispatchers.IO) {
        dao.unhideShort(videoId)
    }

    suspend fun hideCreator(creatorId: String, creatorName: String) = withContext(Dispatchers.IO) {
        dao.hideCreator(HiddenCreatorEntity(creatorId, creatorName, System.currentTimeMillis()))
    }

    suspend fun unhideCreator(creatorId: String) = withContext(Dispatchers.IO) {
        dao.unhideCreator(creatorId)
    }

    suspend fun recordMeaningfulWatch(short: ValidatedShort, watchedMs: Long) = withContext(Dispatchers.IO) {
        val watchHistoryEnabled = PreferenceHelper.getBoolean(PreferenceKeys.WATCH_HISTORY_TOGGLE, true)
        if (!watchHistoryEnabled) return@withContext
        val minRequiredMs = minOf(2000L, (short.durationSeconds ?: 2L) * 1000L)
        if (watchedMs < minRequiredMs) return@withContext

        Database.watchHistoryDao().insert(
            WatchHistoryItem(
                videoId = short.id,
                title = short.title,
                uploadDate = short.uploadedDate?.let {
                    runCatching { kotlinx.datetime.LocalDate.parse(it) }.getOrNull()
                },
                uploader = short.creatorName,
                uploaderUrl = short.creatorId,
                uploaderAvatar = short.creatorAvatarUrl,
                thumbnailUrl = short.thumbnailUrl,
                duration = short.durationSeconds,
                isShort = true
            )
        )
    }

    /**
     * Fetches Shorts from a creator's native "shorts" channel tab.
     */
    suspend fun fetchCreatorShorts(
        channelId: String,
        nextPage: String? = null
    ): FeedPageResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val url = "$YOUTUBE_FRONTEND_URL/channel/$channelId/shorts"
        val handler = ListLinkHandler(url, url, channelId, listOf("shorts"), "")
        val response = mediaRepo.getChannelTab(handler.toTabDataString(), nextPage)

        val validated = response.content.mapNotNull { item ->
            validateContentItem(
                item = item,
                nowMillis = now,
                evidenceType = ShortsPolicy.EvidenceType.NATIVE_SHORTS_TAB,
                providerContext = "channel_shorts_tab:$channelId"
            )
        }
        persistValidatedEvidence(validated)
        val exhausted = response.nextpage == null || response.nextpage == nextPage
        FeedPageResult(validated, exhausted, response.nextpage)
    }

    /**
     * Builds the Following feed strictly from followed creators' native Shorts tabs.
     */
    suspend fun fetchFollowingShorts(limitPerCreator: Int = 6): List<ValidatedShort> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val hiddenCreators = dao.getHiddenCreators().map { it.creatorId }.toSet()
        val hiddenShorts = dao.getHiddenShortIds().toSet()
        val subs = SubscriptionHelper.getSubscriptions()
            .filter { it.url.toID() !in hiddenCreators }

        if (subs.isEmpty()) return@withContext emptyList()

        val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
        val all = coroutineScope {
            subs.take(15).map { sub ->
                async {
                    semaphore.withPermit {
                        runCatching {
                            val channelId = sub.url.toID()
                            fetchCreatorShorts(channelId).items.take(limitPerCreator)
                        }.getOrDefault(emptyList())
                    }
                }
            }.awaitAll().flatten()
        }

        val ranked = ShortsRanker.rank(
            candidates = all,
            context = ShortsRanker.RankingContext(
                followedCreatorIds = subs.map { it.url.toID() }.toSet(),
                hiddenCreatorIds = hiddenCreators,
                hiddenVideoIds = hiddenShorts,
                nowMillis = now,
                seed = now / 60_000L
            )
        )
        ranked
    }

    /**
     * Searches for Shorts-only results using bounded pagination and ShortsPolicy filtering.
     */
    suspend fun searchShorts(
        query: String,
        initialNextPage: String? = null,
        maxPages: Int = MAX_PAGES_PER_REFILL
    ): FeedPageResult = withContext(Dispatchers.IO) {
        val cacheKey = "${query.lowercase().trim()}|$initialNextPage|${LibreShortsPreferences.isParentalModeEnabled}"
        if (initialNextPage == null) {
            synchronized(cacheLock) {
                searchCache[cacheKey]?.let { entry ->
                    if (System.currentTimeMillis() - entry.cachedAtMs <= SEARCH_CACHE_TTL_MS) {
                        return@withContext entry.result
                    }
                    searchCache.remove(cacheKey)
                }
            }
        }

        val now = System.currentTimeMillis()
        val hiddenCreators = dao.getHiddenCreators().map { it.creatorId }.toSet()
        val hiddenShorts = dao.getHiddenShortIds().toSet()

        // Launch videos and channels searches in parallel for fast Shorts discovery
        val (videoPage, channelResults) = coroutineScope {
            val videosDeferred = async {
                runCatching {
                    if (initialNextPage == null) mediaRepo.getSearchResults(query, "videos")
                    else mediaRepo.getSearchResultsNextPage(query, "videos", initialNextPage)
                }.getOrNull()
            }
            val channelsDeferred = async {
                if (initialNextPage == null) {
                    runCatching {
                        mediaRepo.getSearchResults(query, "channels")
                            .items
                            .filter { it.type == StreamItem.TYPE_CHANNEL }
                            .take(2)
                    }.getOrDefault(emptyList())
                } else emptyList()
            }
            videosDeferred.await() to channelsDeferred.await()
        }

        val collected = mutableListOf<ValidatedShort>()
        videoPage?.items?.mapNotNull { item ->
            if (item.isShort != true) return@mapNotNull null
            validateContentItem(
                item = item,
                nowMillis = now,
                evidenceType = ShortsPolicy.EvidenceType.EXPLICIT_SHORT_FLAG,
                providerContext = "search:$query"
            )
        }?.filter {
            it.id !in hiddenShorts &&
                it.creatorId !in hiddenCreators &&
                LibreShortsPreferences.isContentAllowedByParentalMode(it.title, it.description)
        }?.let { collected.addAll(it) }

        val deduped = collected.distinctBy { it.id }.toMutableList()
        if (deduped.size < 4 && channelResults.isNotEmpty()) {
            val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
            val channelShorts = coroutineScope {
                channelResults.map { ch ->
                    async {
                        semaphore.withPermit {
                            runCatching { fetchCreatorShorts(ch.url.toID()).items.take(6) }
                                .getOrDefault(emptyList())
                        }
                    }
                }.awaitAll().flatten()
            }.filter {
                it.id !in hiddenShorts &&
                    it.creatorId !in hiddenCreators &&
                    LibreShortsPreferences.isContentAllowedByParentalMode(it.title, it.description)
            }
            deduped.addAll(channelShorts)
        }

        val finalItems = deduped.distinctBy { it.id }
        persistValidatedEvidence(finalItems)
        val result = FeedPageResult(finalItems, videoPage?.nextpage == null, videoPage?.nextpage)
        if (initialNextPage == null && finalItems.isNotEmpty()) {
            synchronized(cacheLock) {
                searchCache[cacheKey] = CachedSearch(result, System.currentTimeMillis())
            }
        }
        result
    }

    /**
     * Discovery feed ("For You"): combines followed creators' Shorts and eligible Shorts discovery.
     */
    suspend fun fetchForYouFeed(
        queries: List<String>? = null,
        seed: Long = System.currentTimeMillis() / 60_000L
    ): List<ValidatedShort> = withContext(Dispatchers.IO) {
        if (LibreShortsPreferences.isAutoFeedFollowingOnly) {
            return@withContext fetchFollowingShorts(limitPerCreator = 8)
                .filter { LibreShortsPreferences.isContentAllowedByParentalMode(it.title, it.description) }
        }

        val now = System.currentTimeMillis()
        val hiddenCreators = dao.getHiddenCreators().map { it.creatorId }.toSet()
        val hiddenShorts = dao.getHiddenShortIds().toSet()
        val followedIds = runCatching {
            SubscriptionHelper.getSubscriptionChannelIds().toSet()
        }.getOrDefault(emptySet())

        val selectedTopics = LibreShortsPreferences.getSelectedTopics()
        val effectiveQueries = queries ?: if (selectedTopics.isNotEmpty()) {
            selectedTopics.map { "$it shorts" }
        } else {
            listOf("shorts", "trending shorts")
        }

        val candidates = mutableListOf<ValidatedShort>()
        if (followedIds.isNotEmpty()) {
            candidates.addAll(runCatching { fetchFollowingShorts(limitPerCreator = 4) }.getOrDefault(emptyList()))
        }

        val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
        val discovery = coroutineScope {
            effectiveQueries.take(2).map { q ->
                async {
                    semaphore.withPermit {
                        runCatching { searchShorts(q, maxPages = 1).items }.getOrDefault(emptyList())
                    }
                }
            }.awaitAll().flatten()
        }
        candidates.addAll(discovery)

        // If search lockups omit isShortFormContent, pull verified Shorts from creators' native Shorts tabs
        if (candidates.size < 4) {
            val channelDiscovery = runCatching {
                mediaRepo.getSearchResults(effectiveQueries.firstOrNull() ?: "shorts", "channels")
                    .items
                    .filter { it.type == StreamItem.TYPE_CHANNEL }
                    .take(3)
            }.getOrDefault(emptyList())

            val tabShorts = coroutineScope {
                channelDiscovery.map { ch ->
                    async {
                        semaphore.withPermit {
                            runCatching { fetchCreatorShorts(ch.url.toID()).items.take(4) }
                                .getOrDefault(emptyList())
                        }
                    }
                }.awaitAll().flatten()
            }
            candidates.addAll(tabShorts)
        }

        val parentalFiltered = candidates.filter {
            LibreShortsPreferences.isContentAllowedByParentalMode(it.title, it.description)
        }

        ShortsRanker.rank(
            candidates = parentalFiltered,
            context = ShortsRanker.RankingContext(
                followedCreatorIds = followedIds,
                hiddenCreatorIds = hiddenCreators,
                hiddenVideoIds = hiddenShorts,
                nowMillis = now,
                seed = seed
            )
        )
    }

    fun getCachedPlayback(videoId: String): PlaybackResolution? {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val entry = playbackCache[videoId] ?: return null
            if (now - entry.cachedAtMs > STREAM_CACHE_TTL_MS) {
                playbackCache.remove(videoId)
                return null
            }
            return entry.resolution
        }
    }

    private fun putCachedPlayback(videoId: String, resolution: PlaybackResolution) {
        synchronized(cacheLock) {
            playbackCache[videoId] = CachedPlayback(resolution, System.currentTimeMillis())
        }
    }

    suspend fun prefetchShort(short: ValidatedShort) = withContext(Dispatchers.IO) {
        if (getCachedPlayback(short.id) != null) return@withContext
        runCatching { resolveForPlayback(short) }
    }

    /**
     * Revalidates a Short right before playback handoff.
     * Uses bounded in-memory cache first for instant swipe transitions.
     */
    suspend fun resolveForPlayback(short: ValidatedShort): Result<PlaybackResolution> = withContext(Dispatchers.IO) {
        getCachedPlayback(short.id)?.let { cached ->
            return@withContext Result.success(cached)
        }
        runCatching {
            val now = System.currentTimeMillis()
            val cachedEvidence = dao.getEvidence(short.id)?.toEvidence() ?: ShortsPolicy.ShortsEvidence(
                videoId = short.id,
                source = short.source,
                evidenceType = short.evidenceType,
                classifiedAtMillis = short.classifiedAtMillis,
                providerContext = short.providerContext,
                policyVersion = short.policyVersion
            )

            val streams = mediaRepo.getStreams(short.id)
            val isLiveOrUpcoming = streams.isLive || streams.duration == null || streams.duration <= 0L
            val kind = if (isLiveOrUpcoming) ShortsPolicy.ItemKind.LIVE else ShortsPolicy.ItemKind.VIDEO

            // Only override evidenceType if streams explicitly confirms short, or preserve NATIVE_SHORTS_TAB
            val effectiveEvidence = if (streams.isShort) {
                cachedEvidence.copy(
                    evidenceType = ShortsPolicy.EvidenceType.EXPLICIT_SHORT_FLAG,
                    kind = kind,
                    classifiedAtMillis = now
                )
            } else {
                cachedEvidence.copy(kind = kind)
            }

            val candidate = ShortsPolicy.CandidateShort(
                id = short.id,
                source = short.source,
                title = streams.title ?: short.title,
                creatorId = streams.uploaderUrl?.toID() ?: short.creatorId,
                creatorName = streams.uploader ?: short.creatorName,
                creatorAvatarUrl = streams.uploaderAvatar ?: short.creatorAvatarUrl,
                creatorVerified = streams.uploaderVerified ?: short.creatorVerified,
                thumbnailUrl = streams.thumbnailUrl ?: short.thumbnailUrl,
                description = streams.description ?: short.description,
                durationSeconds = streams.duration ?: short.durationSeconds,
                views = streams.views ?: short.views,
                likes = streams.likes ?: short.likes,
                uploadedMillis = streams.uploaded?.takeIf { it > 0L } ?: short.uploadedMillis,
                soundAttribution = short.soundAttribution,
                explicitIsShort = if (streams.isShort) true else null,
                kind = kind
            )

            val revalidated = ShortsPolicy.validateOrNull(candidate, effectiveEvidence, now)
                ?: throw IllegalStateException("Clip is no longer an eligible Short")

            persistValidatedEvidence(listOf(revalidated))
            val resolution = PlaybackResolution(revalidated, streams)
            putCachedPlayback(short.id, resolution)
            resolution
        }
    }

    /**
     * Resolves an inbound candidate video ID (from a deep link) strictly through ShortsPolicy.
     */
    suspend fun resolveInboundShortId(videoId: String): ValidatedShort? = withContext(Dispatchers.IO) {
        if (!ShortsPolicy.isValidVideoId(videoId)) return@withContext null
        val now = System.currentTimeMillis()
        val cached = dao.getEvidence(videoId)?.toEvidence()
        val streams = runCatching { mediaRepo.getStreams(videoId) }.getOrNull() ?: return@withContext null

        val kind = if (streams.isLive || streams.duration == null || streams.duration <= 0L) {
            ShortsPolicy.ItemKind.LIVE
        } else {
            ShortsPolicy.ItemKind.VIDEO
        }

        val evidence = when {
            streams.isShort -> ShortsPolicy.ShortsEvidence(
                videoId = videoId,
                source = "newpipe",
                evidenceType = ShortsPolicy.EvidenceType.EXPLICIT_SHORT_FLAG,
                kind = kind,
                classifiedAtMillis = now,
                providerContext = "inbound_link"
            )
            cached != null -> cached.copy(kind = kind)
            else -> ShortsPolicy.ShortsEvidence(
                videoId = videoId,
                source = "newpipe",
                evidenceType = ShortsPolicy.EvidenceType.EXPLICIT_NEGATIVE,
                isExplicitOrdinary = true,
                kind = kind,
                classifiedAtMillis = now,
                providerContext = "inbound_link"
            )
        }

        val candidate = ShortsPolicy.CandidateShort(
            id = videoId,
            source = "newpipe",
            title = streams.title.orEmpty(),
            creatorId = streams.uploaderUrl?.toID().orEmpty(),
            creatorName = streams.uploader.orEmpty(),
            creatorAvatarUrl = streams.uploaderAvatar,
            creatorVerified = streams.uploaderVerified == true,
            thumbnailUrl = streams.thumbnailUrl,
            description = streams.description,
            durationSeconds = streams.duration,
            views = streams.views,
            likes = streams.likes,
            uploadedMillis = streams.uploaded ?: 0L,
            explicitIsShort = if (streams.isShort) true else false,
            kind = kind
        )

        val validated = ShortsPolicy.validateOrNull(candidate, evidence, now)
        if (validated != null) {
            persistValidatedEvidence(listOf(validated))
        }
        validated
    }

    private fun validateContentItem(
        item: ContentItem,
        nowMillis: Long,
        evidenceType: ShortsPolicy.EvidenceType,
        providerContext: String
    ): ValidatedShort? {
        if (item.type != StreamItem.TYPE_STREAM) return null
        val id = item.url.toID()
        val isLiveOrUpcoming = (item.isShort != true && evidenceType != ShortsPolicy.EvidenceType.NATIVE_SHORTS_TAB && item.duration <= 0L) ||
            item.uploaded > nowMillis
        val kind = if (isLiveOrUpcoming) ShortsPolicy.ItemKind.LIVE else ShortsPolicy.ItemKind.VIDEO

        val evidence = ShortsPolicy.ShortsEvidence(
            videoId = id,
            source = "newpipe",
            evidenceType = evidenceType,
            kind = kind,
            classifiedAtMillis = nowMillis,
            providerContext = providerContext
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
        return ShortsPolicy.validateOrNull(candidate, evidence, nowMillis)
    }

    private suspend fun persistValidatedEvidence(items: List<ValidatedShort>) {
        if (items.isEmpty()) return
        dao.upsertEvidences(items.map {
            ShortsEvidenceEntity(
                videoId = it.id,
                source = it.source,
                evidenceType = it.evidenceType.name,
                isExplicitOrdinary = false,
                classifiedAtMillis = it.classifiedAtMillis,
                providerContext = it.providerContext,
                policyVersion = it.policyVersion
            )
        })
    }

    suspend fun purgeExpiredEvidence() = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - ShortsPolicy.DEFAULT_EVIDENCE_TTL_MS
        dao.purgeStaleEvidence(ShortsPolicy.POLICY_VERSION, cutoff)
    }
}

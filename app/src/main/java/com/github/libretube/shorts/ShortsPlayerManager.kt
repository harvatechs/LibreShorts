package com.github.libretube.shorts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.github.libretube.api.obj.Streams
import com.github.libretube.helpers.PlayerHelper
import com.github.libretube.util.YoutubeHlsPlaylistParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Single-owner ExoPlayer controller for the vertical Shorts pager.
 * Binds playback strictly by (shortId, generation) so late callbacks from
 * superseded pages are ignored.
 */
@OptIn(UnstableApi::class)
class ShortsPlayerManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onClipError: (ValidatedShort, String) -> Unit,
    private val onClipEndedForAutoSwipe: (() -> Unit)? = null
) {
    private val trackSelector = DefaultTrackSelector(context)
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null

    private var activeGeneration: Long = 0L
    private var activeShort: ValidatedShort? = null
    private var activePoster: ImageView? = null
    private var activeScrubber: SeekBar? = null
    private var resolveJob: Job? = null

    private var userPaused: Boolean = false
    private var overlayPaused: Boolean = false
    private var wasPlayingBeforeOverlay: Boolean = false
    var isMuted: Boolean = false
        private set
    var playbackSpeed: Float = 1.0f
        private set
    var captionsEnabled: Boolean = false
        private set

    private var watchRecordedForId: String? = null
    private var playbackStartedAtMs: Long = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val progressRunnable = object : Runnable {
        override fun run() {
            val p = player ?: return
            val short = activeShort
            val scrubber = activeScrubber
            if (p.isPlaying && p.duration > 0L) {
                scrubber?.max = p.duration.toInt()
                scrubber?.progress = p.currentPosition.toInt()
                if (short != null && watchRecordedForId != short.id) {
                    val elapsed = System.currentTimeMillis() - playbackStartedAtMs
                    if (elapsed >= 2000L || p.currentPosition >= 2000L) {
                        watchRecordedForId = short.id
                        scope.launch {
                            ShortsRepository.recordMeaningfulWatch(short, elapsed)
                        }
                    }
                }
            }
            handler.postDelayed(this, 200L)
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        val existing = player
        if (existing != null) return existing

        // Fast-start adaptive track selection (caps at 720p portrait in data saver, starts fast otherwise)
        val dataSaver = com.github.libretube.helpers.PreferenceHelper.getBoolean(
            com.github.libretube.constants.PreferenceKeys.DATA_SAVER_MODE,
            false
        )
        trackSelector.parameters = trackSelector.buildUponParameters()
            .setMaxVideoSize(if (dataSaver) 480 else 1080, if (dataSaver) 854 else 1920)
            .setPreferredTextLanguage(null)
            .build()

        val created = PlayerHelper.createPlayer(context, trackSelector).apply {
            repeatMode = if (LibreShortsPreferences.isTvModeAutoSwipeEnabled) {
                Player.REPEAT_MODE_OFF
            } else {
                Player.REPEAT_MODE_ONE
            }
            volume = if (isMuted) 0f else 1f
            playbackParameters = PlaybackParameters(playbackSpeed)
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && LibreShortsPreferences.isTvModeAutoSwipeEnabled) {
                        onClipEndedForAutoSwipe?.invoke()
                    }
                }

                override fun onRenderedFirstFrame() {
                    val poster = activePoster ?: return
                    if (ShortsMotionHelper.isReduceMotionEnabled(context)) {
                        poster.isVisible = false
                    } else {
                        poster.animate()
                            .alpha(0f)
                            .setDuration(150L)
                            .withEndAction { poster.isVisible = false }
                            .start()
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) {
                        if (playbackStartedAtMs == 0L) {
                            playbackStartedAtMs = System.currentTimeMillis()
                        }
                        handler.removeCallbacks(progressRunnable)
                        handler.post(progressRunnable)
                    } else {
                        handler.removeCallbacks(progressRunnable)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    val short = activeShort ?: return
                    onClipError(short, error.localizedMessage ?: "Playback failed")
                }
            })
        }

        playerView = PlayerView(context).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            this.player = created
            setKeepContentOnPlayerReset(false)
        }
        player = created
        return created
    }

    fun attachAndPlay(
        short: ValidatedShort,
        container: ViewGroup,
        poster: ImageView,
        scrubber: SeekBar
    ) {
        val generation = ++activeGeneration
        resolveJob?.cancel()
        handler.removeCallbacks(progressRunnable)

        activeShort = short
        activePoster = poster
        activeScrubber = scrubber
        userPaused = false
        overlayPaused = false
        watchRecordedForId = null
        playbackStartedAtMs = 0L

        poster.animate().cancel()
        poster.alpha = 1f
        poster.isVisible = true
        scrubber.progress = 0

        val exo = ensurePlayer()
        exo.stop()
        exo.clearMediaItems()

        val pv = playerView ?: return
        (pv.parent as? ViewGroup)?.removeView(pv)
        container.removeAllViews()
        container.addView(
            pv,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // Fast path: if already prefetched in memory cache, prepare immediately on this frame!
        val cached = ShortsRepository.getCachedPlayback(short.id)
        if (cached != null) {
            prepareStreams(cached.streams, exo)
            return
        }

        resolveJob = scope.launch {
            val result = ShortsRepository.resolveForPlayback(short)
            if (generation != activeGeneration) return@launch

            result.onSuccess { resolution ->
                if (generation != activeGeneration) return@launch
                prepareStreams(resolution.streams, exo)
            }.onFailure { err ->
                if (generation != activeGeneration) return@launch
                onClipError(short, err.localizedMessage ?: "Clip unavailable")
            }
        }
    }

    fun prefetchAdjacent(items: List<ValidatedShort>, currentPos: Int) {
        val dataSaver = com.github.libretube.helpers.PreferenceHelper.getBoolean(
            com.github.libretube.constants.PreferenceKeys.DATA_SAVER_MODE,
            false
        )
        if (dataSaver) return
        val targets = listOf(currentPos + 1, currentPos + 2)
            .filter { it in items.indices }
            .map { items[it] }
        targets.forEach { target ->
            scope.launch {
                ShortsRepository.prefetchShort(target)
            }
        }
    }

    private fun prepareStreams(streams: Streams, exo: ExoPlayer) {
        val validVideoStreams = streams.videoStreams.filter { it.url?.startsWith("sabr://") != true }
        when {
            validVideoStreams.isNotEmpty() -> {
                val dashUri = PlayerHelper.createDashSource(
                    streams.copy(videoStreams = validVideoStreams),
                    context
                )
                val mediaItem = MediaItem.Builder()
                    .setUri(dashUri)
                    .setMimeType(MimeTypes.APPLICATION_MPD)
                    .build()
                exo.setMediaItem(mediaItem)
            }
            !streams.hls.isNullOrBlank() -> {
                val hlsSource = HlsMediaSource.Factory(DefaultDataSource.Factory(context))
                    .setPlaylistParserFactory(YoutubeHlsPlaylistParser.Factory())
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(streams.hls.toUri())
                            .setMimeType(MimeTypes.APPLICATION_M3U8)
                            .build()
                    )
                exo.setMediaSource(hlsSource)
            }
            else -> {
                activeShort?.let { onClipError(it, "No playable stream found") }
                return
            }
        }

        applyCaptionsState()
        exo.repeatMode = if (LibreShortsPreferences.isTvModeAutoSwipeEnabled) {
            Player.REPEAT_MODE_OFF
        } else {
            Player.REPEAT_MODE_ONE
        }
        exo.prepare()
        exo.playWhenReady = !userPaused && !overlayPaused
    }

    fun setTemporarySpeed(tempSpeed: Float?) {
        val target = tempSpeed ?: playbackSpeed
        player?.playbackParameters = PlaybackParameters(target)
    }

    fun togglePlayPause(): Boolean {
        val exo = player ?: return false
        userPaused = exo.isPlaying
        exo.playWhenReady = !userPaused
        return !userPaused
    }

    fun isCurrentlyPlaying(): Boolean = player?.isPlaying == true

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        player?.volume = if (muted) 0f else 1f
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed
        player?.playbackParameters = PlaybackParameters(speed)
    }

    fun setCaptionsEnabled(enabled: Boolean) {
        captionsEnabled = enabled
        applyCaptionsState()
    }

    private fun applyCaptionsState() {
        trackSelector.parameters = trackSelector.buildUponParameters()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !captionsEnabled)
            .build()
    }

    fun pauseForOverlay() {
        val exo = player ?: return
        wasPlayingBeforeOverlay = exo.isPlaying || (!userPaused && exo.playWhenReady)
        overlayPaused = true
        exo.playWhenReady = false
    }

    fun resumeAfterOverlay() {
        val exo = player ?: return
        overlayPaused = false
        if (wasPlayingBeforeOverlay && !userPaused) {
            exo.playWhenReady = true
        }
    }

    fun pauseForBackground() {
        player?.playWhenReady = false
    }

    fun resumeFromForeground() {
        if (!userPaused && !overlayPaused) {
            player?.playWhenReady = true
        }
    }

    fun release() {
        activeGeneration++
        resolveJob?.cancel()
        handler.removeCallbacks(progressRunnable)
        (playerView?.parent as? ViewGroup)?.removeView(playerView)
        playerView?.player = null
        playerView = null
        player?.release()
        player = null
        activeShort = null
        activePoster = null
        activeScrubber = null
    }
}

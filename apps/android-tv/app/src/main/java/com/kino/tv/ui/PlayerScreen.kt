@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import com.kino.tv.R

import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.kino.tv.data.IntroSegment
import com.kino.tv.data.ContinueWatchingItem
import com.kino.tv.data.UserDataRepository
import com.kino.tv.util.getUnsafeOkHttpClient
import com.kino.tv.data.StreamInfo
import com.kino.tv.data.StreamSource
import com.kino.tv.data.TmdbRepository
import com.kino.tv.data.TvEpisode
import com.kino.tv.data.TvSeason
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class OptionsMenuLevel {
    MAIN, SERVER, AUDIO, SUBTITLES, EPISODES, QUALITY, SPEED
}

fun getServerName(src: StreamSource): String {
    if (src.provider.isNotEmpty()) {
        return when {
            src.provider.contains("Vexon", ignoreCase = true) -> "Vexon CDN"
            src.provider.contains("BigBang", ignoreCase = true) -> "BigBang CDN"
            src.provider.contains("Orion", ignoreCase = true) -> "Orion"
            else -> src.provider
        }
    }
    return when {
        src.name.contains("Vexon", ignoreCase = true) -> "Vexon CDN"
        src.name.contains("BigBang", ignoreCase = true) -> "BigBang CDN"
        src.name.contains("Orion", ignoreCase = true) -> "Orion"
        src.name.contains("Astra", ignoreCase = true) -> "Astra"
        src.name.contains("Nova", ignoreCase = true) -> "Nova"
        src.name.contains("Direct", ignoreCase = true) -> "Direct CDN"
        else -> src.name.substringBefore("·").substringBefore("-").trim().ifEmpty { "Server 1" }
    }
}

data class AudioTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val mediaTrackGroup: TrackGroup,
    val label: String,
    val language: String,
    val isSelected: Boolean
)

data class UnifiedAudioTrack(
    val id: String,
    val displayName: String,
    val isSelected: Boolean,
    val exoTrackOption: AudioTrackOption? = null,
    val externalSource: StreamSource? = null
)

fun cleanAudioLanguageName(rawName: String): String {
    val cleaned = rawName
        .replace(Regex("^[a-zA-Z0-9_-]+\\s*[·•\\-:]\\s*"), "")
        .replace(Regex("\\b(HLS|MP4|Stream\\s*\\d*|Multi-Audio)\\b", RegexOption.IGNORE_CASE), "")
        .trim()

    return when {
        cleaned.isEmpty() || cleaned.equals("Original", ignoreCase = true) -> "English [Original]"
        cleaned.equals("Hindi", ignoreCase = true) -> "Hindi"
        cleaned.equals("Spanish", ignoreCase = true) -> "Spanish"
        cleaned.contains("Latin", ignoreCase = true) -> "Spanish (Latin America)"
        cleaned.contains("Brazil", ignoreCase = true) -> "Portuguese (Brazil)"
        cleaned.equals("French", ignoreCase = true) -> "French"
        cleaned.equals("Russian", ignoreCase = true) -> "Russian"
        cleaned.equals("Ukrainian", ignoreCase = true) -> "Ukrainian"
        cleaned.equals("German", ignoreCase = true) -> "German"
        cleaned.equals("Telugu", ignoreCase = true) -> "Telugu"
        cleaned.equals("Tamil", ignoreCase = true) -> "Tamil"
        cleaned.equals("Kannada", ignoreCase = true) -> "Kannada"
        cleaned.equals("Japanese", ignoreCase = true) -> "Japanese"
        cleaned.equals("Korean", ignoreCase = true) -> "Korean"
        cleaned.equals("Italian", ignoreCase = true) -> "Italian"
        cleaned.equals("Turkish", ignoreCase = true) -> "Turkish"
        cleaned.equals("Arabic", ignoreCase = true) -> "Arabic"
        else -> cleaned
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PlayerScreen(
    tmdbId: Long = 0L,
    isMovie: Boolean = true,
    title: String,
    season: Int = 1,
    episode: Int = 1,
    posterPath: String? = null,
    backdropPath: String? = null,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val userDataRepo = remember { UserDataRepository.getInstance(context) }
    val isInWatchlist = remember(tmdbId, userDataRepo.watchlist.value) {
        if (tmdbId > 0) userDataRepo.isInWatchlist(tmdbId) else false
    }

    var currentPosterPath by remember(tmdbId) { mutableStateOf(posterPath) }
    var currentBackdropPath by remember(tmdbId) { mutableStateOf(backdropPath) }

    LaunchedEffect(tmdbId, isMovie) {
        if (tmdbId > 0 && (currentPosterPath.isNullOrBlank() || currentBackdropPath.isNullOrBlank())) {
            val existing = userDataRepo.continueWatching.value.find { it.tmdbId == tmdbId }
            if (currentPosterPath.isNullOrBlank() && !existing?.posterPath.isNullOrBlank()) {
                currentPosterPath = existing?.posterPath
            }
            if (currentBackdropPath.isNullOrBlank() && !existing?.backdropPath.isNullOrBlank()) {
                currentBackdropPath = existing?.backdropPath
            }
            if (currentPosterPath.isNullOrBlank() || currentBackdropPath.isNullOrBlank()) {
                val details = repository.getMediaDetails(tmdbId, isMovie)
                if (details != null) {
                    if (currentPosterPath.isNullOrBlank()) currentPosterPath = details.posterPath
                    if (currentBackdropPath.isNullOrBlank()) currentBackdropPath = details.backdropPath
                }
            }
        }
    }

    var currentSeasonNum by remember { mutableIntStateOf(season) }
    var currentEpisodeNum by remember { mutableIntStateOf(episode) }
    var currentEpisodeTitle by remember { mutableStateOf("") }

    var streamInfo by remember { mutableStateOf<StreamInfo?>(null) }
    var activeStreamUrl by remember { mutableStateOf<String?>(null) }
    var activeReferer by remember { mutableStateOf("") }
    var introSegments by remember { mutableStateOf<List<IntroSegment>>(emptyList()) }
    var availableSeasons by remember { mutableStateOf<List<TvSeason>>(emptyList()) }
    var availableEpisodes by remember { mutableStateOf<List<TvEpisode>>(emptyList()) }
    var selectedSeasonForDrawer by remember { mutableIntStateOf(season) }

    var availableAudioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var selectedQuality by remember { mutableStateOf("Auto") }
    var selectedSubtitle by remember { mutableStateOf("Off") }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var lastSeekTimestamp by remember { mutableLongStateOf(0L) }
    var seekDirection by remember { mutableIntStateOf(0) }
    var consecutiveSeekSteps by remember { mutableIntStateOf(0) }
    var seekIndicatorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lastSeekTimestamp) {
        if (lastSeekTimestamp > 0L) {
            delay(1200)
            seekIndicatorText = null
            consecutiveSeekSteps = 0
            seekDirection = 0
        }
    }

    val allSources = remember(streamInfo?.sources, activeStreamUrl) {
        val s = streamInfo?.sources ?: emptyList()
        if (s.isEmpty() && activeStreamUrl != null) {
            listOf(StreamSource(name = title, provider = "Direct Stream", url = activeStreamUrl!!, referer = activeReferer))
        } else {
            s
        }
    }

    val availableServers = remember(allSources) {
        if (allSources.isEmpty()) {
            listOf("Default Server")
        } else {
            allSources.map { getServerName(it) }.distinct()
        }
    }

    val activeServerName = remember(allSources, activeStreamUrl, availableServers) {
        val currentSrc = allSources.find { it.url == activeStreamUrl }
        if (currentSrc != null) {
            getServerName(currentSrc)
        } else {
            availableServers.firstOrNull() ?: "Default Server"
        }
    }

    val unifiedAudioTracks = remember(availableAudioTracks, allSources, activeStreamUrl, activeServerName) {
        val list = mutableListOf<UnifiedAudioTrack>()
        val serverSources = allSources.filter { getServerName(it) == activeServerName }

        for (track in availableAudioTracks) {
            val cleanName = cleanAudioLanguageName(track.label)
            list.add(
                UnifiedAudioTrack(
                    id = "exo_${track.groupIndex}_${track.trackIndex}",
                    displayName = cleanName,
                    isSelected = track.isSelected,
                    exoTrackOption = track,
                    externalSource = null
                )
            )
        }

        for (src in serverSources) {
            val cleanName = cleanAudioLanguageName(src.name)
            val alreadyCovered = list.any { it.displayName.equals(cleanName, ignoreCase = true) }
            val isThisSourceActive = (src.url == activeStreamUrl)

            if (!alreadyCovered || isThisSourceActive) {
                val isSel = isThisSourceActive && (availableAudioTracks.isEmpty() || availableAudioTracks.none { it.isSelected })
                list.add(
                    UnifiedAudioTrack(
                        id = "src_${src.url}",
                        displayName = cleanName,
                        isSelected = isSel,
                        exoTrackOption = null,
                        externalSource = src
                    )
                )
            }
        }

        if (list.isEmpty()) {
            list.add(
                UnifiedAudioTrack(
                    id = "default",
                    displayName = "English [Original]",
                    isSelected = true,
                    exoTrackOption = null,
                    externalSource = null
                )
            )
        }

        val uniqueList = mutableListOf<UnifiedAudioTrack>()
        val seen = mutableSetOf<String>()
        for (item in list) {
            val key = item.displayName.lowercase()
            if (!seen.contains(key) || item.isSelected) {
                seen.add(key)
                uniqueList.removeAll { it.displayName.lowercase() == key && !it.isSelected }
                uniqueList.add(item)
            }
        }

        if (uniqueList.none { it.isSelected } && uniqueList.isNotEmpty()) {
            uniqueList[0] = uniqueList[0].copy(isSelected = true)
        }

        uniqueList
    }

    val activeAudioLabel = remember(unifiedAudioTracks) {
        unifiedAudioTracks.find { it.isSelected }?.displayName ?: "English [Original]"
    }

    var isOptionsOpen by remember { mutableStateOf(false) }
    var currentOptionsLevel by remember { mutableStateOf(OptionsMenuLevel.MAIN) }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var retryTrigger by remember { mutableIntStateOf(0) }
    var playbackErrorMessage by remember { mutableStateOf<String?>(null) }
    var attemptedStreamUrls by remember { mutableStateOf(setOf<String>()) }

    val exoPlayer = remember {
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setLoadControl(loadControl)
            .build()

        player.apply {
            addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlayingState: Boolean) {
                        isPlaying = isPlayingState
                    }
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = (playbackState == Player.STATE_BUFFERING)
                        if (playbackState == Player.STATE_READY) {
                            playbackErrorMessage = null
                            duration = this@apply.duration.coerceAtLeast(0L)
                        } else if (playbackState == Player.STATE_ENDED) {
                            isBuffering = false
                        }
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        Log.e("PlayerScreen", "ExoPlayer playback error: ${error.errorCodeName} (${error.errorCode})", error)
                        val failedUrl = activeStreamUrl ?: ""
                        val updatedAttempted = attemptedStreamUrls + failedUrl
                        attemptedStreamUrls = updatedAttempted

                        val errMsg = error.message ?: ""
                        val causeMsg = error.cause?.message ?: ""
                        val rootCauseMsg = error.cause?.cause?.message ?: ""
                        val fullErr = "$errMsg $causeMsg $rootCauseMsg ${error.errorCodeName}"

                        val errorToastMessage = when {
                            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                            error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                            fullErr.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) ||
                            fullErr.contains("MediaCodecVideoDecoderException", ignoreCase = true) ||
                            fullErr.contains("Decoder failed", ignoreCase = true) -> {
                                "Codec Error: Hardware cannot decode stream (${error.errorCode})"
                            }
                            fullErr.contains("403") || fullErr.contains("Forbidden", ignoreCase = true) -> {
                                "Stream Error: Geo-blocked or forbidden (HTTP 403)"
                            }
                            fullErr.contains("404") || fullErr.contains("Not Found", ignoreCase = true) -> {
                                "Stream Error: Stream offline or expired (HTTP 404)"
                            }
                            fullErr.contains("timeout", ignoreCase = true) || fullErr.contains("SocketTimeout", ignoreCase = true) -> {
                                "Network Error: Connection timed out (${error.errorCode})"
                            }
                            else -> {
                                "Playback Error: ${error.errorCodeName} (${error.errorCode})"
                            }
                        }

                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            Toast.makeText(context, errorToastMessage, Toast.LENGTH_SHORT).show()
                        }

                        // Fallback for VOD / Multi-source streams if available
                        val sources = streamInfo?.sources ?: emptyList()
                        val nextSource = sources.firstOrNull { src ->
                            src.url.isNotEmpty() && !updatedAttempted.contains(src.url)
                        }

                        if (nextSource != null) {
                            Log.i("PlayerScreen", "Auto-failing over to alternative source: ${nextSource.name}")
                            activeStreamUrl = nextSource.url
                            activeReferer = nextSource.referer
                        } else {
                            isBuffering = false
                            playbackErrorMessage = errorToastMessage
                        }
                    }
                    override fun onTracksChanged(tracks: Tracks) {
                        val tracksList = mutableListOf<AudioTrackOption>()
                        for (gIdx in 0 until tracks.groups.size) {
                            val group = tracks.groups[gIdx]
                            if (group.type == C.TRACK_TYPE_AUDIO) {
                                for (tIdx in 0 until group.length) {
                                    val format = group.getTrackFormat(tIdx)
                                    val isSel = group.isTrackSelected(tIdx)
                                    val lang = format.language ?: ""
                                    val displayLang = if (lang.isNotEmpty()) {
                                        try {
                                            Locale.forLanguageTag(lang).getDisplayLanguage(Locale.ENGLISH).ifEmpty { lang }
                                        } catch (_: Exception) { lang }
                                    } else ""
                                    val label = format.label?.ifEmpty { null }
                                        ?: displayLang.ifEmpty { null }
                                        ?: "Track ${tracksList.size + 1}"

                                    tracksList.add(
                                        AudioTrackOption(
                                            groupIndex = gIdx,
                                            trackIndex = tIdx,
                                            mediaTrackGroup = group.mediaTrackGroup,
                                            label = label,
                                            language = displayLang,
                                            isSelected = isSel
                                        )
                                    )
                                }
                            }
                        }
                        availableAudioTracks = tracksList
                    }
                })
            }
    }

    fun performAcceleratedSeek(direction: Int) {
        val now = System.currentTimeMillis()
        if (direction == seekDirection && now - lastSeekTimestamp < 850L) {
            consecutiveSeekSteps++
        } else {
            consecutiveSeekSteps = 1
            seekDirection = direction
        }
        lastSeekTimestamp = now

        // Step-up acceleration: 10s -> 20s -> 30s -> 1m -> 2m
        val stepMs = when {
            consecutiveSeekSteps <= 3 -> 10_000L
            consecutiveSeekSteps <= 6 -> 20_000L
            consecutiveSeekSteps <= 10 -> 30_000L
            consecutiveSeekSteps <= 15 -> 60_000L
            else -> 120_000L
        }

        val stepSec = (stepMs / 1000L).toInt()
        val formatted = if (stepSec >= 60) "${stepSec / 60}m" else "${stepSec}s"
        seekIndicatorText = if (direction > 0) "+$formatted" else "-$formatted"

        val targetPos = if (direction > 0) {
            (exoPlayer.currentPosition + stepMs).coerceAtMost(duration)
        } else {
            (exoPlayer.currentPosition - stepMs).coerceAtLeast(0L)
        }
        exoPlayer.seekTo(targetPos)
        currentPosition = targetPos
        pingControls()
    }

    LaunchedEffect(tmdbId, isMovie, currentSeasonNum, currentEpisodeNum, retryTrigger) {
        isBuffering = true
        playbackErrorMessage = null
        attemptedStreamUrls = emptySet()
        val info = repository.getStreamInfo(tmdbId, isMovie, currentSeasonNum, currentEpisodeNum)
        if (info == null || info.url.isEmpty()) {
            isBuffering = false
            playbackErrorMessage = "Unable to connect to stream server. Please try again."
        } else {
            streamInfo = info
            activeStreamUrl = info.url
            activeReferer = info.referer ?: ""

            if (info.introSegments.isNotEmpty()) {
                introSegments = info.introSegments
            } else if (!isMovie) {
                introSegments = repository.getIntroSegments(tmdbId, currentSeasonNum, currentEpisodeNum, false)
            }
        }
    }

    LaunchedEffect(tmdbId, isMovie) {
        if (!isMovie) {
            val seasons = repository.getTvSeasons(tmdbId)
            availableSeasons = seasons
            if (seasons.isNotEmpty()) {
                selectedSeasonForDrawer = currentSeasonNum
            }
        }
    }

    LaunchedEffect(tmdbId, selectedSeasonForDrawer, isMovie) {
        if (!isMovie) {
            availableEpisodes = repository.getTvEpisodes(tmdbId, selectedSeasonForDrawer)
            val currentEpObj = availableEpisodes.find { it.episodeNumber == currentEpisodeNum }
            if (currentEpObj != null) {
                currentEpisodeTitle = currentEpObj.name
            }
        }
    }

    LaunchedEffect(activeStreamUrl) {
        activeStreamUrl?.let { url ->
            playbackErrorMessage = null
            isBuffering = true
            val resumePosition = exoPlayer.currentPosition
            val okHttpClient = getUnsafeOkHttpClient()
            val okHttpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
                .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
            if (activeReferer.isNotEmpty()) {
                okHttpDataSourceFactory.setDefaultRequestProperties(mapOf("Referer" to activeReferer))
            }

            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(url))
            if (url.endsWith(".ts", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.VIDEO_MP2T)
            } else if (url.contains(".m3u8", ignoreCase = true) || url.contains("/hls", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            } else if (url.contains(".mp4", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MP4)
            }

            val mediaItem = mediaItemBuilder.build()
            val mediaSource = DefaultMediaSourceFactory(okHttpDataSourceFactory).createMediaSource(mediaItem)

            if (resumePosition > 1000L) {
                exoPlayer.setMediaSource(mediaSource, resumePosition)
            } else {
                exoPlayer.setMediaSource(mediaSource)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(selectedQuality) {
        val (maxWidth, maxHeight, maxFps) = when (selectedQuality) {
            "1080p" -> Triple(1920, 1080, 60)
            "720p" -> Triple(1280, 720, 30)
            "480p" -> Triple(854, 480, 30)
            "360p" -> Triple(640, 360, 30)
            else -> Triple(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)
        }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(maxWidth, maxHeight)
            .setMaxVideoFrameRate(maxFps)
            .build()
    }

    LaunchedEffect(selectedSubtitle) {
        if (selectedSubtitle == "Off") {
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        } else {
            val langCode = selectedSubtitle.take(2).lowercase()
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguage(langCode)
                .build()
        }
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(playbackErrorMessage) {
        if (playbackErrorMessage != null) {
            delay(120)
            try { errorButtonFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(lastInteractionTime, isPlaying, isOptionsOpen) {
        if (showControls && isPlaying && !isOptionsOpen) {
            delay(4500)
            showControls = false
        }
    }

    LaunchedEffect(showControls, isOptionsOpen, currentOptionsLevel) {
        if (isOptionsOpen) {
            if (currentOptionsLevel == OptionsMenuLevel.MAIN) {
                delay(120)
                try { drawerInitialFocusRequester.requestFocus() } catch (_: Exception) {}
            }
        } else if (showControls) {
            delay(100)
            try { sliderFocusRequester.requestFocus() } catch (_: Exception) {}
        } else {
            try { rootFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isPlaying, showControls) {
        while (isPlaying || showControls) {
            currentPosition = exoPlayer.currentPosition
            duration = exoPlayer.duration.coerceAtLeast(0L)
            if (tmdbId > 0 && duration > 0 && currentPosition > 3000L) {
                userDataRepo.saveProgress(
                    ContinueWatchingItem(
                        tmdbId = tmdbId,
                        title = title,
                        posterPath = currentPosterPath,
                        backdropPath = currentBackdropPath,
                        isMovie = isMovie,
                        season = currentSeasonNum,
                        episode = currentEpisodeNum,
                        episodeTitle = currentEpisodeTitle,
                        positionMs = currentPosition,
                        durationMs = duration
                    )
                )
            }
            delay(1000)
        }
    }

    val activeIntro = remember(currentPosition, introSegments) {
        introSegments.firstOrNull { seg ->
            currentPosition in seg.startMs until seg.endMs
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (tmdbId > 0 && exoPlayer.duration > 0 && exoPlayer.currentPosition > 3000L) {
                userDataRepo.saveProgress(
                    ContinueWatchingItem(
                        tmdbId = tmdbId,
                        title = title,
                        posterPath = currentPosterPath,
                        backdropPath = currentBackdropPath,
                        isMovie = isMovie,
                        season = currentSeasonNum,
                        episode = currentEpisodeNum,
                        episodeTitle = currentEpisodeTitle,
                        positionMs = exoPlayer.currentPosition,
                        durationMs = exoPlayer.duration
                    )
                )
            }
            exoPlayer.release()
        }
    }

    BackHandler {
        if (isOptionsOpen) {
            if (currentOptionsLevel != OptionsMenuLevel.MAIN) {
                currentOptionsLevel = OptionsMenuLevel.MAIN
            } else {
                isOptionsOpen = false
                pingControls()
            }
        } else {
            onBackPressed()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    lastInteractionTime = System.currentTimeMillis()
                    if (event.key == Key.Back || event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
                        if (isOptionsOpen) {
                            if (currentOptionsLevel != OptionsMenuLevel.MAIN) {
                                currentOptionsLevel = OptionsMenuLevel.MAIN
                            } else {
                                isOptionsOpen = false
                                pingControls()
                            }
                            return@onKeyEvent true
                        } else {
                            exoPlayer.release()
                            onBackPressed()
                            return@onKeyEvent true
                        }
                    }
                    if (!showControls && !isOptionsOpen) {
                        when (event.key) {
                            Key.DirectionLeft -> {
                                performAcceleratedSeek(-1)
                                return@onKeyEvent true
                            }
                            Key.DirectionRight -> {
                                performAcceleratedSeek(1)
                                return@onKeyEvent true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                pingControls()
                                return@onKeyEvent true
                            }
                            else -> {
                                pingControls()
                                return@onKeyEvent true
                            }
                        }
                    }
                }
                false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                val view = LayoutInflater.from(ctx).inflate(R.layout.player_view_layout, null) as PlayerView
                view.apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player != exoPlayer) {
                    view.player = exoPlayer
                }
                view.keepScreenOn = true
            },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = isBuffering || streamInfo == null,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(200)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            NetflixLoadingSpinner(size = 56.dp)
        }

        // Accelerated Seek Indicator (Shows +10s, +20s, +30s, +1m, +2m or rewind)
        AnimatedVisibility(
            visible = seekIndicatorText != null,
            enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(animationSpec = tween(200)),
            modifier = Modifier
                .align(Alignment.Center)
                .zIndex(35f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xDD111111))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (seekDirection > 0) Icons.Default.FastForward else Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = Color(0xFFE50914),
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = seekIndicatorText ?: "",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }



        AnimatedVisibility(
            visible = activeIntro != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 48.dp, bottom = if (showControls) 116.dp else 40.dp)
        ) {
            TvSkipIntroButton(
                onClick = {
                    activeIntro?.let {
                        exoPlayer.seekTo(it.endMs)
                        currentPosition = it.endMs
                        pingControls()
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = showControls || isOptionsOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.88f),
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp, vertical = 32.dp)
                        .align(Alignment.TopCenter)
                        .focusProperties { down = sliderFocusRequester },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentTitle,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isMovie) {
                            Spacer(modifier = Modifier.height(2.dp))
                            val epSub = if (currentEpisodeTitle.isNotEmpty()) {
                                "S$currentSeasonNum: E$currentEpisodeNum \"$currentEpisodeTitle\""
                            } else {
                                "S$currentSeasonNum: E$currentEpisodeNum"
                            }
                            Text(
                                text = epSub,
                                color = Color(0xCCFFFFFF),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        
                            TvBareIconButton(
                                icon = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (isInWatchlist) "In Watchlist" else "Add to Watchlist",
                                size = 26.dp,
                                onClick = {
                                    val item = com.kino.tv.data.MediaItem(
                                        id = tmdbId,
                                        title = title,
                                        overview = currentEpisodeTitle,
                                        posterPath = currentPosterPath,
                                        backdropPath = currentBackdropPath,
                                        isMovie = isMovie
                                    )
                                    userDataRepo.toggleWatchlist(item)
                                    pingControls()
                                },
                                onFocused = { pingControls() }
                            )
                        

                        
                            TvBareIconButton(
                                icon = Icons.Default.Settings,
                                contentDescription = "Settings",
                                size = 28.dp,
                                focusRequester = topBarFocusRequester,
                                onClick = {
                                    isOptionsOpen = !isOptionsOpen
                                    currentOptionsLevel = OptionsMenuLevel.MAIN
                                    pingControls()
                                },
                                onFocused = { pingControls() }
                            )
                        
                    }
                }

                
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 48.dp, vertical = 32.dp)
                            .focusProperties {
                                up = topBarFocusRequester
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvBareIconButton(
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            size = 30.dp,
                            onClick = {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                pingControls()
                            },
                            onFocused = { pingControls() }
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Text(
                            text = formatTime(currentPosition),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        var isSliderFocused by remember { mutableStateOf(false) }
                        val progressRatio = if (duration > 0) (currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(sliderFocusRequester)
                                .onFocusChanged {
                                    isSliderFocused = it.isFocused
                                    if (it.isFocused) pingControls()
                                }
                                .focusable()
                                .focusProperties {
                                    up = topBarFocusRequester
                                }
                                .onKeyEvent { event ->
                                    pingControls()
                                    if (event.type == KeyEventType.KeyDown) {
                                        when (event.key) {
                                            Key.DirectionLeft -> {
                                                performAcceleratedSeek(-1)
                                                return@onKeyEvent true
                                            }
                                            Key.DirectionRight -> {
                                                performAcceleratedSeek(1)
                                                return@onKeyEvent true
                                            }
                                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                                return@onKeyEvent true
                                            }
                                        }
                                    }
                                    false
                                }
                                .padding(vertical = 10.dp)
                                .height(28.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                            ) {
                                val trackHeight = if (isSliderFocused) 6.dp.toPx() else 4.dp.toPx()
                                val thumbRadius = if (isSliderFocused) 9.dp.toPx() else 6.dp.toPx()
                                val yCenter = size.height / 2f

                                val trackStart = thumbRadius
                                val trackEnd = size.width - thumbRadius
                                val trackWidth = (trackEnd - trackStart).coerceAtLeast(0f)
                                val progressX = trackStart + trackWidth * progressRatio

                                // Background track
                                drawLine(
                                    color = Color.White.copy(alpha = 0.3f),
                                    start = Offset(trackStart, yCenter),
                                    end = Offset(trackEnd, yCenter),
                                    strokeWidth = trackHeight,
                                    cap = StrokeCap.Round
                                )

                                // Progress track (Netflix Red)
                                if (progressX > trackStart) {
                                    drawLine(
                                        color = Color(0xFFE50914),
                                        start = Offset(trackStart, yCenter),
                                        end = Offset(progressX, yCenter),
                                        strokeWidth = trackHeight,
                                        cap = StrokeCap.Round
                                    )
                                }

                                // Circular Thumb
                                if (isSliderFocused) {
                                    // Outer soft glow halo
                                    drawCircle(
                                        color = Color(0xFFE50914).copy(alpha = 0.35f),
                                        radius = thumbRadius + 5.dp.toPx(),
                                        center = Offset(progressX, yCenter)
                                    )
                                }

                                // Red circle
                                drawCircle(
                                    color = Color(0xFFE50914),
                                    radius = thumbRadius,
                                    center = Offset(progressX, yCenter)
                                )

                                // Solid white border
                                drawCircle(
                                    color = Color.White,
                                    radius = thumbRadius,
                                    center = Offset(progressX, yCenter),
                                    style = Stroke(width = if (isSliderFocused) 2.5.dp.toPx() else 1.5.dp.toPx())
                                )

                                if (isSliderFocused) {
                                    // Inner white center pip
                                    drawCircle(
                                        color = Color.White,
                                        radius = thumbRadius * 0.4f,
                                        center = Offset(progressX, yCenter)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Text(
                            text = formatTime(duration),
                            color = Color(0xCCFFFFFF),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                

                AnimatedVisibility(
                    visible = isOptionsOpen,
                    enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(420.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xE6080808),
                                        Color(0xF7080808)
                                    )
                                )
                            )
                            .padding(horizontal = 32.dp, vertical = 36.dp)
                            .focusProperties {
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                    ) {
                        when (currentOptionsLevel) {
                            OptionsMenuLevel.MAIN -> {
                                MainOptionsView(
                                    isMovie = isMovie,
                                    activeServer = activeServerName,
                                    currentSeason = currentSeasonNum,
                                    currentEpisode = currentEpisodeNum,
                                    activeAudio = activeAudioLabel,
                                    activeSubtitle = selectedSubtitle,
                                    activeQuality = selectedQuality,
                                    activeSpeed = playbackSpeed,
                                    initialFocusRequester = drawerInitialFocusRequester,
                                    onSelectLevel = { level -> currentOptionsLevel = level }
                                )
                            }
                            OptionsMenuLevel.SERVER -> {
                                SubMenuListView(
                                    title = "Servers",
                                    items = availableServers,
                                    selectedItem = activeServerName,
                                    onSelect = { serverName ->
                                        if (serverName != activeServerName) {
                                            val serverSources = allSources.filter { getServerName(it) == serverName }
                                            val target = serverSources.find { cleanAudioLanguageName(it.name) == activeAudioLabel }
                                                ?: serverSources.firstOrNull()
                                            if (target != null && target.url != activeStreamUrl) {
                                                activeStreamUrl = target.url
                                                activeReferer = target.referer
                                            }
                                        }
                                    },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                            OptionsMenuLevel.SUBTITLES -> {
                                val allSubs = remember(streamInfo) {
                                    val list = mutableListOf("Off")
                                    val sList = streamInfo?.subtitles ?: emptyList()
                                    if (sList.isNotEmpty()) {
                                        list.addAll(sList.map { it.label })
                                    } else {
                                        list.addAll(listOf("English", "English (CC)", "German", "Spanish"))
                                    }
                                    list.distinct()
                                }
                                SubMenuListView(
                                    title = "Subtitles",
                                    items = allSubs,
                                    selectedItem = selectedSubtitle,
                                    onSelect = { selectedSubtitle = it },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                            OptionsMenuLevel.AUDIO -> {
                                val trackNames = unifiedAudioTracks.map { it.displayName }
                                SubMenuListView(
                                    title = "Audio",
                                    items = trackNames,
                                    selectedItem = activeAudioLabel,
                                    onSelect = { selectedName ->
                                        val match = unifiedAudioTracks.find { it.displayName == selectedName }
                                        if (match != null) {
                                            if (match.exoTrackOption != null) {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(
                                                            match.exoTrackOption.mediaTrackGroup,
                                                            match.exoTrackOption.trackIndex
                                                        )
                                                    )
                                                    .build()
                                            } else if (match.externalSource != null) {
                                                if (activeStreamUrl != match.externalSource.url) {
                                                    activeStreamUrl = match.externalSource.url
                                                    activeReferer = match.externalSource.referer
                                                }
                                            }
                                        }
                                    },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                            OptionsMenuLevel.EPISODES -> {
                                EpisodesSubMenuView(
                                    seasons = availableSeasons,
                                    selectedSeason = selectedSeasonForDrawer,
                                    episodes = availableEpisodes,
                                    currentPlayingEpisode = currentEpisodeNum,
                                    onSelectSeason = { selectedSeasonForDrawer = it },
                                    onSelectEpisode = { ep ->
                                        currentSeasonNum = selectedSeasonForDrawer
                                        currentEpisodeNum = ep.episodeNumber
                                        currentEpisodeTitle = ep.name
                                        isOptionsOpen = false
                                        pingControls()
                                    },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                            OptionsMenuLevel.QUALITY -> {
                                val qualities = listOf("Auto", "1080p", "720p", "480p", "360p")
                                SubMenuListView(
                                    title = "Video Quality",
                                    items = qualities,
                                    selectedItem = selectedQuality,
                                    onSelect = { selectedQuality = it },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                            OptionsMenuLevel.SPEED -> {
                                val speedOptions = listOf("0.75x", "1.0x", "1.25x", "1.5x")
                                val currentSpeedStr = "${playbackSpeed}x"
                                SubMenuListView(
                                    title = "Playback Speed",
                                    items = speedOptions,
                                    selectedItem = currentSpeedStr,
                                    onSelect = { spdStr ->
                                        val spd = spdStr.replace("x", "").toFloatOrNull() ?: 1.0f
                                        playbackSpeed = spd
                                    },
                                    onBack = { currentOptionsLevel = OptionsMenuLevel.MAIN }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvBareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .focusable()
            .scale(if (isFocused) 1.15f else 1.0f)
            .size(42.dp)
            .clip(CircleShape)
            .background(if (isFocused) Color.White else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) Color.Black else Color.White,
            modifier = Modifier.size(size)
        )
    }
}

data class OptionEntry(
    val title: String,
    val subtitle: String?,
    val level: OptionsMenuLevel
)

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun MainOptionsView(
    isMovie: Boolean,
    activeServer: String,
    currentSeason: Int,
    currentEpisode: Int,
    activeAudio: String,
    activeSubtitle: String,
    activeQuality: String,
    activeSpeed: Float,
    initialFocusRequester: FocusRequester,
    onSelectLevel: (OptionsMenuLevel) -> Unit
) {
    val entries = remember(isMovie, activeServer, currentSeason, currentEpisode, activeAudio, activeSubtitle, activeQuality, activeSpeed) {
        buildList {
            add(OptionEntry("Server", activeServer, OptionsMenuLevel.SERVER))
            add(OptionEntry("Audio", activeAudio, OptionsMenuLevel.AUDIO))
            add(OptionEntry("Subtitles", activeSubtitle, OptionsMenuLevel.SUBTITLES))
            if (!isMovie) {
                add(OptionEntry("Episodes", "Season $currentSeason: Episode $currentEpisode", OptionsMenuLevel.EPISODES))
            }
            add(OptionEntry("Video Quality", activeQuality, OptionsMenuLevel.QUALITY))
            add(OptionEntry("Playback Speed", "${activeSpeed}x", OptionsMenuLevel.SPEED))
        }
    }

    val focusRequesters = remember(entries.size) { List(entries.size) { FocusRequester() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(entries) { index, entry ->
                val fr = if (index == 0) initialFocusRequester else focusRequesters[index]
                val prevFR = if (index == 0) focusRequesters.last() else if (index == 1) initialFocusRequester else focusRequesters[index - 1]
                val nextFR = if (index == entries.lastIndex) initialFocusRequester else focusRequesters[index + 1]

                NetflixOptionItem(
                    title = entry.title,
                    subtitle = entry.subtitle,
                    isSelected = false,
                    onClick = { onSelectLevel(entry.level) },
                    modifier = Modifier
                        .focusRequester(fr)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                            up = prevFR
                            down = nextFR
                        }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                if (event.key == Key.DirectionDown && index == entries.lastIndex) {
                                    try { initialFocusRequester.requestFocus() } catch (_: Exception) {}
                                    return@onKeyEvent true
                                }
                                if (event.key == Key.DirectionUp && index == 0) {
                                    try { focusRequesters.last().requestFocus() } catch (_: Exception) {}
                                    return@onKeyEvent true
                                }
                            }
                            false
                        }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SubMenuListView(
    title: String,
    items: List<String>,
    selectedItem: String,
    onSelect: (String) -> Unit,
    onBack: () -> Unit
) {
    val selectedIndex = remember(items, selectedItem) {
        val idx = items.indexOfFirst {
            it.equals(selectedItem, ignoreCase = true) ||
            selectedItem.startsWith(it, ignoreCase = true) ||
            it.startsWith(selectedItem, ignoreCase = true)
        }
        if (idx >= 0) idx else 0
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val itemFocusRequesters = remember(items.size) { List(items.size) { FocusRequester() } }

    LaunchedEffect(items, selectedIndex) {
        if (items.isNotEmpty() && selectedIndex in items.indices) {
            listState.scrollToItem((selectedIndex - 1).coerceAtLeast(0))
            for (d in listOf(50L, 120L, 250L)) {
                delay(d)
                try {
                    itemFocusRequesters[selectedIndex].requestFocus()
                    break
                } catch (_: Exception) {}
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                },
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(items) { idx, itemText ->
                val isSelected = (idx == selectedIndex)
                val fr = itemFocusRequesters[idx]
                val isFirst = (idx == 0)
                val isLast = (idx == items.lastIndex)

                NetflixOptionItem(
                    title = itemText,
                    isSelected = isSelected,
                    showSelectionSpace = true,
                    onClick = { onSelect(itemText) },
                    modifier = Modifier
                        .focusRequester(fr)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                if (event.key == Key.DirectionDown && isLast) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
                                        delay(60)
                                        try { itemFocusRequesters[0].requestFocus() } catch (_: Exception) {}
                                    }
                                    return@onKeyEvent true
                                }
                                if (event.key == Key.DirectionUp && isFirst) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(items.lastIndex)
                                        delay(60)
                                        try { itemFocusRequesters[items.lastIndex].requestFocus() } catch (_: Exception) {}
                                    }
                                    return@onKeyEvent true
                                }
                            }
                            false
                        }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun NetflixOptionItem(
    title: String,
    subtitle: String? = null,
    isSelected: Boolean,
    showSelectionSpace: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .padding(vertical = 2.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .scale(if (isFocused) 1.02f else 1.0f)
            .background(
                color = if (isFocused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSelectionSpace) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = if (isFocused) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = if (isFocused) Color.Black else Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isFocused) Color.Black else if (isSelected) Color.White else Color(0xDDFFFFFF),
                    fontSize = 17.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Normal
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = if (isFocused) Color(0xFF444444) else Color(0x88FFFFFF),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun EpisodesSubMenuView(
    seasons: List<TvSeason>,
    selectedSeason: Int,
    episodes: List<TvEpisode>,
    currentPlayingEpisode: Int,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (TvEpisode) -> Unit,
    onBack: () -> Unit
) {
    var isSelectingSeason by remember { mutableStateOf(false) }

    val currentSeasonObj = remember(seasons, selectedSeason) {
        seasons.find { it.seasonNumber == selectedSeason }
    }
    val seasonDisplayName = currentSeasonObj?.name ?: "Season $selectedSeason"

    val currentEpIndex = remember(episodes, selectedSeason, currentPlayingEpisode) {
        val idx = episodes.indexOfFirst { it.seasonNumber == selectedSeason && it.episodeNumber == currentPlayingEpisode }
        if (idx >= 0) idx else 0
    }

    val seasonListState = rememberLazyListState()
    val episodeListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val seasonHeaderFocusRequester = remember { FocusRequester() }
    val seasonFocusRequesters = remember(seasons.size) { List(seasons.size) { FocusRequester() } }
    val epFocusRequesters = remember(episodes.size) { List(episodes.size) { FocusRequester() } }

    // When in episode list mode, auto-scroll and focus current playing episode
    LaunchedEffect(isSelectingSeason, episodes.size, currentEpIndex) {
        if (!isSelectingSeason && episodes.isNotEmpty() && currentEpIndex in episodes.indices) {
            episodeListState.scrollToItem((currentEpIndex - 1).coerceAtLeast(0))
            delay(100)
            try {
                epFocusRequesters[currentEpIndex].requestFocus()
            } catch (_: Exception) {}
        } else if (isSelectingSeason && seasons.isNotEmpty()) {
            val sIdx = seasons.indexOfFirst { it.seasonNumber == selectedSeason }.coerceAtLeast(0)
            seasonListState.scrollToItem((sIdx - 1).coerceAtLeast(0))
            delay(100)
            try {
                seasonFocusRequesters[sIdx].requestFocus()
            } catch (_: Exception) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isSelectingSeason) "Select Season" else "Episodes",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        var isSeasonHeaderFocused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(seasonHeaderFocusRequester)
                .focusProperties {
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                }
                .onFocusChanged { isSeasonHeaderFocused = it.isFocused }
                .focusable()
                .scale(if (isSeasonHeaderFocused) 1.02f else 1.0f)
                .background(
                    color = if (isSeasonHeaderFocused) Color.White else Color(0x22FFFFFF),
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable { isSelectingSeason = !isSelectingSeason }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = seasonDisplayName,
                    color = if (isSeasonHeaderFocused) Color.Black else Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (isSelectingSeason) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle Season List",
                    tint = if (isSeasonHeaderFocused) Color.Black else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isSelectingSeason) {
            LazyColumn(
                state = seasonListState,
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(seasons) { sIdx, s ->
                    val isCurrent = (s.seasonNumber == selectedSeason)
                    val sFR = seasonFocusRequesters[sIdx]
                    val isFirst = (sIdx == 0)
                    val isLast = (sIdx == seasons.lastIndex)

                    NetflixOptionItem(
                        title = s.name,
                        subtitle = "${s.episodeCount} Episodes",
                        isSelected = isCurrent,
                        showSelectionSpace = true,
                        onClick = {
                            onSelectSeason(s.seasonNumber)
                            isSelectingSeason = false
                        },
                        modifier = Modifier
                            .focusRequester(sFR)
                            .focusProperties {
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .onKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown) {
                                    if (event.key == Key.DirectionDown && isLast) {
                                        coroutineScope.launch {
                                            seasonListState.animateScrollToItem(0)
                                            delay(60)
                                            try { seasonFocusRequesters[0].requestFocus() } catch (_: Exception) {}
                                        }
                                        return@onKeyEvent true
                                    }
                                    if (event.key == Key.DirectionUp && isFirst) {
                                        try { seasonHeaderFocusRequester.requestFocus() } catch (_: Exception) {}
                                        return@onKeyEvent true
                                    }
                                }
                                false
                            }
                    )
                }
            }
        } else {
            if (episodes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading episodes...",
                        color = Color.LightGray,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    state = episodeListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(episodes) { index, ep ->
                        val isCurrentPlaying = (ep.seasonNumber == selectedSeason && ep.episodeNumber == currentPlayingEpisode)
                        var isFocused by remember { mutableStateOf(false) }
                        val epFR = epFocusRequesters[index]
                        val isFirst = (index == 0)
                        val isLast = (index == episodes.lastIndex)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(epFR)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                }
                                .onFocusChanged { isFocused = it.isFocused }
                                .focusable()
                                .scale(if (isFocused) 1.02f else 1.0f)
                                .background(
                                    color = when {
                                        isFocused -> Color.White
                                        isCurrentPlaying -> Color.White.copy(alpha = 0.22f)
                                        else -> Color(0x1AFFFFFF)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .border(
                                    width = if (isFocused) 2.dp else if (isCurrentPlaying) 1.dp else 0.dp,
                                    color = if (isFocused) Color.White else if (isCurrentPlaying) Color.White.copy(0.6f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectEpisode(ep) }
                                .onKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown) {
                                        if (event.key == Key.DirectionDown && isLast) {
                                            coroutineScope.launch {
                                                episodeListState.animateScrollToItem(0)
                                                delay(60)
                                                try { epFocusRequesters[0].requestFocus() } catch (_: Exception) {}
                                            }
                                            return@onKeyEvent true
                                        }
                                        if (event.key == Key.DirectionUp && isFirst) {
                                            try { seasonHeaderFocusRequester.requestFocus() } catch (_: Exception) {}
                                            return@onKeyEvent true
                                        }
                                    }
                                    false
                                }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ep.fullStillUrl != null) {
                                    AsyncImage(
                                        model = ep.fullStillUrl,
                                        contentDescription = ep.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 85.dp, height = 50.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 45.dp)
                                            .background(Color(0x33FFFFFF), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "E${ep.episodeNumber}",
                                            color = if (isFocused) Color.Black else Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ep.episodeNumber}. ${ep.name}",
                                        color = if (isFocused) Color.Black else Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ep.overview.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = ep.overview,
                                            color = if (isFocused) Color(0xFF333333) else Color.LightGray,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isCurrentPlaying) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Now Playing",
                                        tint = if (isFocused) Color.Black else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSkipIntroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .scale(if (isFocused) 1.12f else 1.0f)
            .background(
                color = if (isFocused) Color.White else Color(0xCC1A1A1A),
                shape = RoundedCornerShape(24.dp)
            )
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) Color.White else Color(0x88FFFFFF),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = "Skip Intro",
                tint = if (isFocused) Color.Black else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Skip Intro",
                color = if (isFocused) Color.Black else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NetflixLoadingSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    color: Color = Color(0xFFE50914)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "NetflixSpinner")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SpinnerAngle"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .rotate(angle)
        ) {
            val strokeWidth = 4.dp.toPx()
            val radius = (size.toPx() - strokeWidth) / 2f

            drawCircle(
                color = Color.White.copy(alpha = 0.2f),
                radius = radius,
                style = Stroke(width = strokeWidth)
            )

            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms < 0) return "00:00"
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) - TimeUnit.HOURS.toMinutes(hours)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(ms))
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}



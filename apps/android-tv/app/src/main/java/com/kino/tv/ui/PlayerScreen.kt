@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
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
import com.kino.tv.data.ContinueWatchingItem
import com.kino.tv.data.IntroSegment
import com.kino.tv.data.LiveChannel
import com.kino.tv.data.LiveTvRepository
import com.kino.tv.data.StreamInfo
import com.kino.tv.data.StreamSource
import com.kino.tv.data.TmdbRepository
import com.kino.tv.data.TvEpisode
import com.kino.tv.data.TvSeason
import com.kino.tv.data.UserDataRepository
import com.kino.tv.util.getUnsafeOkHttpClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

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

@Composable
fun PlayerScreen(
    tmdbId: Long = 0L,
    isMovie: Boolean = true,
    title: String,
    streamUrl: String? = null,
    referer: String? = null,
    isLive: Boolean = false,
    season: Int = 1,
    episode: Int = 1,
    posterPath: String? = null,
    backdropPath: String? = null,
    liveChannels: List<LiveChannel> = emptyList(),
    currentChannelIndex: Int = 0,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val userDataRepo = remember { UserDataRepository.getInstance(context) }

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

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var playbackErrorMessage by remember { mutableStateOf<String?>(null) }
    var attemptedStreamUrls by remember { mutableStateOf(setOf<String>()) }

    var activeChannelIndex by remember(currentChannelIndex) { mutableIntStateOf(currentChannelIndex) }
    var channelList by remember(liveChannels) { mutableStateOf(liveChannels) }
    var currentTitle by remember(title) { mutableStateOf(title) }

    val rootFocusRequester = remember { FocusRequester() }

    fun pingControls() {
        showControls = true
        lastInteractionTime = System.currentTimeMillis()
    }

    val exoPlayer = remember {
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 30_000, 1_500, 3_000)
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
                    val errorToastMessage = "Playback Error: ${error.errorCodeName} (${error.errorCode})"
                    isBuffering = false
                    playbackErrorMessage = errorToastMessage
                }
            })
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(tmdbId, isMovie, currentSeasonNum, currentEpisodeNum) {
        if (streamUrl != null) {
            isBuffering = true
            playbackErrorMessage = null
            activeStreamUrl = streamUrl
            activeReferer = referer ?: ""
            return@LaunchedEffect
        }
        isBuffering = true
        playbackErrorMessage = null
        val info = repository.getStreamInfo(tmdbId, isMovie, currentSeasonNum, currentEpisodeNum)
        if (info == null || info.url.isEmpty()) {
            isBuffering = false
            playbackErrorMessage = "Unable to connect to stream server."
        } else {
            streamInfo = info
            activeStreamUrl = info.url
            activeReferer = info.referer ?: ""
        }
    }

    LaunchedEffect(activeStreamUrl) {
        activeStreamUrl?.let { url ->
            playbackErrorMessage = null
            isBuffering = true
            val okHttpClient = getUnsafeOkHttpClient()
            val okHttpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)

            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(url))
            if (url.endsWith(".ts", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.VIDEO_MP2T)
            } else if (url.contains(".m3u8", ignoreCase = true) || isLive) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            } else if (url.contains(".mp4", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MP4)
            }

            val mediaItem = mediaItemBuilder.build()
            val mediaSource = DefaultMediaSourceFactory(okHttpDataSourceFactory).createMediaSource(mediaItem)
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            currentPosition = exoPlayer.currentPosition
            duration = exoPlayer.duration.coerceAtLeast(0L)
            if (!isLive && tmdbId > 0 && duration > 0 && currentPosition > 3000L) {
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
                        durationMs = duration,
                        year = ""
                    )
                )
            }
            delay(1000)
        }
    }

    BackHandler {
        onBackPressed()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    pingControls()
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            true
                        }
                        Key.DirectionLeft -> {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10000L).coerceAtLeast(0L))
                            true
                        }
                        Key.DirectionRight -> {
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10000L).coerceAtMost(duration))
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusRequester(rootFocusRequester)
            .focusable()
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Loading Stream...",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showControls) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.8f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.9f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onBackPressed() }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = currentTitle,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp)
                        .align(Alignment.BottomCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }
                    )
                }
            }
        }
    }
}

package com.kino.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.kino.tv.data.LiveChannel
import com.kino.tv.data.MediaItem
import com.kino.tv.ui.IntroAnimation
import com.kino.tv.ui.MediaDetailScreen
import com.kino.tv.ui.PlayerScreen
import com.kino.tv.ui.TvHomeScreen
import com.kino.tv.ui.theme.DamnCoolTheme
import com.kino.tv.util.Tls12SocketFactory
import com.kino.tv.util.getUnsafeOkHttpClient

data class PlaybackItem(
    val title: String,
    val tmdbId: Long = 0L,
    val isMovie: Boolean = true,
    val streamUrl: String? = null,
    val referer: String? = null,
    val isLive: Boolean = false,
    val season: Int = 1,
    val episode: Int = 1,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val liveChannels: List<LiveChannel> = emptyList(),
    val currentChannelIndex: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Tls12SocketFactory.enableTls12()

        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient(getUnsafeOkHttpClient())
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
            .build()
        Coil.setImageLoader(imageLoader)

        setContent {
            var selectedMediaForDetails by remember { mutableStateOf<MediaItem?>(null) }
            var activePlayback by remember { mutableStateOf<PlaybackItem?>(null) }
            var activeNavTab by rememberSaveable { mutableStateOf("Home") }
            var showIntro by rememberSaveable { mutableStateOf(true) }
            val isOverlayActive = (activePlayback != null || selectedMediaForDetails != null)

            DamnCoolTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1013))
                ) {
                    TvHomeScreen(
                        initialTab = activeNavTab,
                        onTabChange = { activeNavTab = it },
                        isScreenActive = !isOverlayActive && !showIntro,
                        isIntroVisible = showIntro,
                        onMediaClick = { mediaItem ->
                            selectedMediaForDetails = mediaItem
                        }
                    )

                    if (selectedMediaForDetails != null) {
                        MediaDetailScreen(
                            mediaItem = selectedMediaForDetails!!,
                            onPlay = { season, episode ->
                                activePlayback = PlaybackItem(
                                    title = selectedMediaForDetails!!.title,
                                    tmdbId = selectedMediaForDetails!!.id,
                                    isMovie = selectedMediaForDetails!!.isMovie,
                                    season = season,
                                    episode = episode,
                                    posterPath = selectedMediaForDetails!!.posterPath,
                                    backdropPath = selectedMediaForDetails!!.backdropPath
                                )
                            },
                            onBack = {
                                selectedMediaForDetails = null
                            },
                            onMediaClick = { newItem ->
                                selectedMediaForDetails = newItem
                            }
                        )
                    }

                    if (activePlayback != null) {
                        PlayerScreen(
                            tmdbId = activePlayback!!.tmdbId,
                            isMovie = activePlayback!!.isMovie,
                            title = activePlayback!!.title,
                            streamUrl = activePlayback!!.streamUrl,
                            referer = activePlayback!!.referer,
                            isLive = activePlayback!!.isLive,
                            season = activePlayback!!.season,
                            episode = activePlayback!!.episode,
                            posterPath = activePlayback!!.posterPath,
                            backdropPath = activePlayback!!.backdropPath,
                            liveChannels = activePlayback!!.liveChannels,
                            currentChannelIndex = activePlayback!!.currentChannelIndex,
                            onBackPressed = {
                                activePlayback = null
                            }
                        )
                    }

                    if (showIntro) {
                        IntroAnimation(
                            onComplete = { showIntro = false }
                        )
                    }
                }
            }
        }
    }
}

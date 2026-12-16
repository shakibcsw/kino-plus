@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository
import com.kino.tv.data.TvEpisode
import com.kino.tv.data.TvSeason
import com.kino.tv.data.UserDataRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MediaDetailScreen(
    mediaItem: MediaItem,
    onPlay: (season: Int, episode: Int) -> Unit,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val userDataRepo = remember { UserDataRepository.getInstance(context) }

    val playButtonFocusRequester = remember { FocusRequester() }
    val watchlistButtonFocusRequester = remember { FocusRequester() }
    val firstSeasonFocusRequester = remember { FocusRequester() }
    val firstEpisodeFocusRequester = remember { FocusRequester() }
    val moreLikeThisFocusRequester = remember { FocusRequester() }
    val studioFocusRequester = remember { FocusRequester() }

    val detailListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var recommendations by remember(mediaItem.id) { mutableStateOf<List<MediaItem>>(emptyList()) }
    var studioWorks by remember(mediaItem.id) { mutableStateOf<List<MediaItem>>(emptyList()) }
    var studioName by remember(mediaItem.id) { mutableStateOf("") }
    var seasons by remember(mediaItem.id) { mutableStateOf<List<TvSeason>>(emptyList()) }
    var selectedSeasonNum by remember(mediaItem.id) { mutableIntStateOf(1) }
    var episodes by remember(mediaItem.id) { mutableStateOf<List<TvEpisode>>(emptyList()) }
    var isEpisodesLoading by remember(mediaItem.id) { mutableStateOf(!mediaItem.isMovie) }
    var currentItem by remember(mediaItem.id) { mutableStateOf(mediaItem) }

    val hasMultipleSeasons = !mediaItem.isMovie && seasons.size > 1
    val showEpisodesSection = !mediaItem.isMovie && (episodes.isNotEmpty() || isEpisodesLoading)
    val hasEpisodes = !mediaItem.isMovie && episodes.isNotEmpty()
    val hasRecommendations = recommendations.isNotEmpty()
    val hasStudioWorks = studioWorks.isNotEmpty()

    val seasonsRowIndex = if (hasMultipleSeasons) 1 else -1
    val episodesRowIndex = when {
        hasMultipleSeasons && showEpisodesSection -> 2
        !hasMultipleSeasons && showEpisodesSection -> 1
        else -> -1
    }
    val moreLikeThisRowIndex = 1 +
        (if (hasMultipleSeasons) 1 else 0) +
        (if (showEpisodesSection) 1 else 0)
    val studioRowIndex = moreLikeThisRowIndex + (if (hasRecommendations) 1 else 0)

    fun scrollToCenter(rowIndex: Int) {
        coroutineScope.launch {
            if (rowIndex == 0) {
                detailListState.animateScrollToItem(0, 0)
            } else {
                delay(40)
                val layoutInfo = detailListState.layoutInfo
                val viewportHeight = layoutInfo.viewportSize.height
                val rowItem = layoutInfo.visibleItemsInfo.find { it.index == rowIndex }
                if (rowItem != null) {
                    val currentOffset = rowItem.offset
                    val itemHeight = rowItem.size
                    val desiredTop = ((viewportHeight - itemHeight) / 2).coerceAtLeast(60)
                    val delta = currentOffset - desiredTop
                    if (Math.abs(delta) > 10) {
                        detailListState.animateScrollBy(delta.toFloat())
                    }
                } else {
                    detailListState.animateScrollToItem(rowIndex, 0)
                }
            }
        }
    }

    val continueItem = remember(mediaItem.id, userDataRepo.continueWatching.value) {
        userDataRepo.continueWatching.value.find { it.tmdbId == mediaItem.id }
    }
    val isInWatchlist = remember(mediaItem.id, userDataRepo.watchlist.value) {
        userDataRepo.isInWatchlist(mediaItem.id)
    }

    LaunchedEffect(mediaItem.id, mediaItem.isMovie) {
        detailListState.scrollToItem(0, 0)
        delay(120)
        try {
            playButtonFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    LaunchedEffect(mediaItem.id, mediaItem.isMovie) {
        try {
            val fullDetails = repository.getFullMediaDetails(mediaItem.id, mediaItem.isMovie)
            if (fullDetails != null) {
                val details = fullDetails.mediaItem
                currentItem = currentItem.copy(
                    title = if (currentItem.title.isBlank()) details.title else currentItem.title,
                    posterPath = currentItem.posterPath?.takeIf { it.isNotBlank() } ?: details.posterPath,
                    backdropPath = currentItem.backdropPath?.takeIf { it.isNotBlank() } ?: details.backdropPath,
                    logoPath = currentItem.logoPath?.takeIf { it.isNotBlank() } ?: details.logoPath,
                    overview = if (currentItem.overview.isBlank() || currentItem.overview == "Continue Watching" || currentItem.overview == "No description available.") details.overview else currentItem.overview,
                    year = if (currentItem.year.isBlank()) details.year else currentItem.year,
                    rating = if (details.rating.isNotBlank()) details.rating else currentItem.rating,
                    genres = if (details.genres.isNotEmpty()) details.genres else currentItem.genres,
                    durationOrSeasons = if (details.durationOrSeasons.isNotBlank()) details.durationOrSeasons else currentItem.durationOrSeasons
                )
                userDataRepo.updateContinueWatchingItemMedia(
                    tmdbId = mediaItem.id,
                    posterPath = details.posterPath,
                    backdropPath = details.backdropPath,
                    title = if (mediaItem.title.isBlank()) details.title else null,
                    year = details.year,
                    overview = details.overview
                )
                recommendations = fullDetails.recommendations.ifEmpty { repository.getTrendingMovies() }
                studioWorks = fullDetails.studioWorks
                studioName = fullDetails.studioName
                if (!mediaItem.isMovie) {
                    val sList = fullDetails.seasons.ifEmpty { repository.getTvSeasons(mediaItem.id) }
                    seasons = sList
                    if (sList.isNotEmpty()) {
                        val defaultSeason = continueItem?.season ?: sList.first().seasonNumber
                        selectedSeasonNum = defaultSeason
                    }
                }
            } else {
                recommendations = repository.getTrendingMovies()
                if (!mediaItem.isMovie) {
                    val sList = repository.getTvSeasons(mediaItem.id)
                    seasons = sList
                    if (sList.isNotEmpty()) {
                        selectedSeasonNum = continueItem?.season ?: sList.first().seasonNumber
                    }
                }
            }
        } catch (_: Exception) {}
    }

    LaunchedEffect(mediaItem.id, selectedSeasonNum, mediaItem.isMovie) {
        if (!mediaItem.isMovie) {
            isEpisodesLoading = true
            try {
                episodes = repository.getTvEpisodes(mediaItem.id, selectedSeasonNum)
            } catch (_: Exception) {
                episodes = emptyList()
            } finally {
                isEpisodesLoading = false
            }
        }
    }

    BackHandler {
        onBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
    ) {
        val bgUrl = currentItem.fullBackdropUrl ?: currentItem.fullPosterUrl
        if (bgUrl != null) {
            AsyncImage(
                model = bgUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xCC0A0A0A),
                            Color(0xFF0A0A0A),
                            Color(0xFF0A0A0A)
                        ),
                        startY = 0f,
                        endY = 1200f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF00A0A0A),
                            Color(0xB00A0A0A),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = 1400f
                    )
                )
        )

        LazyColumn(
            state = detailListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 36.dp, bottom = 320.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp)
                        .padding(top = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                        Text(
                            text = currentItem.title,
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 40.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentItem.year.isNotEmpty()) {
                                Text(
                                    text = currentItem.year,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(text = "•", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                            }

                            Box(
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = currentItem.rating.ifEmpty { "PG-13" },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(text = "•", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)

                            Text(
                                text = if (currentItem.isMovie) currentItem.durationOrSeasons.ifEmpty { "2h" } else "${seasons.size.coerceAtLeast(1)} Seasons",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (currentItem.genres.isNotEmpty()) {
                                Text(text = "•", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                                Text(
                                    text = currentItem.genreText,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = currentItem.overview.ifEmpty { "No overview available." },
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        var isPlayFocused by remember { mutableStateOf(false) }
                        val playBg by animateColorAsState(
                            targetValue = if (isPlayFocused) Color.White else Color(0x33FFFFFF),
                            label = "PlayBg"
                        )
                        val playFg by animateColorAsState(
                            targetValue = if (isPlayFocused) Color.Black else Color.White,
                            label = "PlayFg"
                        )

                        val isCurrentReleased = currentItem.isReleased()
                        val playLabel = when {
                            !isCurrentReleased -> "Not Released Yet"
                            continueItem != null && continueItem.progressPercent > 0 ->
                                if (mediaItem.isMovie) "Resume (${continueItem.progressPercent}%)" else "Resume S${continueItem.season}:E${continueItem.episode}"
                            else -> "Watch Now"
                        }

                        Box(
                            modifier = Modifier
                                .focusRequester(playButtonFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    right = watchlistButtonFocusRequester
                                    down = when {
                                        hasMultipleSeasons -> firstSeasonFocusRequester
                                        hasEpisodes -> firstEpisodeFocusRequester
                                        hasRecommendations -> moreLikeThisFocusRequester
                                        hasStudioWorks -> studioFocusRequester
                                        else -> FocusRequester.Cancel
                                    }
                                }
                                .onFocusChanged { state ->
                                    isPlayFocused = state.isFocused
                                    if (state.isFocused) {
                                        scrollToCenter(0)
                                    }
                                }
                                .focusable()
                                .scale(if (isPlayFocused) 1.08f else 1.0f)
                                .background(playBg, RoundedCornerShape(24.dp))
                                .border(
                                    width = if (isPlayFocused) 2.dp else 1.dp,
                                    color = if (isPlayFocused) Color.White else Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .clickable {
                                    if (isCurrentReleased) {
                                        val s = continueItem?.season ?: 1
                                        val e = continueItem?.episode ?: 1
                                        onPlay(s, e)
                                    }
                                }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCurrentReleased) Icons.Default.PlayArrow else Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = playFg,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = playLabel,
                                    color = playFg,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        var isWatchlistFocused by remember { mutableStateOf(false) }
                        val wlBg by animateColorAsState(
                            targetValue = if (isWatchlistFocused) Color.White else Color(0x33FFFFFF),
                            label = "WlBg"
                        )
                        val wlFg by animateColorAsState(
                            targetValue = if (isWatchlistFocused) Color.Black else Color.White,
                            label = "WlFg"
                        )

                        Box(
                            modifier = Modifier
                                .focusRequester(watchlistButtonFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    left = playButtonFocusRequester
                                    down = when {
                                        hasMultipleSeasons -> firstSeasonFocusRequester
                                        hasEpisodes -> firstEpisodeFocusRequester
                                        hasRecommendations -> moreLikeThisFocusRequester
                                        hasStudioWorks -> studioFocusRequester
                                        else -> FocusRequester.Cancel
                                    }
                                }
                                .onFocusChanged { state ->
                                    isWatchlistFocused = state.isFocused
                                    if (state.isFocused) {
                                        scrollToCenter(0)
                                    }
                                }
                                .focusable()
                                .scale(if (isWatchlistFocused) 1.12f else 1.0f)
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(wlBg)
                                .border(
                                    width = if (isWatchlistFocused) 2.dp else 1.dp,
                                    color = if (isWatchlistFocused) Color.White else Color(0x33FFFFFF),
                                    shape = CircleShape
                                )
                                .clickable {
                                    userDataRepo.toggleWatchlist(mediaItem)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (isInWatchlist) "In Watchlist" else "Add to Watchlist",
                                tint = wlFg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))
            }

            if (!mediaItem.isMovie) {
                if (seasons.size > 1) {
                    item {
                        Text(
                            text = "Seasons",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 48.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(seasons) { sIndex, s ->
                                val isSelected = (s.seasonNumber == selectedSeasonNum)
                                var isFocused by remember { mutableStateOf(false) }

                                Box(
                                    modifier = Modifier
                                        .then(if (sIndex == 0) Modifier.focusRequester(firstSeasonFocusRequester) else Modifier)
                                        .focusProperties {
                                            up = playButtonFocusRequester
                                            down = when {
                                                hasEpisodes -> firstEpisodeFocusRequester
                                                hasRecommendations -> moreLikeThisFocusRequester
                                                hasStudioWorks -> studioFocusRequester
                                                else -> FocusRequester.Cancel
                                            }
                                        }
                                        .onFocusChanged { state ->
                                            isFocused = state.isFocused
                                            if (state.isFocused) {
                                                scrollToCenter(seasonsRowIndex)
                                            }
                                        }
                                        .focusable()
                                        .scale(if (isFocused) 1.06f else 1.0f)
                                        .background(
                                            color = when {
                                                isFocused -> Color.White
                                                isSelected -> Color.White.copy(alpha = 0.3f)
                                                else -> Color(0x22FFFFFF)
                                            },
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .border(
                                            width = if (isFocused) 2.dp else if (isSelected) 1.dp else 0.dp,
                                            color = if (isFocused) Color.White else if (isSelected) Color.White.copy(0.5f) else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { selectedSeasonNum = s.seasonNumber }
                                        .padding(horizontal = 18.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = s.name,
                                        color = if (isFocused) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (showEpisodesSection) {
                    item {
                        Text(
                            text = if (hasMultipleSeasons) "Season $selectedSeasonNum Episodes" else "Episodes",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (isEpisodesLoading && episodes.isEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 48.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                userScrollEnabled = false
                            ) {
                                items(4) {
                                    Column(modifier = Modifier.width(268.dp)) {
                                        SkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        SkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth(0.7f)
                                                .height(15.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        SkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth(0.95f)
                                                .height(12.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            val isCurrentReleased = currentItem.isReleased()
                            var selectedEpisodeIndex by remember(mediaItem.id, selectedSeasonNum, episodes.firstOrNull()?.episodeNumber) {
                                val resumeIdx = if (continueItem?.season == selectedSeasonNum) {
                                    episodes.indexOfFirst { it.episodeNumber == continueItem.episode }.coerceAtLeast(0)
                                } else 0
                                mutableIntStateOf(resumeIdx)
                            }
                            var isEpNavigatingForward by remember { mutableStateOf(true) }
                            val currentEp = episodes.getOrElse(selectedEpisodeIndex) { episodes.first() }
                            val upcomingEpisodes = remember(episodes, selectedEpisodeIndex) {
                                if (selectedEpisodeIndex + 1 < episodes.size) {
                                    episodes.subList(selectedEpisodeIndex + 1, episodes.size)
                                } else {
                                    emptyList()
                                }
                            }
                            val upcomingEpRowState = rememberLazyListState()

                            LaunchedEffect(selectedEpisodeIndex) {
                                upcomingEpRowState.scrollToItem(0, 0)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 48.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                var isSpotlightEpFocused by remember { mutableStateOf(false) }
                                val isPlayingCurrent = (continueItem?.season == selectedSeasonNum && continueItem.episode == currentEp.episodeNumber)

                                Column(
                                    modifier = Modifier
                                        .width(320.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .focusRequester(firstEpisodeFocusRequester)
                                            .focusProperties {
                                                up = FocusRequester.Cancel
                                                down = FocusRequester.Cancel
                                            }
                                            .onFocusChanged { state ->
                                                isSpotlightEpFocused = state.isFocused
                                                if (state.isFocused) {
                                                    scrollToCenter(episodesRowIndex)
                                                }
                                            }
                                            .onKeyEvent { event ->
                                                if (event.type == KeyEventType.KeyDown) {
                                                    when (event.key) {
                                                        Key.DirectionRight -> {
                                                            if (selectedEpisodeIndex < episodes.size - 1) {
                                                                isEpNavigatingForward = true
                                                                selectedEpisodeIndex++
                                                            }
                                                            true
                                                        }
                                                        Key.DirectionLeft -> {
                                                            if (selectedEpisodeIndex > 0) {
                                                                isEpNavigatingForward = false
                                                                selectedEpisodeIndex--
                                                            }
                                                            true
                                                        }
                                                        Key.DirectionUp -> {
                                                            coroutineScope.launch {
                                                                if (hasMultipleSeasons) {
                                                                    scrollToCenter(seasonsRowIndex)
                                                                    try { firstSeasonFocusRequester.requestFocus() } catch (_: Exception) {}
                                                                } else {
                                                                    scrollToCenter(0)
                                                                    try { playButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                                                                }
                                                            }
                                                            true
                                                        }
                                                        Key.DirectionDown -> {
                                                            coroutineScope.launch {
                                                                when {
                                                                    hasRecommendations -> {
                                                                        scrollToCenter(moreLikeThisRowIndex)
                                                                        try { moreLikeThisFocusRequester.requestFocus() } catch (_: Exception) {}
                                                                    }
                                                                    hasStudioWorks -> {
                                                                        scrollToCenter(studioRowIndex)
                                                                        try { studioFocusRequester.requestFocus() } catch (_: Exception) {}
                                                                    }
                                                                }
                                                            }
                                                            true
                                                        }
                                                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                                            if (isCurrentReleased) {
                                                                onPlay(selectedSeasonNum, currentEp.episodeNumber)
                                                            }
                                                            true
                                                        }
                                                        else -> false
                                                    }
                                                } else false
                                            }
                                            .focusable()
                                            .scale(if (isSpotlightEpFocused) 1.03f else 1.0f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF1A1A1A))
                                            .border(
                                                width = if (isSpotlightEpFocused) 2.5.dp else if (isPlayingCurrent) 1.5.dp else 0.dp,
                                                color = if (isSpotlightEpFocused) Color.White else if (isPlayingCurrent) Color.White.copy(0.7f) else Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                if (isCurrentReleased) {
                                                    onPlay(selectedSeasonNum, currentEp.episodeNumber)
                                                }
                                            }
                                    ) {
                                        AnimatedContent(
                                            targetState = currentEp,
                                            transitionSpec = {
                                                if (isEpNavigatingForward) {
                                                    (slideInHorizontally(animationSpec = tween(280)) { w -> w / 3 } + fadeIn(animationSpec = tween(240)))
                                                        .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { w -> -w / 3 } + fadeOut(animationSpec = tween(200)))
                                                } else {
                                                    (slideInHorizontally(animationSpec = tween(280)) { w -> -w / 3 } + fadeIn(animationSpec = tween(240)))
                                                        .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { w -> w / 3 } + fadeOut(animationSpec = tween(200)))
                                                }
                                            },
                                            label = "EpisodeSpotlightTransition",
                                            modifier = Modifier.fillMaxSize()
                                        ) { targetEp ->
                                            EpisodeThumbnailContent(
                                                ep = targetEp,
                                                fallbackUrl = currentItem.fullBackdropUrl ?: currentItem.fullPosterUrl,
                                                showPlayIcon = isSpotlightEpFocused || isPlayingCurrent
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "${currentEp.episodeNumber}. ${currentEp.name}",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (currentEp.overview.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = currentEp.overview,
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                LazyRow(
                                    state = upcomingEpRowState,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(end = 48.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(
                                        items = upcomingEpisodes,
                                        key = { _, ep -> "${selectedSeasonNum}_${ep.episodeNumber}" }
                                    ) { indexInUpcoming, ep ->
                                        val actualIndex = selectedEpisodeIndex + 1 + indexInUpcoming
                                        var isCardFocused by remember { mutableStateOf(false) }

                                        Column(
                                            modifier = Modifier
                                                .width(240.dp)
                                                .clickable {
                                                    isEpNavigatingForward = actualIndex > selectedEpisodeIndex
                                                    selectedEpisodeIndex = actualIndex
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .onFocusChanged { isCardFocused = it.isFocused }
                                                    .focusProperties {
                                                        up = if (hasMultipleSeasons) firstSeasonFocusRequester else playButtonFocusRequester
                                                        down = when {
                                                            hasRecommendations -> moreLikeThisFocusRequester
                                                            hasStudioWorks -> studioFocusRequester
                                                            else -> FocusRequester.Cancel
                                                        }
                                                    }
                                                    .focusable()
                                                    .scale(if (isCardFocused) 1.04f else 1.0f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF1F1F1F))
                                                    .border(
                                                        width = if (isCardFocused) 2.dp else 0.dp,
                                                        color = if (isCardFocused) Color.White else Color.Transparent,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        isEpNavigatingForward = actualIndex > selectedEpisodeIndex
                                                        selectedEpisodeIndex = actualIndex
                                                    }
                                            ) {
                                                EpisodeThumbnailContent(
                                                    ep = ep,
                                                    fallbackUrl = currentItem.fullBackdropUrl ?: currentItem.fullPosterUrl,
                                                    showPlayIcon = false
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Text(
                                                text = "${ep.episodeNumber}. ${ep.name}",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (ep.overview.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = ep.overview,
                                                    color = Color.White.copy(alpha = 0.6f),
                                                    fontSize = 11.sp,
                                                    lineHeight = 14.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }

            if (hasRecommendations) {
                item {
                    MediaRow(
                        title = "More Like This",
                        items = recommendations,
                        rowFocusRequester = moreLikeThisFocusRequester,
                        horizontalPadding = 48.dp,
                        onNavigateUp = {
                            coroutineScope.launch {
                                when {
                                    hasEpisodes -> {
                                        scrollToCenter(episodesRowIndex)
                                        try { firstEpisodeFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                    hasMultipleSeasons -> {
                                        scrollToCenter(seasonsRowIndex)
                                        try { firstSeasonFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                    else -> {
                                        scrollToCenter(0)
                                        try { playButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                }
                            }
                        },
                        onNavigateDown = if (hasStudioWorks) {
                            {
                                coroutineScope.launch {
                                    scrollToCenter(studioRowIndex)
                                    try { studioFocusRequester.requestFocus() } catch (_: Exception) {}
                                }
                            }
                        } else null,
                        onRowFocused = { scrollToCenter(moreLikeThisRowIndex) },
                        onItemClick = onMediaClick
                    )
                }
            }

            if (hasStudioWorks) {
                item {
                    val studioTitle = if (studioName.isNotBlank()) "More From $studioName" else "From This Studio"
                    MediaRow(
                        title = studioTitle,
                        items = studioWorks,
                        rowFocusRequester = studioFocusRequester,
                        horizontalPadding = 48.dp,
                        onNavigateUp = {
                            coroutineScope.launch {
                                when {
                                    hasRecommendations -> {
                                        scrollToCenter(moreLikeThisRowIndex)
                                        try { moreLikeThisFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                    hasEpisodes -> {
                                        scrollToCenter(episodesRowIndex)
                                        try { firstEpisodeFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                    hasMultipleSeasons -> {
                                        scrollToCenter(seasonsRowIndex)
                                        try { firstSeasonFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                    else -> {
                                        scrollToCenter(0)
                                        try { playButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                }
                            }
                        },
                        onRowFocused = { scrollToCenter(studioRowIndex) },
                        onItemClick = onMediaClick
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeThumbnailContent(
    ep: TvEpisode,
    fallbackUrl: String?,
    showPlayIcon: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val thumbUrl = ep.fullStillUrl ?: fallbackUrl
        if (thumbUrl != null) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = ep.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "E${ep.episodeNumber}",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.75f)
                        )
                    )
                )
        )

        if (showPlayIcon) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "E${ep.episodeNumber}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (ep.runtime > 0) {
                Box(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${ep.runtime}m",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

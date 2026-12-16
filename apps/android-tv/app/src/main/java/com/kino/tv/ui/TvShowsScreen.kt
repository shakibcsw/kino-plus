@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository
import com.kino.tv.ui.components.trapVerticalFocusExit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TvShowsScreen(
    onMediaClick: (MediaItem) -> Unit,
    onCategorySelected: (String) -> Unit = {},
    onBackToHome: () -> Unit = {},
    firstRowFocusRequester: FocusRequester = remember { FocusRequester() },
    headerFocusRequester: FocusRequester? = null,
    showInternalHeader: Boolean = true,
    onFocusHeader: () -> Unit = {},
    onContentReady: (Boolean) -> Unit = {}
) {
    val repository = remember { TmdbRepository() }
    var trendingTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var bingeShows by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var animeShows by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var realityShows by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val internalHeaderFocusRequester = remember { FocusRequester() }
    val resolvedHeaderRequester = if (showInternalHeader) internalHeaderFocusRequester else (headerFocusRequester ?: internalHeaderFocusRequester)
    var isHeaderFocused by remember { mutableStateOf(false) }

    val heroFocusRequester = firstRowFocusRequester
    val row1FocusRequester = remember { FocusRequester() }
    val mainListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    fun scrollToCenter(rowIndex: Int) {
        coroutineScope.launch {
            if (rowIndex == 0) {
                mainListState.animateScrollToItem(0, 0)
            } else {
                delay(40)
                val layoutInfo = mainListState.layoutInfo
                val viewportHeight = layoutInfo.viewportSize.height
                val rowItem = layoutInfo.visibleItemsInfo.find { it.index == rowIndex }
                if (rowItem != null) {
                    val currentOffset = rowItem.offset
                    val itemHeight = rowItem.size
                    val desiredTop = ((viewportHeight - itemHeight) / 2).coerceAtLeast(80)
                    val delta = currentOffset - desiredTop
                    if (Math.abs(delta) > 10) {
                        mainListState.animateScrollBy(delta.toFloat())
                    }
                } else {
                    mainListState.animateScrollToItem(rowIndex, 0)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val trending = repository.getTrendingTV()
            val popular = repository.getPopularTV()
            val binge = repository.getBingeWorthyShows()
            val anime = repository.getAnimeShows()
            val reality = repository.getRealityShows()

            if (trending.isNotEmpty()) trendingTv = trending
            if (popular.isNotEmpty()) popularTv = popular
            if (binge.isNotEmpty()) bingeShows = binge
            if (anime.isNotEmpty()) animeShows = anime
            if (reality.isNotEmpty()) realityShows = reality
            isLoading = false
        } catch (_: Exception) {
            isLoading = false
        }
    }

    val isContentReady = !(isLoading && trendingTv.isEmpty())
    LaunchedEffect(isContentReady) {
        onContentReady(isContentReady)
    }
    DisposableEffect(Unit) {
        onDispose { onContentReady(false) }
    }

    BackHandler(enabled = showInternalHeader && !isHeaderFocused) {
        resolvedHeaderRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
    ) {
        if (showInternalHeader) {
            HeaderMenu(
                selectedCategory = "TV Shows",
                homeFocusRequester = resolvedHeaderRequester,
                onCategorySelected = onCategorySelected,
                onFocusChange = { isHeaderFocused = it },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        if (isLoading && trendingTv.isEmpty()) {
            SkeletonFeedScreen()
        } else {
            LazyColumn(
                state = mainListState,
                modifier = Modifier
                    .fillMaxSize()
                    .trapVerticalFocusExit()
                    .focusGroup()
                    .focusRestorer(),
                contentPadding = PaddingValues(top = 76.dp, bottom = 320.dp)
            ) {
                item {
                    val tvHeroItems = remember(trendingTv, popularTv, bingeShows, animeShows, realityShows) {
                        (trendingTv + popularTv + bingeShows + animeShows + realityShows)
                            .filter { !it.isMovie && it.isReleased() }
                            .distinctBy { it.id }
                            .sortedByDescending { it.releaseDate }
                    }
                    HeroBanner(
                        items = tvHeroItems,
                        playButtonFocusRequester = heroFocusRequester,
                        upFocusRequester = resolvedHeaderRequester,
                        downFocusRequester = if (bingeShows.isNotEmpty()) row1FocusRequester else null,
                        onPlayClick = onMediaClick,
                        onBannerFocused = {
                            coroutineScope.launch { mainListState.animateScrollToItem(0, 0) }
                        },
                        modifier = Modifier
                            .padding(horizontal = 36.dp, vertical = 8.dp)
                            .onFocusChanged { state ->
                                if (state.hasFocus) {
                                    coroutineScope.launch { mainListState.animateScrollToItem(0, 0) }
                                }
                            }
                    )
                }

                if (bingeShows.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Binge-Worthy TV Shows",
                            items = bingeShows,
                            rowFocusRequester = row1FocusRequester,
                            onNavigateUp = {
                                coroutineScope.launch {
                                    mainListState.animateScrollToItem(0, 0)
                                    heroFocusRequester.requestFocus()
                                }
                            },
                            onRowFocused = { scrollToCenter(1) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (popularTv.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Popular Series",
                            items = popularTv,
                            onRowFocused = { scrollToCenter(2) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (animeShows.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Anime & Animation",
                            items = animeShows,
                            onRowFocused = { scrollToCenter(3) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (realityShows.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Reality & Lifestyle TV",
                            items = realityShows,
                            onRowFocused = { scrollToCenter(4) },
                            onItemClick = onMediaClick
                        )
                    }
                }
            }
        }
    }
}

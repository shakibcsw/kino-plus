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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository
import com.kino.tv.ui.components.trapVerticalFocusExit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MoviesScreen(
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
    var trendingMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var actionMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var scifiMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var horrorMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var dramas by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var topRatedMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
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
            val trending = repository.getTrendingMovies()
            val action = repository.getActionMovies()
            val scifi = repository.getSciFiMovies()
            val horror = repository.getHorrorMovies()
            val drama = repository.getAwardWinningDramas()
            val topRated = repository.getTopRatedMovies()

            if (trending.isNotEmpty()) trendingMovies = trending
            if (action.isNotEmpty()) actionMovies = action
            if (scifi.isNotEmpty()) scifiMovies = scifi
            if (horror.isNotEmpty()) horrorMovies = horror
            if (drama.isNotEmpty()) dramas = drama
            if (topRated.isNotEmpty()) topRatedMovies = topRated
            isLoading = false
        } catch (_: Exception) {
            isLoading = false
        }
    }

    val isContentReady = !(isLoading && trendingMovies.isEmpty())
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
                selectedCategory = "Movies",
                homeFocusRequester = resolvedHeaderRequester,
                onCategorySelected = onCategorySelected,
                onFocusChange = { isHeaderFocused = it },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        if (isLoading && trendingMovies.isEmpty()) {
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
                    val movieHeroItems = remember(trendingMovies, actionMovies, scifiMovies, horrorMovies, dramas, topRatedMovies) {
                        (trendingMovies + actionMovies + scifiMovies + horrorMovies + dramas + topRatedMovies)
                            .filter { it.isMovie && it.isReleased() }
                            .distinctBy { it.id }
                            .sortedByDescending { it.releaseDate }
                    }
                    HeroBanner(
                        items = movieHeroItems,
                        playButtonFocusRequester = heroFocusRequester,
                        upFocusRequester = resolvedHeaderRequester,
                        downFocusRequester = if (actionMovies.isNotEmpty()) row1FocusRequester else null,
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

                if (actionMovies.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Action Blockbusters",
                            items = actionMovies,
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

                if (scifiMovies.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Sci-Fi & Cyberpunk",
                            items = scifiMovies,
                            onRowFocused = { scrollToCenter(2) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (horrorMovies.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Horror & Thrillers",
                            items = horrorMovies,
                            onRowFocused = { scrollToCenter(3) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (dramas.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Award-Winning Dramas",
                            items = dramas,
                            onRowFocused = { scrollToCenter(4) },
                            onItemClick = onMediaClick
                        )
                    }
                }

                if (topRatedMovies.isNotEmpty()) {
                    item {
                        MediaRow(
                            title = "Top Rated Movies",
                            items = topRatedMovies,
                            onRowFocused = { scrollToCenter(5) },
                            onItemClick = onMediaClick
                        )
                    }
                }
            }
        }
    }
}

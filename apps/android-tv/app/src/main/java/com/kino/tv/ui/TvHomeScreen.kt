@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository
import com.kino.tv.data.UserDataRepository
import com.kino.tv.ui.components.trapVerticalFocusExit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TvHomeScreen(
    onMediaClick: (MediaItem) -> Unit = {},
    initialTab: String = "Home",
    onTabChange: ((String) -> Unit)? = null,
    isScreenActive: Boolean = true,
    isIntroVisible: Boolean = false
) {
    val context = LocalContext.current
    val repository = remember { TmdbRepository() }
    val userDataRepo = remember { UserDataRepository.getInstance(context) }

    val continueWatchingItems by userDataRepo.continueWatching
    val watchlistItems by userDataRepo.watchlist

    var isInitialLoading by remember { mutableStateOf(true) }
    var nextWatchItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var topPicksItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var trendingMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularTvItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    var mostWatchlistedItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var recommendedItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var bingeShowsItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var horrorItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var animeItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var actionItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var scifiItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var dramaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var realityItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val searchHeaderFocusRequester = remember { FocusRequester() }
    val homeHeaderFocusRequester = remember { FocusRequester() }
    val moviesHeaderFocusRequester = remember { FocusRequester() }
    val tvShowsHeaderFocusRequester = remember { FocusRequester() }
    val watchlistHeaderFocusRequester = remember { FocusRequester() }

    val homeHeroFocusRequester = remember { FocusRequester() }
    val continueWatchingFocusRequester = remember { FocusRequester() }
    val mostWatchlistedFocusRequester = remember { FocusRequester() }
    val searchKeyboardFocusRequester = remember { FocusRequester() }
    val moviesFirstCardFocusRequester = remember { FocusRequester() }
    val tvShowsFirstCardFocusRequester = remember { FocusRequester() }
    val watchlistFirstCardFocusRequester = remember { FocusRequester() }

    val mainListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var isHeaderFocused by remember { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(initialTab) }
    var isMoviesContentReady by remember { mutableStateOf(false) }
    var isTvShowsContentReady by remember { mutableStateOf(false) }

    LaunchedEffect(initialTab) {
        currentTab = initialTab
    }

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
            val trendingTv = repository.getTrendingTV()
            val movies = repository.getTrendingMovies()
            val popularTv = repository.getPopularTV()
            val topRated = repository.getTopRatedMovies()

            if (trendingTv.isNotEmpty()) nextWatchItems = trendingTv
            if (topRated.isNotEmpty()) topPicksItems = topRated
            if (movies.isNotEmpty()) trendingMovies = movies
            if (popularTv.isNotEmpty()) popularTvItems = popularTv
            isInitialLoading = false

            launch {
                val wl = repository.getMostWatchlisted()
                if (wl.isNotEmpty()) mostWatchlistedItems = wl
            }
            launch {
                val rec = repository.getRecommendedMovies()
                if (rec.isNotEmpty()) recommendedItems = rec
            }
            launch {
                val binge = repository.getBingeWorthyShows()
                if (binge.isNotEmpty()) bingeShowsItems = binge
            }
            launch {
                val horror = repository.getHorrorMovies()
                if (horror.isNotEmpty()) horrorItems = horror
            }
            launch {
                val anime = repository.getAnimeShows()
                if (anime.isNotEmpty()) animeItems = anime
            }
            launch {
                val action = repository.getActionMovies()
                if (action.isNotEmpty()) actionItems = action
            }
            launch {
                val scifi = repository.getSciFiMovies()
                if (scifi.isNotEmpty()) scifiItems = scifi
            }
            launch {
                val dramas = repository.getAwardWinningDramas()
                if (dramas.isNotEmpty()) dramaItems = dramas
            }
            launch {
                val reality = repository.getRealityShows()
                if (reality.isNotEmpty()) realityItems = reality
            }
        } catch (_: Exception) {
            isInitialLoading = false
        }
    }

    LaunchedEffect(continueWatchingItems) {
        val missing = continueWatchingItems.filter {
            it.tmdbId > 0 && (it.posterPath.isNullOrBlank() || it.backdropPath.isNullOrBlank())
        }
        for (item in missing) {
            val details = repository.getMediaDetails(item.tmdbId, item.isMovie)
            if (details != null && (details.posterPath != null || details.backdropPath != null)) {
                userDataRepo.updateContinueWatchingItemMedia(
                    tmdbId = item.tmdbId,
                    posterPath = details.posterPath,
                    backdropPath = details.backdropPath,
                    title = if (item.title.isBlank()) details.title else null,
                    year = details.year,
                    overview = details.overview
                )
            }
        }
    }

    LaunchedEffect(isIntroVisible) {
        if (!isIntroVisible) {
            delay(120)
            try {
                when (currentTab) {
                    "Search" -> searchHeaderFocusRequester.requestFocus()
                    "Movies" -> moviesHeaderFocusRequester.requestFocus()
                    "TV Shows" -> tvShowsHeaderFocusRequester.requestFocus()
                    "Watchlist" -> watchlistHeaderFocusRequester.requestFocus()
                    else -> homeHeaderFocusRequester.requestFocus()
                }
            } catch (_: Exception) {}
        }
    }

    BackHandler(enabled = currentTab != "Home" || !isHeaderFocused) {
        if (!isHeaderFocused) {
            when (currentTab) {
                "Search" -> searchHeaderFocusRequester.requestFocus()
                "Movies" -> moviesHeaderFocusRequester.requestFocus()
                "TV Shows" -> tvShowsHeaderFocusRequester.requestFocus()
                "Watchlist" -> watchlistHeaderFocusRequester.requestFocus()
                else -> {
                    homeHeaderFocusRequester.requestFocus()
                    coroutineScope.launch {
                        mainListState.animateScrollToItem(0, 0)
                    }
                }
            }
        } else {
            currentTab = "Home"
            onTabChange?.invoke("Home")
            coroutineScope.launch {
                delay(50)
                try {
                    homeHeaderFocusRequester.requestFocus()
                } catch (_: Exception) {}
            }
        }
    }

    val navOrder = remember { listOf("Search", "Home", "Movies", "TV Shows", "Watchlist") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
    ) {
        AnimatedContent(
            targetState = currentTab,
            transitionSpec = {
                val targetIdx = navOrder.indexOf(targetState).let { if (it == -1) 1 else it }
                val initialIdx = navOrder.indexOf(initialState).let { if (it == -1) 1 else it }
                val slideForward = targetIdx >= initialIdx
                if (slideForward) {
                    (slideInHorizontally(animationSpec = tween(280)) { width -> width / 3 } + fadeIn(animationSpec = tween(240)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { width -> -width / 3 } + fadeOut(animationSpec = tween(200)))
                } else {
                    (slideInHorizontally(animationSpec = tween(280)) { width -> -width / 3 } + fadeIn(animationSpec = tween(240)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { width -> width / 3 } + fadeOut(animationSpec = tween(200)))
                }
            },
            label = "TabContentTransition",
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
            when (activeTab) {
                "Search" -> {
                    SearchScreen(
                        onMediaClick = onMediaClick,
                        firstKeyFocusRequester = searchKeyboardFocusRequester,
                        headerFocusRequester = searchHeaderFocusRequester,
                        showInternalHeader = false,
                        onFocusHeader = {
                            searchHeaderFocusRequester.requestFocus()
                        },
                        onBackToHome = {
                            currentTab = "Home"
                            onTabChange?.invoke("Home")
                            coroutineScope.launch {
                                delay(50)
                                homeHeaderFocusRequester.requestFocus()
                            }
                        }
                    )
                }
                "Movies" -> {
                    MoviesScreen(
                        onMediaClick = onMediaClick,
                        firstRowFocusRequester = moviesFirstCardFocusRequester,
                        headerFocusRequester = moviesHeaderFocusRequester,
                        showInternalHeader = false,
                        onFocusHeader = {
                            moviesHeaderFocusRequester.requestFocus()
                        },
                        onContentReady = { isMoviesContentReady = it },
                        onBackToHome = {
                            currentTab = "Home"
                            onTabChange?.invoke("Home")
                            coroutineScope.launch {
                                delay(50)
                                homeHeaderFocusRequester.requestFocus()
                            }
                        }
                    )
                }
                "TV Shows" -> {
                    TvShowsScreen(
                        onMediaClick = onMediaClick,
                        firstRowFocusRequester = tvShowsFirstCardFocusRequester,
                        headerFocusRequester = tvShowsHeaderFocusRequester,
                        showInternalHeader = false,
                        onFocusHeader = {
                            tvShowsHeaderFocusRequester.requestFocus()
                        },
                        onContentReady = { isTvShowsContentReady = it },
                        onBackToHome = {
                            currentTab = "Home"
                            onTabChange?.invoke("Home")
                            coroutineScope.launch {
                                delay(50)
                                homeHeaderFocusRequester.requestFocus()
                            }
                        }
                    )
                }
                "Watchlist" -> {
                    if (watchlistItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 72.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = "Your Watchlist is Empty",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Add movies and TV shows from the details screen to watch them later.",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 48.dp, end = 48.dp)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                contentPadding = PaddingValues(top = 80.dp, bottom = 60.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    count = watchlistItems.size,
                                    key = { index -> watchlistItems[index].id }
                                ) { index ->
                                    val item = watchlistItems[index]
                                    SearchMediaCard(
                                        mediaItem = item,
                                        onClick = { onMediaClick(item) },
                                        modifier = Modifier
                                            .then(if (index == 0) Modifier.focusRequester(watchlistFirstCardFocusRequester) else Modifier)
                                            .focusProperties {
                                                if (index < 5) {
                                                    up = watchlistHeaderFocusRequester
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (isInitialLoading && trendingMovies.isEmpty()) {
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
                                val homeHeroItems = remember(trendingMovies, nextWatchItems, popularTvItems, topPicksItems) {
                                    val releasedAll = (trendingMovies + nextWatchItems + popularTvItems + topPicksItems)
                                        .filter { it.isReleased() }
                                        .distinctBy { it.id }
                                    val releasedMovies = releasedAll.filter { it.isMovie }.sortedByDescending { it.releaseDate }
                                    val releasedShows = releasedAll.filter { !it.isMovie }.sortedByDescending { it.releaseDate }
                                    val mixed = mutableListOf<MediaItem>()
                                    val maxLen = maxOf(releasedMovies.size, releasedShows.size)
                                    for (i in 0 until maxLen) {
                                        if (i < releasedMovies.size) mixed.add(releasedMovies[i])
                                        if (i < releasedShows.size) mixed.add(releasedShows[i])
                                    }
                                    mixed
                                }
                                val hasWatchlisted = mostWatchlistedItems.isNotEmpty() || nextWatchItems.isNotEmpty()
                                HeroBanner(
                                    items = homeHeroItems,
                                    playButtonFocusRequester = homeHeroFocusRequester,
                                    upFocusRequester = homeHeaderFocusRequester,
                                    downFocusRequester = when {
                                        continueWatchingItems.isNotEmpty() -> continueWatchingFocusRequester
                                        hasWatchlisted -> mostWatchlistedFocusRequester
                                        else -> null
                                    },
                                    onPlayClick = onMediaClick,
                                    onBannerFocused = {
                                        coroutineScope.launch {
                                            mainListState.animateScrollToItem(0, 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 36.dp, vertical = 8.dp)
                                        .onFocusChanged { state ->
                                            if (state.hasFocus) {
                                                coroutineScope.launch {
                                                    mainListState.animateScrollToItem(0, 0)
                                                }
                                            }
                                        }
                                )
                            }

                            if (continueWatchingItems.isNotEmpty()) {
                                item {
                                    val cwMediaItems = remember(continueWatchingItems) {
                                        continueWatchingItems.map { it.toMediaItem() }
                                    }
                                    MediaRow(
                                        title = "Continue Watching",
                                        items = cwMediaItems,
                                        rowFocusRequester = continueWatchingFocusRequester,
                                        onNavigateUp = {
                                            coroutineScope.launch {
                                                mainListState.animateScrollToItem(0, 0)
                                                try {
                                                    homeHeroFocusRequester.requestFocus()
                                                } catch (_: Exception) {}
                                            }
                                        },
                                        onNavigateDown = {
                                            coroutineScope.launch {
                                                scrollToCenter(2)
                                                try {
                                                    mostWatchlistedFocusRequester.requestFocus()
                                                } catch (_: Exception) {}
                                            }
                                        },
                                        onRowFocused = { scrollToCenter(1) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            val watchlisted = if (mostWatchlistedItems.isNotEmpty()) mostWatchlistedItems else nextWatchItems
                            if (watchlisted.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Most Watchlisted This Week",
                                        items = watchlisted,
                                        rowFocusRequester = mostWatchlistedFocusRequester,
                                        onNavigateUp = {
                                            coroutineScope.launch {
                                                if (continueWatchingItems.isNotEmpty()) {
                                                    scrollToCenter(1)
                                                    try {
                                                        continueWatchingFocusRequester.requestFocus()
                                                    } catch (_: Exception) {}
                                                } else {
                                                    mainListState.animateScrollToItem(0, 0)
                                                    try {
                                                        homeHeroFocusRequester.requestFocus()
                                                    } catch (_: Exception) {}
                                                }
                                            }
                                        },
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 2 else 1) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            val recommended = if (recommendedItems.isNotEmpty()) recommendedItems else topPicksItems
                            if (recommended.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Recommended For You",
                                        items = recommended,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 3 else 2) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            val binge = if (bingeShowsItems.isNotEmpty()) bingeShowsItems else popularTvItems
                            if (binge.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Binge-Worthy Shows",
                                        items = binge,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 4 else 3) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (horrorItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Spine-Chilling Horror Debuts",
                                        items = horrorItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 5 else 4) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (animeItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Anime Hits & Animation",
                                        items = animeItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 6 else 5) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (actionItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "High-Octane Action Blockbusters",
                                        items = actionItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 7 else 6) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (scifiItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Sci-Fi & Cyberpunk Visions",
                                        items = scifiItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 8 else 7) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (dramaItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Critically Acclaimed Dramas",
                                        items = dramaItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 9 else 8) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }

                            if (realityItems.isNotEmpty()) {
                                item {
                                    MediaRow(
                                        title = "Reality & Lifestyle TV",
                                        items = realityItems,
                                        onRowFocused = { scrollToCenter(if (continueWatchingItems.isNotEmpty()) 10 else 9) },
                                        onItemClick = onMediaClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val isHomeReady = !(isInitialLoading && trendingMovies.isEmpty())
        val activeDownRequester = when (currentTab) {
            "Search" -> searchKeyboardFocusRequester
            "Movies" -> if (isMoviesContentReady) moviesFirstCardFocusRequester else FocusRequester.Cancel
            "TV Shows" -> if (isTvShowsContentReady) tvShowsFirstCardFocusRequester else FocusRequester.Cancel
            "Watchlist" -> if (watchlistItems.isNotEmpty()) watchlistFirstCardFocusRequester else FocusRequester.Cancel
            else -> if (isHomeReady) homeHeroFocusRequester else FocusRequester.Cancel
        }

        HeaderMenu(
            selectedCategory = currentTab,
            searchFocusRequester = searchHeaderFocusRequester,
            homeFocusRequester = homeHeaderFocusRequester,
            moviesFocusRequester = moviesHeaderFocusRequester,
            tvShowsFocusRequester = tvShowsHeaderFocusRequester,
            watchlistFocusRequester = watchlistHeaderFocusRequester,
            downFocusRequester = activeDownRequester,
            onCategorySelected = { category ->
                currentTab = category
                onTabChange?.invoke(category)
                if (category == "Home") {
                    coroutineScope.launch {
                        mainListState.animateScrollToItem(0, 0)
                    }
                }
            },
            onFocusChange = { isHeaderFocused = it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
        )
    }
}

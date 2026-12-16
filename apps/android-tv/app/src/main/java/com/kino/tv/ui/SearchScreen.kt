@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.kino.tv.data.LiveChannel
import com.kino.tv.data.LiveTvRepository
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository
import com.kino.tv.data.UserDataRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    onMediaClick: (MediaItem) -> Unit,
    onLiveChannelClick: (LiveChannel, List<LiveChannel>, Int) -> Unit = { _, _, _ -> },
    onCategorySelected: (String) -> Unit = {},
    onBackToHome: () -> Unit = {},
    firstKeyFocusRequester: FocusRequester = remember { FocusRequester() },
    headerFocusRequester: FocusRequester? = null,
    showInternalHeader: Boolean = true,
    onFocusHeader: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember { TmdbRepository() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val liveTvRepo = remember { LiveTvRepository(context) }
    val userDataRepo = remember { UserDataRepository.getInstance(context) }
    val searchHistory by userDataRepo.searchHistory

    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var mediaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var liveChannels by remember { mutableStateOf<List<LiveChannel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val internalHeaderFocusRequester = remember { FocusRequester() }
    val resolvedHeaderRequester = if (showInternalHeader) internalHeaderFocusRequester else (headerFocusRequester ?: internalHeaderFocusRequester)
    val gridFocusRequester = remember { FocusRequester() }

    var isHeaderFocused by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun triggerSearch(query: String) {
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            if (query.isBlank()) {
                if (selectedGenre != null) {
                    isLoading = true
                    val mDeferred = async { repository.getMediaByGenre(selectedGenre!!) }
                    val cDeferred = async { liveTvRepo.searchChannels(selectedGenre!!) }
                    mediaItems = mDeferred.await()
                    liveChannels = cDeferred.await()
                    isLoading = false
                } else {
                    isLoading = true
                    mediaItems = repository.getSearchRecommendations()
                    liveChannels = emptyList()
                    isLoading = false
                }
            } else {
                isLoading = true
                delay(250)
                val mDeferred = async { repository.searchMedia(query) }
                val cDeferred = async { liveTvRepo.searchChannels(query) }
                mediaItems = mDeferred.await()
                liveChannels = cDeferred.await()
                isLoading = false
                if (query.trim().length >= 2) {
                    userDataRepo.addSearchQuery(query.trim())
                }
            }
        }
    }

    fun triggerGenreSelect(genre: String) {
        selectedGenre = genre
        searchQuery = ""
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            isLoading = true
            val mDeferred = async { repository.getMediaByGenre(genre) }
            val cDeferred = async { liveTvRepo.searchChannels(genre) }
            mediaItems = mDeferred.await()
            liveChannels = cDeferred.await()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        val recs = repository.getSearchRecommendations()
        if (recs.isNotEmpty()) {
            mediaItems = recs
        }
    }

    BackHandler {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
            triggerSearch("")
        } else if (selectedGenre != null) {
            selectedGenre = null
            triggerSearch("")
        } else {
            onFocusHeader()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.Backspace -> {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = searchQuery.dropLast(1)
                                selectedGenre = null
                                triggerSearch(searchQuery)
                                return@onKeyEvent true
                            }
                        }
                        Key.Spacebar -> {
                            searchQuery += " "
                            selectedGenre = null
                            triggerSearch(searchQuery)
                            return@onKeyEvent true
                        }
                        else -> {
                            val unicodeChar = keyEvent.utf16CodePoint.toChar()
                            if (unicodeChar.isLetterOrDigit()) {
                                searchQuery += unicodeChar
                                selectedGenre = null
                                triggerSearch(searchQuery)
                                return@onKeyEvent true
                            }
                        }
                    }
                }
                false
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 80.dp, start = 36.dp, end = 36.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF222222))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (searchQuery.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (searchQuery.isEmpty()) "Search movies & series..." else searchQuery,
                            color = if (searchQuery.isEmpty()) Color.White.copy(alpha = 0.45f) else Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (searchQuery.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                text = "⌫",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .focusProperties {
                                        up = resolvedHeaderRequester
                                    }
                                    .clickable {
                                        searchQuery = ""
                                        triggerSearch("")
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TvSearchKeyboard(
                    firstKeyFocusRequester = firstKeyFocusRequester,
                    upFocusRequester = resolvedHeaderRequester,
                    onKeyPress = { char ->
                        searchQuery += char
                        selectedGenre = null
                        triggerSearch(searchQuery)
                    },
                    onBackspace = {
                        if (searchQuery.isNotEmpty()) {
                            searchQuery = searchQuery.dropLast(1)
                            selectedGenre = null
                            triggerSearch(searchQuery)
                        }
                    },
                    onSpace = {
                        searchQuery += " "
                        selectedGenre = null
                        triggerSearch(searchQuery)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                val genres = listOf(
                    "Comedies", "Action", "Sci-Fi", "Horror",
                    "Documentaries", "Anime", "Romance", "Drama", "Thriller"
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(genres) { genre ->
                        val isCurrent = selectedGenre.equals(genre, ignoreCase = true)
                        var isFocused by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isFocused -> Color.White
                                        isCurrent -> Color.White.copy(alpha = 0.22f)
                                        else -> Color.Transparent
                                    }
                                )
                                .onFocusChanged { focusState ->
                                    isFocused = focusState.isFocused
                                }
                                .focusable()
                                .onKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                    ) {
                                        triggerGenreSelect(genre)
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .clickable { triggerGenreSelect(genre) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = genre,
                                color = when {
                                    isFocused -> Color.Black
                                    isCurrent -> Color.White
                                    else -> Color.White.copy(alpha = 0.65f)
                                },
                                fontSize = 14.sp,
                                fontWeight = if (isFocused || isCurrent) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val headerTitle = when {
                        searchQuery.isNotBlank() -> "Results for \"$searchQuery\""
                        selectedGenre != null -> "$selectedGenre Movies & Series"
                        else -> if (mediaItems.isNotEmpty()) "Trending & Popular" else ""
                    }

                    Text(
                        text = headerTitle,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (searchQuery.isBlank() && selectedGenre == null && searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Recent Searches",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Clear History",
                            color = Color(0xFFE50914),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .focusProperties {
                                    up = resolvedHeaderRequester
                                }
                                .clickable { userDataRepo.clearSearchHistory() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(searchHistory) { historyQuery ->
                            var isChipFocused by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .focusProperties {
                                        up = resolvedHeaderRequester
                                    }
                                    .onFocusChanged { isChipFocused = it.isFocused }
                                    .focusable()
                                    .background(
                                        color = if (isChipFocused) Color.White else Color(0x22FFFFFF),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        width = if (isChipFocused) 1.5.dp else 0.dp,
                                        color = Color.White,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        searchQuery = historyQuery
                                        triggerSearch(historyQuery)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = if (isChipFocused) Color.Black else Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = historyQuery,
                                        color = if (isChipFocused) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    SkeletonGrid(columns = 4, itemCount = 8)
                } else if (mediaItems.isEmpty() && liveChannels.isEmpty() && searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No titles or channels found matching \"$searchQuery\"",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try searching for a different movie, TV show, or live channel name.",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(gridFocusRequester),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        if (liveChannels.isNotEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFE50914), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Live TV Channels (${liveChannels.size})",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(bottom = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(
                                        items = liveChannels,
                                        key = { _, ch -> "ch_${ch.id}_${ch.name}" }
                                    ) { chIdx, channel ->
                                        LiveChannelCard(
                                            channel = channel,
                                            onClick = { onLiveChannelClick(channel, liveChannels, chIdx) },
                                            modifier = Modifier.focusProperties {
                                                up = resolvedHeaderRequester
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (mediaItems.isNotEmpty()) {
                            if (liveChannels.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Movies & TV Series (${mediaItems.size})",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                }
                            }

                            val hasLiveChannelsAbove = liveChannels.isNotEmpty()
                            val hasHistoryAbove = searchQuery.isBlank() && selectedGenre == null && searchHistory.isNotEmpty()

                            itemsIndexed(
                                items = mediaItems.chunked(4),
                                key = { rowIndex, row -> "row_${rowIndex}_${row.first().id}" }
                            ) { rowIndex, rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    for (item in rowItems) {
                                        SearchMediaCard(
                                            mediaItem = item,
                                            onClick = { onMediaClick(item) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .focusProperties {
                                                    if (rowIndex == 0 && !hasLiveChannelsAbove && !hasHistoryAbove) {
                                                        up = resolvedHeaderRequester
                                                    }
                                                }
                                        )
                                    }
                                    if (rowItems.size < 4) {
                                        repeat(4 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showInternalHeader) {
            HeaderMenu(
                selectedCategory = "Search",
                searchFocusRequester = resolvedHeaderRequester,
                onCategorySelected = { category ->
                    if (category.equals("Home", ignoreCase = true)) {
                        onBackToHome()
                    } else {
                        onCategorySelected(category)
                    }
                },
                onFocusChange = { isHeaderFocused = it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .focusProperties {
                        down = firstKeyFocusRequester
                    }
            )
        }
    }
}

@Composable
private fun TvSearchKeyboard(
    firstKeyFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester? = null,
    onKeyPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyRows = listOf(
        listOf('a', 'b', 'c', 'd', 'e', 'f'),
        listOf('g', 'h', 'i', 'j', 'k', 'l'),
        listOf('m', 'n', 'o', 'p', 'q', 'r'),
        listOf('s', 't', 'u', 'v', 'w', 'x'),
        listOf('y', 'z', '1', '2', '3', '4'),
        listOf('5', '6', '7', '8', '9', '0')
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TvKeyboardKey(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .focusRequester(firstKeyFocusRequester)
                    .focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                    },
                onClick = onSpace
            ) { contentColor ->
                Icon(
                    imageVector = Icons.Default.SpaceBar,
                    contentDescription = "Space",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            TvKeyboardKey(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                    },
                onClick = onBackspace
            ) { contentColor ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        keyRows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowKeys.forEach { char ->
                    TvKeyboardKey(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        onClick = { onKeyPress(char) }
                    ) { contentColor ->
                        Text(
                            text = char.toString(),
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvKeyboardKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (contentColor: Color) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color(0xFF222222),
        animationSpec = tween(120),
        label = "KeyBg"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White.copy(alpha = 0.9f),
        animationSpec = tween(120),
        label = "KeyContent"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content(contentColor)
    }
}

@Composable
fun SearchMediaCard(
    mediaItem: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E1E1E))
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color.White else Color(0x22FFFFFF),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = mediaItem.fullPosterUrl ?: mediaItem.fullBackdropUrl,
            contentDescription = mediaItem.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.90f)
                        ),
                        startY = 140f
                    )
                )
        )

        Text(
            text = mediaItem.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

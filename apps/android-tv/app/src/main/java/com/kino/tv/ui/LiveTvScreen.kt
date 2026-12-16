@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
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
import coil.request.ImageRequest
import com.kino.tv.data.LiveChannel
import com.kino.tv.data.LiveTvRepository
import com.kino.tv.data.LiveTvSection
import com.kino.tv.ui.components.trapVerticalFocusExit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LiveTvScreen(
    onPlayChannel: (LiveChannel, List<LiveChannel>, Int) -> Unit,
    onCategorySelected: (String) -> Unit = {},
    onBackToHome: () -> Unit = {},
    firstChannelFocusRequester: FocusRequester = remember { FocusRequester() },
    headerFocusRequester: FocusRequester? = null,
    showInternalHeader: Boolean = true,
    isScreenActive: Boolean = true,
    onFocusHeader: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { LiveTvRepository(context) }
    var sections by remember { mutableStateOf<List<LiveTvSection>>(emptyList()) }
    var heroChannel by remember { mutableStateOf<LiveChannel?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val internalHeaderFocusRequester = remember { FocusRequester() }
    val resolvedHeaderRequester = if (showInternalHeader) internalHeaderFocusRequester else (headerFocusRequester ?: internalHeaderFocusRequester)
    var isHeaderFocused by remember { mutableStateOf(false) }

    val rowFirstCardRequesters: List<FocusRequester> = remember(sections.size) {
        List(sections.size) { FocusRequester() }
    }
    val rowLazyStates: List<LazyListState> = remember(sections.size) {
        List(sections.size) { LazyListState() }
    }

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
        val data = repository.getLiveTvData()
        sections = data.sections
        heroChannel = data.heroChannel
        isLoading = false
    }

    BackHandler(enabled = !isHeaderFocused) {
        resolvedHeaderRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
    ) {
        if (showInternalHeader) {
            HeaderMenu(
                selectedCategory = "Live TV",
                homeFocusRequester = resolvedHeaderRequester,
                onCategorySelected = onCategorySelected,
                onFocusChange = { isHeaderFocused = it },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Loading Live Channels...",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                state = mainListState,
                modifier = Modifier
                    .fillMaxSize()
                    .trapVerticalFocusExit(),
                contentPadding = PaddingValues(top = 76.dp, bottom = 320.dp)
            ) {
                if (heroChannel != null) {
                    item {
                        val allChannels = remember(sections) { sections.flatMap { it.channels } }
                        val heroIndex = remember(heroChannel, allChannels) {
                            val idx = allChannels.indexOfFirst { it.id == heroChannel!!.id }
                            if (idx >= 0) idx else 0
                        }

                        LiveTvHeroBanner(
                            channel = heroChannel!!,
                            playButtonFocusRequester = firstChannelFocusRequester,
                            onPlayClick = {
                                onPlayChannel(heroChannel!!, allChannels, heroIndex)
                            },
                            modifier = Modifier
                                .padding(horizontal = 36.dp, vertical = 8.dp)
                                .focusProperties {
                                    up = resolvedHeaderRequester
                                }
                                .onFocusChanged { state ->
                                    if (state.hasFocus) {
                                        coroutineScope.launch {
                                            mainListState.animateScrollToItem(0, 0)
                                        }
                                    }
                                }
                        )
                    }
                }

                itemsIndexed(sections) { sIndex, section ->
                    val actualRowIndex = if (heroChannel != null) sIndex + 1 else sIndex
                    val firstCardRequester = rowFirstCardRequesters.getOrElse(sIndex) { FocusRequester() }
                    val rowLazyState = rowLazyStates.getOrElse(sIndex) { rememberLazyListState() }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = section.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 36.dp, end = 36.dp, bottom = 12.dp)
                        )

                        LazyRow(
                            state = rowLazyState,
                            contentPadding = PaddingValues(horizontal = 36.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(section.channels) { cIndex, channel ->
                                val cardModifier = if (cIndex == 0) {
                                    if (sIndex == 0 && heroChannel == null) Modifier.focusRequester(firstChannelFocusRequester)
                                    else Modifier.focusRequester(firstCardRequester)
                                } else Modifier

                                LiveChannelCard(
                                    channel = channel,
                                    onClick = {
                                        onPlayChannel(channel, section.channels, cIndex)
                                    },
                                    modifier = cardModifier
                                        .focusProperties {
                                            if (sIndex == 0 && heroChannel == null) {
                                                up = resolvedHeaderRequester
                                            }
                                        }
                                        .onFocusChanged { state ->
                                            if (state.isFocused) {
                                                scrollToCenter(actualRowIndex)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveChannelCard(
    channel: LiveChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(160.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else false
            }
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(95.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F1F1F))
                .border(
                    width = if (isFocused) 2.5.dp else 0.dp,
                    color = if (isFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!channel.logo.isNullOrBlank()) {
                val context = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(channel.logo)
                        .crossfade(true)
                        .build(),
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Tv,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = channel.name,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start
        )
    }
}

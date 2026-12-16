package com.kino.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.kino.tv.data.MediaItem

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MediaRow(
    title: String,
    items: List<MediaItem>,
    modifier: Modifier = Modifier,
    rowFocusRequester: FocusRequester = remember { FocusRequester() },
    horizontalPadding: Dp = 36.dp,
    onNavigateUp: (() -> Unit)? = null,
    onNavigateDown: (() -> Unit)? = null,
    onRowFocused: () -> Unit = {},
    onItemClick: (MediaItem) -> Unit = {}
) {
    if (items.isEmpty()) return

    var selectedIndex by remember(items.firstOrNull()?.id) { mutableIntStateOf(0) }
    var isNavigatingForward by remember { mutableStateOf(true) }

    val currentItem = items.getOrElse(selectedIndex) { items.first() }

    val upcomingItems = remember(items, selectedIndex) {
        if (selectedIndex + 1 < items.size) {
            items.subList(selectedIndex + 1, items.size)
        } else {
            emptyList()
        }
    }

    val lazyRowState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        lazyRowState.scrollToItem(0, 0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .onFocusChanged { focusState ->
                if (focusState.hasFocus) {
                    onRowFocused()
                }
            }
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = horizontalPadding, end = horizontalPadding, bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalPadding),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SpotlightMediaCard(
                mediaItem = currentItem,
                isNavigatingForward = isNavigatingForward,
                focusRequester = rowFocusRequester,
                onNavigateRight = {
                    if (selectedIndex < items.size - 1) {
                        isNavigatingForward = true
                        selectedIndex++
                    }
                },
                onNavigateLeft = {
                    if (selectedIndex > 0) {
                        isNavigatingForward = false
                        selectedIndex--
                    }
                },
                onNavigateUp = onNavigateUp,
                onNavigateDown = onNavigateDown,
                onCardFocused = {
                    onRowFocused()
                },
                onClick = {
                    onItemClick(currentItem)
                }
            )

            LazyRow(
                state = lazyRowState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(end = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = upcomingItems,
                    key = { _, item -> item.id }
                ) { indexInUpcoming, item ->
                    val actualIndex = selectedIndex + 1 + indexInUpcoming
                    CompactPosterCard(
                        mediaItem = item,
                        onNavigateUp = onNavigateUp,
                        onNavigateDown = onNavigateDown,
                        onClick = {
                            isNavigatingForward = actualIndex > selectedIndex
                            selectedIndex = actualIndex
                        }
                    )
                }
            }
        }
    }
}

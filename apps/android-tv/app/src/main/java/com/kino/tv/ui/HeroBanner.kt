@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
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
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.kino.tv.data.MediaItem
import com.kino.tv.data.UserDataRepository
import kotlinx.coroutines.delay

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HeroBanner(
    items: List<MediaItem> = emptyList(),
    modifier: Modifier = Modifier,
    playButtonFocusRequester: FocusRequester = remember { FocusRequester() },
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onPlayClick: (MediaItem) -> Unit = {},
    onBannerFocused: () -> Unit = {}
) {
    val fallbackItem = remember {
        MediaItem(
            id = 119051L,
            title = "WEDNESDAY",
            overview = "Smart, sarcastic and a little dead inside, Wednesday Addams investigates a murder spree while making new friends — and foes — at Nevermore Academy.",
            posterPath = "/9PFonBhy4cQy7Jz20NpMygczOkv.jpg",
            backdropPath = "/iHSwvRVsRyxpX7FE7GbviaDvgGZ.jpg",
            rating = "TV-14",
            genres = listOf("Show", "Fantasy", "Comedy"),
            year = "2022",
            durationOrSeasons = "1 Season",
            isMovie = false
        )
    }

    val activeItems = remember(items) {
        val released = items.filter { it.isReleased() }
        when {
            released.isNotEmpty() -> released.take(8)
            items.isNotEmpty() -> items.take(8)
            else -> listOf(fallbackItem)
        }
    }
    var currentIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeItems) {
        currentIndex = 0
        if (activeItems.size > 1) {
            while (true) {
                delay(6000)
                currentIndex = (currentIndex + 1) % activeItems.size
            }
        }
    }

    val currentItem = activeItems.getOrElse(currentIndex) { fallbackItem }
    val isCurrentReleased = currentItem.isReleased()

    val bringIntoViewResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect {
                return Rect(0f, 0f, localRect.right.coerceAtLeast(100f), localRect.bottom.coerceAtLeast(100f))
            }
            override suspend fun bringChildIntoView(localRect: () -> Rect?) {}
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(350.dp)
            .bringIntoViewResponder(bringIntoViewResponder)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF141414))
    ) {
        AnimatedContent(
            targetState = currentItem,
            transitionSpec = {
                fadeIn(animationSpec = tween(600)) togetherWith fadeOut(animationSpec = tween(500))
            },
            label = "HeroBackdropTransition",
            modifier = Modifier.fillMaxSize()
        ) { targetItem ->
            AsyncImage(
                model = targetItem.fullBackdropUrl ?: targetItem.fullPosterUrl,
                contentDescription = targetItem.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.95f),
                            Color.Black.copy(alpha = 0.70f),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = 900f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.40f),
                            Color.Black.copy(alpha = 0.85f)
                        ),
                        startY = 0f,
                        endY = 700f
                    )
                )
        )

        val context = LocalContext.current
        val userDataRepo = remember { UserDataRepository.getInstance(context) }
        val isInWatchlist = remember(currentItem.id, userDataRepo.watchlist.value) {
            userDataRepo.isInWatchlist(currentItem.id)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(36.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = currentItem.title,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 38.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = currentItem.year,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(text = "•", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp)
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = currentItem.rating,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(text = "•", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp)
                Text(
                    text = currentItem.durationOrSeasons,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = currentItem.overview,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.55f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                var isPlayFocused by remember { mutableStateOf(false) }

                val playBg by animateColorAsState(
                    targetValue = if (isPlayFocused) Color.White else Color(0x33FFFFFF),
                    label = "HeroPlayBg"
                )
                val playFg by animateColorAsState(
                    targetValue = if (isPlayFocused) Color.Black else Color.White,
                    label = "HeroPlayFg"
                )

                Box(
                    modifier = Modifier
                        .focusRequester(playButtonFocusRequester)
                        .focusProperties {
                            up = upFocusRequester ?: FocusRequester.Default
                            down = downFocusRequester ?: FocusRequester.Default
                        }
                        .onFocusChanged { state ->
                            isPlayFocused = state.isFocused
                            if (state.isFocused) {
                                onBannerFocused()
                            }
                        }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionUp -> {
                                        if (upFocusRequester != null) {
                                            try {
                                                upFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        } else false
                                    }
                                    Key.DirectionDown -> {
                                        if (downFocusRequester != null) {
                                            try {
                                                downFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        } else false
                                    }
                                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                        if (isCurrentReleased) {
                                            onPlayClick(currentItem)
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .focusable()
                        .scale(if (isPlayFocused) 1.08f else 1.0f)
                        .background(playBg, RoundedCornerShape(20.dp))
                        .border(
                            width = if (isPlayFocused) 2.dp else 1.dp,
                            color = if (isPlayFocused) Color.White else Color(0x33FFFFFF),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            if (isCurrentReleased) {
                                onPlayClick(currentItem)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCurrentReleased) Icons.Default.PlayArrow else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = playFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCurrentReleased) "Watch Now" else "Not Released Yet",
                            color = playFg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                var isWatchlistFocused by remember { mutableStateOf(false) }
                val wlBg by animateColorAsState(
                    targetValue = if (isWatchlistFocused) Color.White else Color(0x33FFFFFF),
                    label = "HeroWlBg"
                )
                val wlFg by animateColorAsState(
                    targetValue = if (isWatchlistFocused) Color.Black else Color.White,
                    label = "HeroWlFg"
                )

                Box(
                    modifier = Modifier
                        .focusProperties {
                            up = upFocusRequester ?: FocusRequester.Default
                            down = downFocusRequester ?: FocusRequester.Default
                        }
                        .onFocusChanged { state ->
                            isWatchlistFocused = state.isFocused
                            if (state.isFocused) {
                                onBannerFocused()
                            }
                        }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionUp -> {
                                        if (upFocusRequester != null) {
                                            try {
                                                upFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        } else false
                                    }
                                    Key.DirectionDown -> {
                                        if (downFocusRequester != null) {
                                            try {
                                                downFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        } else false
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .focusable()
                        .scale(if (isWatchlistFocused) 1.10f else 1.0f)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(wlBg)
                        .border(
                            width = if (isWatchlistFocused) 2.dp else 1.dp,
                            color = if (isWatchlistFocused) Color.White else Color(0x33FFFFFF),
                            shape = CircleShape
                        )
                        .clickable {
                            userDataRepo.toggleWatchlist(currentItem)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = "Watchlist",
                        tint = wlFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

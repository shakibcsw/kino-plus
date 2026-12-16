@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.kino.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.kino.tv.data.MediaItem
import com.kino.tv.data.TmdbRepository

@Composable
fun SpotlightMediaCard(
    mediaItem: MediaItem,
    modifier: Modifier = Modifier,
    isNavigatingForward: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onNavigateRight: () -> Unit = {},
    onNavigateLeft: () -> Unit = {},
    onNavigateUp: (() -> Unit)? = null,
    onNavigateDown: (() -> Unit)? = null,
    onCardFocused: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }

    val repository = remember { TmdbRepository() }
    var fetchedLogoUrl by remember(mediaItem.id) { mutableStateOf(mediaItem.fullLogoUrl) }
    var fetchedBackdropUrl by remember(mediaItem.id) { mutableStateOf(mediaItem.fullBackdropUrl) }
    var fetchedPosterUrl by remember(mediaItem.id) { mutableStateOf(mediaItem.fullPosterUrl) }

    LaunchedEffect(mediaItem.id) {
        if (fetchedLogoUrl == null) {
            val logoPath = repository.getLogo(mediaItem.id, mediaItem.isMovie)
            if (logoPath != null) {
                fetchedLogoUrl = if (logoPath.startsWith("http")) logoPath else "https://image.tmdb.org/t/p/w300$logoPath"
            }
        }
        if (fetchedBackdropUrl == null && fetchedPosterUrl == null && mediaItem.id > 0) {
            val details = repository.getMediaDetails(mediaItem.id, mediaItem.isMovie)
            if (details != null) {
                fetchedBackdropUrl = details.fullBackdropUrl
                fetchedPosterUrl = details.fullPosterUrl
            }
        }
    }

    Column(
        modifier = modifier
            .width(370.dp)
            .height(324.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .focusRequester(focusRequester)
                .focusProperties {
                    up = onNavigateUp?.let { FocusRequester.Cancel } ?: FocusRequester.Default
                    down = onNavigateDown?.let { FocusRequester.Cancel } ?: FocusRequester.Default
                }
                .onFocusChanged { state ->
                    isFocused = state.isFocused
                    if (state.isFocused) {
                        onCardFocused()
                    }
                }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionRight -> {
                                onNavigateRight()
                                true
                            }
                            Key.DirectionLeft -> {
                                onNavigateLeft()
                                true
                            }
                            Key.DirectionUp -> {
                                if (onNavigateUp != null) {
                                    onNavigateUp.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionDown -> {
                                if (onNavigateDown != null) {
                                    onNavigateDown.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                onClick()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .focusable()
                .scale(if (isFocused) 1.03f else 1.0f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1A1A))
                .border(
                    width = if (isFocused) 2.5.dp else 0.dp,
                    color = if (isFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { onClick() }
        ) {
            AnimatedContent(
                targetState = mediaItem,
                transitionSpec = {
                    if (isNavigatingForward) {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> width / 3 } + fadeIn(animationSpec = tween(250)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> -width / 3 } + fadeOut(animationSpec = tween(200)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> -width / 3 } + fadeIn(animationSpec = tween(250)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { width -> width / 3 } + fadeOut(animationSpec = tween(200)))
                    }
                },
                label = "SpotlightBackdropTransition",
                modifier = Modifier.fillMaxSize()
            ) { targetItem ->
                val bgUrl = fetchedBackdropUrl ?: targetItem.fullBackdropUrl ?: fetchedPosterUrl ?: targetItem.fullPosterUrl
                AsyncImage(
                    model = bgUrl,
                    contentDescription = targetItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.5f),
                                Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                if (fetchedLogoUrl != null) {
                    AsyncImage(
                        model = fetchedLogoUrl,
                        contentDescription = mediaItem.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(180.dp)
                            .height(60.dp)
                    )
                } else {
                    Text(
                        text = mediaItem.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = mediaItem.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mediaItem.year.ifEmpty { "2024" },
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
            Text(
                text = " • ",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 12.sp
            )
            Text(
                text = mediaItem.durationOrSeasons,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }

        if (mediaItem.overview.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = mediaItem.overview,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactPosterCard(
    mediaItem: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateUp: (() -> Unit)? = null,
    onNavigateDown: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(135.dp)
            .height(290.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .focusProperties {
                    up = onNavigateUp?.let { FocusRequester.Cancel } ?: FocusRequester.Default
                    down = onNavigateDown?.let { FocusRequester.Cancel } ?: FocusRequester.Default
                }
                .onFocusChanged { isFocused = it.isFocused }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionUp -> {
                                if (onNavigateUp != null) {
                                    onNavigateUp.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionDown -> {
                                if (onNavigateDown != null) {
                                    onNavigateDown.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .focusable()
                .scale(if (isFocused) 1.05f else 1.0f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F1F1F))
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable { onClick() }
        ) {
            val posterUrl = mediaItem.fullPosterUrl ?: mediaItem.fullBackdropUrl
            AsyncImage(
                model = posterUrl,
                contentDescription = mediaItem.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = mediaItem.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = mediaItem.year.ifEmpty { "2024" },
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp
        )
    }
}

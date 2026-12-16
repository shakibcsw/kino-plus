package com.kino.tv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.kino.tv.ui.theme.RubikMarkerHatchFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun HeaderMenu(
    modifier: Modifier = Modifier,
    selectedCategory: String = "Home",
    searchFocusRequester: FocusRequester = remember { FocusRequester() },
    homeFocusRequester: FocusRequester = remember { FocusRequester() },
    moviesFocusRequester: FocusRequester = remember { FocusRequester() },
    tvShowsFocusRequester: FocusRequester = remember { FocusRequester() },
    watchlistFocusRequester: FocusRequester = remember { FocusRequester() },
    downFocusRequester: FocusRequester? = null,
    onCategorySelected: (String) -> Unit = {},
    onFocusChange: (Boolean) -> Unit = {}
) {
    val navItems = listOf("Search", "Home", "Movies", "TV Shows", "Watchlist")
    var hasFocus by remember { mutableStateOf(false) }
    val selectedFocusRequester = when {
        selectedCategory.equals("Search", ignoreCase = true) -> searchFocusRequester
        selectedCategory.equals("Movies", ignoreCase = true) -> moviesFocusRequester
        selectedCategory.equals("TV Shows", ignoreCase = true) -> tvShowsFocusRequester
        selectedCategory.equals("Watchlist", ignoreCase = true) -> watchlistFocusRequester
        else -> homeFocusRequester
    }

    var currentTimeText by remember {
        mutableStateOf(SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
        while (true) {
            currentTimeText = formatter.format(Date())
            delay(15_000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .onFocusChanged { 
                hasFocus = it.hasFocus
                onFocusChange(it.hasFocus)
            }
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.95f),
                        Color.Black.copy(alpha = 0.60f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .focusProperties {
                        enter = { selectedFocusRequester }
                    }
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            navItems.forEach { item ->
                val isSelected = item.equals(selectedCategory, ignoreCase = true)
                var isItemFocused by remember { mutableStateOf(false) }

                val itemFocusRequester = when (item) {
                    "Search" -> searchFocusRequester
                    "Home" -> homeFocusRequester
                    "Movies" -> moviesFocusRequester
                    "TV Shows" -> tvShowsFocusRequester
                    "Watchlist" -> watchlistFocusRequester
                    else -> remember { FocusRequester() }
                }

                val isSearchItem = item == "Search"

                val backgroundColor by animateColorAsState(
                    targetValue = when {
                        isItemFocused -> Color.White
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    },
                    label = "HeaderNavBg"
                )

                val contentColor by animateColorAsState(
                    targetValue = when {
                        isItemFocused -> Color.Black
                        isSelected -> Color.White
                        else -> Color.White.copy(alpha = 0.7f)
                    },
                    label = "HeaderNavText"
                )

                Box(
                    modifier = Modifier
                        .focusRequester(itemFocusRequester)
                        .focusProperties {
                            down = downFocusRequester ?: FocusRequester.Default
                        }
                        .onFocusChanged { focusState ->
                            isItemFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                onCategorySelected(item)
                            }
                        }
                        .focusable()
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                        onCategorySelected(item)
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        val target = downFocusRequester
                                        if (target != null) {
                                            if (target == FocusRequester.Cancel) {
                                                true
                                            } else {
                                                try {
                                                    target.requestFocus()
                                                    true
                                                } catch (_: Exception) {
                                                    false
                                                }
                                            }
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
                        .clickable { onCategorySelected(item) }
                        .then(
                            if (isSearchItem) {
                                Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(backgroundColor)
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(backgroundColor)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSearchItem) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = item,
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected || isItemFocused) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = currentTimeText,
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFF2545B))) {
                            append("K")
                        }
                        withStyle(SpanStyle(color = Color.White)) {
                            append("ino ")
                        }
                        withStyle(SpanStyle(color = Color(0xFFF2545B))) {
                            append("TV")
                        }
                    },
                    fontFamily = RubikMarkerHatchFontFamily,
                    fontSize = 22.sp,
                    letterSpacing = (-0.5).sp
                )
            }
        }
    }
}

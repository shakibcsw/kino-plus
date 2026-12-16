package com.kino.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.kino.tv.ui.theme.RubikMarkerHatchFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class IntroBrandChar(
    val char: String,
    val isCoral: Boolean,
    val isPlus: Boolean = false
)

private val BRAND_CHARS = listOf(
    IntroBrandChar("k", isCoral = true),
    IntroBrandChar("i", isCoral = false),
    IntroBrandChar("n", isCoral = false),
    IntroBrandChar("o", isCoral = false),
    IntroBrandChar("+", isCoral = true, isPlus = true)
)

private val OvershootEasing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)
private val FadeOutEasing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun IntroAnimation(
    onComplete: () -> Unit,
    durationMs: Long = 2000L,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val introFocusRequester = remember { FocusRequester() }
    var isDismissing by remember { mutableStateOf(false) }

    val containerAlpha = remember { Animatable(1f) }
    val charAlphas = remember { BRAND_CHARS.map { Animatable(0f) } }
    val charOffsetsY = remember { BRAND_CHARS.map { Animatable(35f) } }
    val charScales = remember { BRAND_CHARS.map { Animatable(0.4f) } }

    fun dismissNow() {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            containerAlpha.animateTo(0f, animationSpec = tween(300, easing = FadeOutEasing))
            onComplete()
        }
    }

    LaunchedEffect(Unit) {
        try {
            introFocusRequester.requestFocus()
        } catch (_: Exception) {}

        delay(60L)

        BRAND_CHARS.forEachIndexed { index, _ ->
            launch {
                delay(index * 110L)
                launch {
                    charAlphas[index].animateTo(1f, animationSpec = tween(450, easing = FadeOutEasing))
                }
                launch {
                    charOffsetsY[index].animateTo(0f, animationSpec = tween(450, easing = OvershootEasing))
                }
                launch {
                    charScales[index].animateTo(1f, animationSpec = tween(450, easing = OvershootEasing))
                }
            }
        }

        val fadeOutDelay = (durationMs - 400L).coerceAtLeast(800L)
        delay(fadeOutDelay)
        if (!isDismissing) {
            isDismissing = true
            containerAlpha.animateTo(0f, animationSpec = tween(400, easing = FadeOutEasing))
            onComplete()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(100f)
            .alpha(containerAlpha.value)
            .background(Color(0xFF0E1013))
            .focusRequester(introFocusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter ||
                        event.key == Key.Spacebar ||
                        event.key == Key.Escape ||
                        event.key == Key.Back)
                ) {
                    dismissNow()
                    true
                } else {
                    true
                }
            }
            .clickable { dismissNow() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BRAND_CHARS.forEachIndexed { index, item ->
                val color = if (item.isCoral) Color(0xFFF2545B) else Color.White
                val fontSize = if (item.isPlus) 76.sp else 98.sp
                Text(
                    text = item.char,
                    style = TextStyle(
                        color = color,
                        fontFamily = RubikMarkerHatchFontFamily,
                        fontSize = fontSize,
                        letterSpacing = (-2).sp,
                        shadow = Shadow(
                            color = Color(0x59F2545B),
                            offset = Offset(0f, 6f),
                            blurRadius = 24f
                        )
                    ),
                    modifier = Modifier
                        .alignByBaseline()
                        .padding(start = if (item.isPlus) 6.dp else 0.dp)
                        .offset(y = charOffsetsY[index].value.dp)
                        .scale(charScales[index].value)
                        .alpha(charAlphas[index].value)
                )
            }
        }
    }
}

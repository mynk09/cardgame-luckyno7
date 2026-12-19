package com.gzone.luckyno7

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun LaunchScreen(onFinished: () -> Unit) {
    val timeline = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        timeline.animateTo(1f, tween(1600, easing = LinearEasing))
        onFinished()
    }
    val wine = colorResource(R.color.launch_wine)
    val gold = Color(0xFFFFD58C)
    // The table renders underneath. Block taps until the transition finishes.
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = ((1f - timeline.value) / .16f).coerceIn(0f, 1f) }
            .background(wine)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 480.dp
        val lift = if (compact) 56.dp else 80.dp
        fun entrance(): Float {
            val t = (timeline.value / .28f).coerceAtMost(1f)
            return 1f - (1f - t) * (1f - t)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = entrance() }
            .background(Brush.radialGradient(listOf(Color(0xFF811B3D), wine))))
        Image(
            painterResource(R.drawable.ic_launcher_foreground), null,
            Modifier.size(288.dp).graphicsLayer {
                val t = entrance()
                translationY = -lift.toPx() * t
                scaleX = 1f - (if (compact) .30f else .04f) * t
                scaleY = scaleX
            }
        )
        Column(
            Modifier.offset(y = if (compact) 56.dp else 78.dp).graphicsLayer {
                alpha = ((timeline.value - .10f) / .22f).coerceIn(0f, 1f)
                translationY = (1f - alpha) * 20.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.app_name), color = gold, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = if (compact) 36.sp else 52.sp)
            Spacer(Modifier.height(if (compact) 12.dp else 28.dp))
            Canvas(Modifier.width(176.dp).height(4.dp)) {
                val fraction = ((timeline.value - .12f) / .68f).coerceIn(0f, 1f)
                val start = Offset(0f, center.y)
                val end = Offset(size.width, center.y)
                drawLine(gold.copy(alpha = .2f), start, end, size.height, StrokeCap.Round)
                drawLine(gold, start, end.copy(x = size.width * fraction), size.height, StrokeCap.Round)
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.loading_game), color = Color(0xFFFFE4D8), fontSize = 15.sp)
        }
    }
}

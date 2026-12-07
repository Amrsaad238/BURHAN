package com.burhan.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object BurhanSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 16.dp
    val Lg = 24.dp
    val Xl = 32.dp
}

object BurhanDimens {
    val ButtonHeight = 60.dp
    val MinTouch = 56.dp
    val TopBarHeight = 64.dp
}

val BurhanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Transition durations used everywhere so motion feels consistent. */
object BurhanMotion {
    const val Short = 200
    const val Medium = 350
    const val Long = 700
    const val SplashMillis = 1200L
}

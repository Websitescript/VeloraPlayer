package com.velora.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp

/** Flat, calm theme: solid surfaces, one accent colour (default = the blue used by MX-style players). */
@Composable
fun VeloraTheme(mode: Int, accent: Int, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val a = Color(accent)
    val onA = if (a.luminance() > 0.55f) Color(0xFF101114) else Color.White
    val scheme = if (dark) darkColorScheme(
        primary = a, onPrimary = onA,
        background = Color(0xFF0E0F12), onBackground = Color(0xFFF1F2F4),
        surface = Color(0xFF16181C), onSurface = Color(0xFFF1F2F4),
        surfaceVariant = Color(0xFF1F2227), onSurfaceVariant = Color(0xFF9AA0AA),
        outline = Color(0xFF2A2D33),
    ) else lightColorScheme(
        primary = a, onPrimary = onA,
        background = Color(0xFFF5F6F8), onBackground = Color(0xFF15171A),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF15171A),
        surfaceVariant = Color(0xFFE9EBEF), onSurfaceVariant = Color(0xFF626873),
        outline = Color(0xFFD9DCE2),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

fun parseHex(s: String): Int? {
    var t = s.trim().removePrefix("#")
    if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
    if (t.length != 6) return null
    val v = t.toLongOrNull(16) ?: return null
    return (0xFF000000L or v).toInt()
}

fun hexOf(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

/** Click with a springy press-down scale. */
fun Modifier.pressClick(scaleTo: Float = 0.94f, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scaleTo else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** The Velora mark: rounded square in the accent colour with a play triangle. */
@Composable
fun VeloraMark(size: Dp, tint: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    val on = if (tint.luminance() > 0.55f) Color(0xFF101114) else Color.White
    Box(modifier.size(size)) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            drawRoundRect(tint, Offset.Zero, Size(w, w), CornerRadius(w * 0.28f))
            val p = Path().apply {
                moveTo(w * 0.40f, w * 0.31f)
                lineTo(w * 0.40f, w * 0.69f)
                lineTo(w * 0.72f, w * 0.50f)
                close()
            }
            drawPath(p, on)
            drawPath(p, on, style = Stroke(width = w * 0.07f, join = StrokeJoin.Round))
        }
    }
}

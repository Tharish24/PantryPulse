package com.example.pantrypulse

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import com.example.pantrypulse.ui.theme.LocalVisualTheme
import com.example.pantrypulse.ui.theme.VisualTheme
import kotlin.math.*

private fun tint(color: Color, amount: Float) = color.copy(alpha = color.alpha * amount)
private fun point(center: Offset, radius: Float, angle: Float) =
    center + Offset(cos(angle) * radius, sin(angle) * radius)

@Composable
private fun motionPhase(label: String): State<Float> =
    rememberInfiniteTransition(label = label).animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = label
    )

/** Original leaf silhouette with a heartbeat vein, shared by the app's animated branding. */
private fun DrawScope.brand(center: Offset, radius: Float, accent: Color, ink: Color) {
    val unit = radius / 25f
    withTransform({
        translate(center.x - 54f * unit, center.y - 54f * unit)
        scale(unit, unit, Offset.Zero)
    }) {
        val leaf = Path().apply {
            moveTo(35f, 67f)
            cubicTo(27f, 43f, 43f, 28f, 76f, 31f)
            cubicTo(80f, 58f, 67f, 77f, 44f, 72f)
            lineTo(34f, 80f); lineTo(37f, 69f); close()
        }
        drawPath(leaf, accent)
        val vein = Path().apply {
            moveTo(35f, 56f); lineTo(44f, 56f); lineTo(50f, 45f)
            lineTo(57f, 65f); lineTo(63f, 53f); lineTo(75f, 53f)
        }
        drawPath(vein, ink, style = Stroke(3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.background
    Canvas(modifier) { brand(center, size.minDimension * .48f, accent, ink) }
}

private fun DrawScope.leaf(at: Offset, radius: Float, angle: Float, color: Color) {
    withTransform({ rotate(angle, at) }) {
        val path = Path().apply {
            moveTo(at.x, at.y + radius)
            cubicTo(at.x - radius, at.y, at.x - radius * .8f, at.y - radius, at.x + radius * .6f, at.y - radius)
            cubicTo(at.x + radius, at.y, at.x + radius * .4f, at.y + radius * .8f, at.x, at.y + radius)
            close()
        }
        drawPath(path, color)
        drawLine(tint(color, .7f), at + Offset(0f, radius), at + Offset(radius * .3f, -radius * .6f),
            strokeWidth = (radius * .08f).coerceAtLeast(1f))
    }
}

/** Five distinct vector scenes; all motion state is read in the draw phase. */
private fun DrawScope.scene(
    style: VisualTheme, phase: Float, origin: Offset, radius: Float,
    accent: Color, secondary: Color
) {
    val turn = phase * 2f * PI.toFloat()
    when (style) {
        VisualTheme.PULSE -> {
            repeat(3) { i ->
                val progress = (phase * 3f + i / 3f) % 1f
                drawCircle(tint(accent, (1f - progress) * .65f), radius * (.25f + progress * .75f),
                    origin, style = Stroke((radius * .008f).coerceAtLeast(1f)))
            }
            repeat(8) { i ->
                val at = point(origin, radius * .86f, turn + i * PI.toFloat() / 4)
                drawCircle(if (i % 2 == 0) accent else secondary, radius * .025f, at)
            }
        }
        VisualTheme.GARDEN -> {
            drawArc(tint(accent, .35f), 25f, 280f, false,
                origin - Offset(radius * .85f, radius * .85f), Size(radius * 1.7f, radius * 1.7f),
                style = Stroke(radius * .012f))
            repeat(10) { i ->
                val angle = i * PI.toFloat() / 5 + sin(turn) * .12f
                val at = point(origin, radius * (.78f + sin(turn + i) * .09f), angle) +
                    Offset(0f, sin(turn + i * .7f) * radius * .06f)
                if (i % 4 == 0) {
                    drawCircle(tint(secondary, .75f), radius * .075f, at)
                    leaf(at - Offset(0f, radius * .07f), radius * .045f, i * 35f, accent)
                } else {
                    leaf(at, radius * (.07f + i % 3 * .015f), angle * 180f / PI.toFloat() + phase * 25f,
                        if (i % 3 == 0) secondary else accent)
                }
            }
        }
        VisualTheme.CITRUS -> {
            repeat(8) { i ->
                drawArc(tint(if (i % 3 == 0) secondary else accent, .55f),
                    phase * 90f + i * 45f, 35f, true,
                    origin - Offset(radius * .7f, radius * .7f), Size(radius * 1.4f, radius * 1.4f))
            }
            drawCircle(tint(accent, .8f), radius * .78f, origin, style = Stroke(radius * .035f))
            repeat(6) { i ->
                val at = point(origin, radius * (1f + sin(turn + i) * .05f), -turn + i * PI.toFloat() / 3)
                drawCircle(if (i % 2 == 0) accent else secondary, radius * .035f, at)
            }
        }
        VisualTheme.AURORA -> {
            repeat(5) { i ->
                val y = origin.y + (i - 2) * radius * .19f
                val wave = sin(turn + i * .65f) * radius * .35f
                val path = Path().apply {
                    moveTo(origin.x - radius * 1.2f, y)
                    cubicTo(origin.x - radius * .45f, y - radius * .6f + wave,
                        origin.x + radius * .3f, y + radius * .7f - wave,
                        origin.x + radius * 1.2f, y - radius * .12f)
                }
                drawPath(path, Brush.linearGradient(listOf(tint(accent, .6f), secondary, tint(accent, .2f)),
                    origin - Offset(radius, 0f), origin + Offset(radius, 0f)),
                    style = Stroke(radius * (.035f + i * .012f), cap = StrokeCap.Round))
            }
        }
        VisualTheme.COSMIC -> {
            repeat(2) { i ->
                rotate(phase * 90f + i * 65f, origin) {
                    drawOval(tint(accent, .55f), origin - Offset(radius, radius * .48f),
                        Size(radius * 2, radius * .96f), style = Stroke(radius * .01f))
                }
            }
            var previous: Offset? = null
            repeat(14) { i ->
                val at = point(origin, radius * (.4f + (i % 5) * .13f), i * 2.39996f + turn * .15f)
                val sparkle = .55f + .45f * sin(turn * 2 + i)
                drawCircle(tint(if (i % 3 == 0) secondary else accent, sparkle), radius * (.012f + i % 3 * .004f), at)
                if (i % 3 != 0) previous?.let {
                    drawLine(tint(secondary, .25f), it, at, radius * .004f)
                }
                if (i % 4 == 0) {
                    drawLine(tint(accent, sparkle), at - Offset(radius * .035f, 0f),
                        at + Offset(radius * .035f, 0f), radius * .006f)
                    drawLine(tint(accent, sparkle), at - Offset(0f, radius * .035f),
                        at + Offset(0f, radius * .035f), radius * .006f)
                }
                previous = at
            }
            drawCircle(secondary, radius * .055f, point(origin, radius, turn))
        }
    }
}

@Composable
fun ThemeBackdrop(style: VisualTheme) {
    val phase = motionPhase("ambient scene")
    val accent = MaterialTheme.colorScheme.primary.copy(alpha = .11f)
    val secondary = MaterialTheme.colorScheme.secondary.copy(alpha = .12f)
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.width * .62f
        scene(style, phase.value, Offset(size.width * .95f, size.height * .14f), radius, accent, secondary)
        scene(style, (phase.value + .4f) % 1f, Offset(size.width * .04f, size.height * .89f),
            radius * .9f, tint(secondary, .65f), tint(accent, .65f))
    }
}

@Composable
fun MotionEmblem(modifier: Modifier = Modifier) {
    val style = LocalVisualTheme.current
    val phase = motionPhase("brand motion")
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val container = MaterialTheme.colorScheme.primaryContainer
    val ink = MaterialTheme.colorScheme.background
    Canvas(modifier) {
        val radius = size.minDimension * .43f
        drawCircle(Brush.radialGradient(listOf(tint(accent, .16f), Color.Transparent), center, radius), radius)
        scene(style, phase.value, center, radius * .9f, tint(accent, .6f), tint(secondary, .6f))
        drawCircle(container, radius * .58f)
        drawCircle(tint(accent, .3f), radius * .58f, style = Stroke(1.dp.toPx()))
        brand(center, radius * .43f * (1f + .025f * sin(phase.value * 6f * PI.toFloat())), accent, ink)
    }
}

@Composable
fun ThemePreview(style: VisualTheme, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = style.colors(dark = true)
    val phase = if (selected) motionPhase("selected theme preview") else remember { mutableFloatStateOf(.17f) }
    Canvas(modifier.clip(RoundedCornerShape(16.dp)).background(colors.background)) {
        val r = size.minDimension * .43f
        scene(style, phase.value, center, r, colors.primary.copy(alpha = .7f), colors.secondary.copy(alpha = .7f))
        drawCircle(colors.primaryContainer, r * .5f)
        brand(center, r * .36f, colors.primary, colors.background)
    }
}

package com.ankan.nofaptracker.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sin

private class TreeColors(
    val trunk: Color, val leafA: Color, val leafB: Color,
    val blossom: Color, val fruit: Color
)

/** How many branch levels the tree has for a given streak. -1 means only a seed. */
fun treeDepth(days: Int): Int = when {
    days <= 0 -> -1
    days < 3 -> 0
    days < 7 -> 1
    days < 14 -> 2
    days < 30 -> 3
    days < 60 -> 4
    days < 90 -> 5
    else -> 6
}

/**
 * A tree that grows with every clean day. It sways in the wind, its leaves breathe,
 * leaves fall from it, and from 30 days it blossoms and from 90 days it bears fruit.
 */
@Composable
fun GrowingTree(days: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalSage.current
    val animated = LocalAnimations.current
    val depth = treeDepth(days)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(depth, animated) {
        if (!animated) {
            grow.snapTo(1f)
        } else {
            if (grow.value > 0.99f) grow.snapTo(0.55f)
            grow.animateTo(1f, tween(1700, easing = FastOutSlowInEasing))
        }
    }
    val infinite = rememberInfiniteTransition(label = "tree")
    val windAnim by infinite.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wind"
    )
    val breathAnim by infinite.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath"
    )
    val fallAnim by infinite.animateFloat(
        0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "fall"
    )

    val colors = TreeColors(
        trunk = if (extras.isDark) Color(0xFF9C7A58) else Color(0xFF7A5A3C),
        leafA = cs.primary,
        leafB = lerp(cs.primary, Color.White, if (extras.isDark) 0.18f else 0.28f),
        blossom = extras.coral,
        fruit = extras.gold
    )
    val ground = cs.surfaceVariant
    val glow = cs.primary

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val wind = if (animated) windAnim else 0f
        val breath = if (animated) breathAnim else 0f
        val cx = w / 2f
        val baseY = h * 0.92f

        drawOval(ground, Offset(cx - w * 0.38f, baseY - w * 0.03f), Size(w * 0.76f, w * 0.08f))

        if (depth < 0) {
            drawCircle(
                glow.copy(alpha = 0.28f * (1f - breath)),
                radius = w * (0.06f + 0.10f * breath), center = Offset(cx, baseY - w * 0.02f)
            )
            rotate(-18f, Offset(cx, baseY - w * 0.02f)) {
                drawOval(colors.trunk, Offset(cx - w * 0.055f, baseY - w * 0.05f), Size(w * 0.11f, w * 0.065f))
            }
            return@Canvas
        }

        // Soft light behind the crown.
        val frac = 0.30f + 0.07f * depth
        drawCircle(
            Brush.radialGradient(
                listOf(glow.copy(alpha = 0.16f + 0.05f * breath), Color.Transparent),
                center = Offset(cx, baseY - frac * h * 0.75f), radius = w * 0.62f
            ),
            radius = w * 0.62f, center = Offset(cx, baseY - frac * h * 0.75f)
        )

        scale(grow.value, grow.value, Offset(cx, baseY)) {
            var sum = 0f
            var l = 1f
            for (k in 0..depth) { sum += l; l *= 0.76f }
            val trunkLen = frac * h / (sum * 0.93f)
            val trunkW = (h * 0.05f * (0.55f + 0.45f * depth / 6f)).coerceAtLeast(5f)
            drawLine(colors.trunk, Offset(cx - trunkW * 0.9f, baseY), Offset(cx, baseY - trunkW), trunkW * 0.7f, StrokeCap.Round)
            drawLine(colors.trunk, Offset(cx + trunkW * 0.9f, baseY), Offset(cx, baseY - trunkW), trunkW * 0.7f, StrokeCap.Round)
            branch(cx, baseY, 0f, trunkLen, trunkW, 0, depth, 0, wind, 1f + 0.07f * breath, days, w, colors)
        }

        // Grass blades.
        for (i in 0..10) {
            val gx = cx + (i - 5) * w * 0.058f
            val gh = w * (0.035f + ((i * 7) % 5) * 0.009f)
            drawLine(
                colors.leafA.copy(alpha = 0.65f), Offset(gx, baseY + w * 0.01f),
                Offset(gx + wind * w * 0.014f, baseY + w * 0.01f - gh), w * 0.009f, StrokeCap.Round
            )
        }

        // Falling leaves.
        if (days >= 3 && animated) {
            val top = baseY - frac * h
            for (i in 0 until 5) {
                val t = (fallAnim + i / 5f) % 1f
                val lx = cx + (((i * 53) % 9) - 4) * w * 0.05f + sin((t * 2f * PI + i).toFloat()) * w * 0.05f
                val ly = top + t * (baseY - top)
                val a = (1f - t * t * t).coerceIn(0f, 1f)
                rotate(t * 300f + i * 40f, Offset(lx, ly)) {
                    drawOval(colors.leafB.copy(alpha = a), Offset(lx - w * 0.018f, ly - w * 0.009f), Size(w * 0.036f, w * 0.018f))
                }
            }
        }
    }
}

private fun DrawScope.branch(
    x: Float, y: Float, ang: Float, len: Float, wid: Float,
    level: Int, maxLevel: Int, id: Int, wind: Float, pulse: Float, days: Int, w: Float, p: TreeColors
) {
    val a = ang + wind * 0.018f * (level + 1)
    val x2 = x + sin(a) * len
    val y2 = y - cos(a) * len
    drawLine(p.trunk, Offset(x, y), Offset(x2, y2), wid.coerceAtLeast(2f), StrokeCap.Round)
    if (level < maxLevel) {
        val jitter = ((id * 37) % 11 - 5) / 5f * 0.10f
        val spread = 0.40f + 0.02f * level
        branch(x2, y2, a - spread + jitter, len * 0.76f, wid * 0.68f, level + 1, maxLevel, id * 2 + 1, wind, pulse, days, w, p)
        branch(x2, y2, a + spread + jitter * 0.6f, len * 0.76f, wid * 0.68f, level + 1, maxLevel, id * 2 + 2, wind, pulse, days, w, p)
        if (level >= 2 && id % 2 == 0) {
            drawCircle(p.leafB.copy(alpha = 0.8f), w * 0.028f * pulse, Offset(x2, y2))
        }
    } else {
        val r = w * 0.052f * pulse
        drawCircle(p.leafB.copy(alpha = 0.88f), r, Offset(x2 - r * 0.5f, y2 + r * 0.2f))
        drawCircle(p.leafA.copy(alpha = 0.92f), r, Offset(x2 + r * 0.5f, y2 + r * 0.1f))
        drawCircle(p.leafA, r * 0.9f, Offset(x2, y2 - r * 0.5f))
        if (days >= 30 && id % 3 == 0) {
            drawCircle(p.blossom, r * 0.38f, Offset(x2 + r * 0.3f, y2 - r * 0.95f))
            drawCircle(Color.White.copy(alpha = 0.9f), r * 0.14f, Offset(x2 + r * 0.3f, y2 - r * 0.95f))
        }
        if (days >= 90 && id % 4 == 1) {
            drawCircle(p.fruit, r * 0.34f, Offset(x2 - r * 0.2f, y2 + r * 0.95f))
            drawCircle(Color.White.copy(alpha = 0.55f), r * 0.1f, Offset(x2 - r * 0.3f, y2 + r * 0.85f))
        }
    }
}

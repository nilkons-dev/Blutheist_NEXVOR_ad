package com.ankan.nofaptracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Column {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** Small uppercase caption used above card content. */
@Composable
fun Caps(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp, color = color, modifier = modifier
    )
}

@Composable
fun AppProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val f by animateFloatAsState(
        if (go) fraction.coerceIn(0f, 1f) else 0f,
        tween(1000, easing = FastOutSlowInEasing), label = "bar"
    )
    Box(
        modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier.fillMaxWidth(f).fillMaxHeight()
                .clip(RoundedCornerShape(50)).background(color)
        )
    }
}

/** Gentle breathing scale for the most important button. */
@Composable
fun Modifier.pulse(): Modifier {
    if (!LocalAnimations.current) return this
    val t = rememberInfiniteTransition(label = "pulse")
    val k by t.animateFloat(
        1f, 1.025f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "k"
    )
    return this.graphicsLayer { scaleX = k; scaleY = k }
}

/** Fade and slide in, staggered by index. Plays once when the item first appears. */
@Composable
fun Modifier.enter(index: Int): Modifier {
    val enabled = LocalAnimations.current
    val a = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enabled) {
            delay(index.coerceAtMost(12) * 55L)
            a.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 48f
    }
}

/** Clickable that squashes slightly while pressed. */
fun Modifier.pressClick(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.93f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "press"
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
}

enum class BtnKind { Primary, Secondary, Danger }

@Composable
fun PButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: BtnKind = BtnKind.Primary,
    enabled: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.93f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "btn"
    )
    val colors = when (kind) {
        BtnKind.Primary -> ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
        BtnKind.Secondary -> ButtonDefaults.buttonColors(containerColor = cs.surface, contentColor = cs.onSurface)
        BtnKind.Danger -> ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = cs.error)
    }
    val border = when (kind) {
        BtnKind.Primary -> null
        BtnKind.Secondary -> BorderStroke(1.dp, cs.surfaceVariant)
        BtnKind.Danger -> BorderStroke(1.dp, cs.error.copy(alpha = 0.55f))
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.graphicsLayer { scaleX = s; scaleY = s }.height(52.dp),
        shape = RoundedCornerShape(50),
        colors = colors,
        border = border,
        interactionSource = src,
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1) }
}

@Composable
fun SageChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) cs.primary else cs.surface, tween(250), label = "chipBg")
    val fg by animateColorAsState(if (selected) cs.onPrimary else cs.onSurface, tween(250), label = "chipFg")
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else cs.surfaceVariant, RoundedCornerShape(50))
            .pressClick(onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1) }
}

@Composable
fun SegControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(shape).background(cs.surface)
            .border(1.dp, cs.surfaceVariant, shape).padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(
            w * selected, spring(dampingRatio = 0.7f, stiffness = 300f), label = "seg"
        )
        Box(Modifier.offset(x = x).width(w).height(38.dp).clip(shape).background(cs.primary))
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, t ->
                val c by animateColorAsState(
                    if (i == selected) cs.onPrimary else cs.onSurfaceVariant, tween(250), label = "segText"
                )
                Box(
                    Modifier.weight(1f).height(38.dp).clip(shape).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) { Text(t, color = c, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1) }
            }
        }
    }
}

/** Counts up from 0 the first time it appears, and animates between later values. */
@Composable
fun rememberCount(value: Int): Int {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(value) { target = value }
    val v by animateIntAsState(target, tween(900, easing = FastOutSlowInEasing), label = "count")
    return v
}

private class Piece(
    val vx: Float, val vy: Float, val size: Float,
    val colorIdx: Int, val rot: Float, val spin: Float
)

/** Confetti burst. Plays each time [trigger] changes to a value above 0. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    val cs = MaterialTheme.colorScheme
    val ex = LocalSage.current
    val colors = listOf(cs.primary, ex.coral, ex.gold, Color.White)
    val pieces = remember(trigger) {
        val r = Random(trigger)
        List(80) {
            Piece(
                vx = (r.nextFloat() - 0.5f) * 1400f,
                vy = -(r.nextFloat() * 1500f + 500f),
                size = r.nextFloat() * 14f + 8f,
                colorIdx = r.nextInt(4),
                rot = r.nextFloat() * 360f,
                spin = (r.nextFloat() - 0.5f) * 720f
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1700, easing = LinearEasing))
        }
    }
    val p = progress.value
    if (p < 1f) {
        Canvas(modifier.fillMaxSize()) {
            val t = p * 1.7f
            pieces.forEach { pc ->
                val x = size.width / 2f + pc.vx * t
                val y = size.height * 0.6f + pc.vy * t + 1800f * t * t
                rotate(pc.rot + pc.spin * t, Offset(x, y)) {
                    drawRect(
                        color = colors[pc.colorIdx].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                        topLeft = Offset(x - pc.size / 2f, y - pc.size / 4f),
                        size = Size(pc.size, pc.size / 2f)
                    )
                }
            }
        }
    }
}

val ArrangementV12 = Arrangement.spacedBy(12.dp)

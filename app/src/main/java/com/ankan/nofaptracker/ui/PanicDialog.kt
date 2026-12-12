package com.ankan.nofaptracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankan.nofaptracker.HELPS
import com.ankan.nofaptracker.TRIGGERS
import kotlinx.coroutines.delay

/** Bottom sheet built on a Dialog: dim background, slides up, tap outside to close. */
@Composable
fun SheetDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
    val none = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = none, indication = null) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer { translationY = slide.value * 900f }
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(cs.surface)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrgeSheet(
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int) -> Unit,
    onQuick: () -> Unit,
    title: String = "Urge beaten. Log it?"
) {
    val cs = MaterialTheme.colorScheme
    var intensity by remember { mutableFloatStateOf(5f) }
    var trigger by remember { mutableIntStateOf(-1) }
    var help by remember { mutableIntStateOf(-1) }
    SheetDialog(onDismiss) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("Details help Insights find your patterns.", color = cs.onSurfaceVariant, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("How strong was it?", fontWeight = FontWeight.Bold)
            Text("${intensity.toInt()}/10", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = cs.primary)
        }
        Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 1f..10f, steps = 8)
        Text("What triggered it?", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TRIGGERS.forEachIndexed { i, t ->
                SageChip(t, trigger == i, { trigger = if (trigger == i) -1 else i })
            }
        }
        Text("What helped?", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HELPS.forEachIndexed { i, t ->
                SageChip(t, help == i, { help = if (help == i) -1 else i })
            }
        }
        PButton("Save  +1", { onSave(intensity.toInt(), trigger, help) }, Modifier.fillMaxWidth())
        PButton("Quick +1, skip details", onQuick, Modifier.fillMaxWidth(), BtnKind.Secondary)
    }
}

private val GROUND_STEPS = listOf(
    "5" to "things you can see", "4" to "things you can touch", "3" to "things you can hear",
    "2" to "things you can smell", "1" to "thing you can taste"
)

@Composable
fun PanicDialog(
    startTab: Int,
    why: String,
    days: Long,
    onUsed: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var tab by remember { mutableIntStateOf(startTab) }
    var grounded by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(120) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("Breathe in") }
    val orb = remember { Animatable(0.6f) }

    LaunchedEffect(Unit) { onUsed() }
    LaunchedEffect(tab) {
        if (tab != 0) return@LaunchedEffect
        while (true) {
            phase = "Breathe in"
            orb.animateTo(1.15f, tween(4000, easing = FastOutSlowInEasing))
            phase = "Hold"
            delay(4000)
            phase = "Breathe out"
            orb.animateTo(0.6f, tween(6000, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(running) {
        if (running) {
            while (left > 0) {
                delay(1000)
                left -= 1
            }
            running = false
            finished = true
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Column(
                Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SegControl(listOf("Breathe", "Ground", "Move", "My why"), tab, { tab = it })
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (tab) {
                        0 -> {
                            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.size(190.dp).graphicsLayer { scaleX = orb.value; scaleY = orb.value }
                                        .clip(CircleShape).background(cs.primary.copy(alpha = 0.25f))
                                )
                                Box(
                                    Modifier.size(160.dp).graphicsLayer { scaleX = orb.value; scaleY = orb.value }
                                        .clip(CircleShape).background(cs.primary.copy(alpha = 0.5f))
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(phase, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Four seconds in, four hold, six out. Urges usually fade within 10 to 20 minutes.",
                                color = cs.onSurfaceVariant, textAlign = TextAlign.Center
                            )
                        }
                        1 -> {
                            Text("5-4-3-2-1 grounding", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Tap each step as you do it.", color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(14.dp))
                            GROUND_STEPS.forEachIndexed { i, (n, label) ->
                                val ok = grounded > i
                                val bg by animateColorAsState(if (ok) cs.primary else cs.surfaceVariant, tween(300), label = "g")
                                AppCard(Modifier.padding(vertical = 4.dp).pressClick { if (grounded == i) grounded += 1 }) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Box(Modifier.size(34.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                                            Text(n, fontWeight = FontWeight.ExtraBold, color = if (ok) cs.onPrimary else cs.onSurface)
                                        }
                                        Text(label, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (grounded >= 5) {
                                Spacer(Modifier.height(10.dp))
                                Text("Well done. Notice how you feel now.", color = cs.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        2 -> {
                            Caps("Two-minute reset")
                            Spacer(Modifier.height(8.dp))
                            Text("%d:%02d".format(left / 60, left % 60), fontSize = 84.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (finished) "Reset complete. Strong work!" else "Pushups, squats or a brisk walk. Moving changes your state fast.",
                                color = if (finished) cs.primary else cs.onSurfaceVariant, textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            PButton(
                                when {
                                    finished -> "Go again"
                                    running -> "Pause"
                                    left < 120 -> "Resume"
                                    else -> "Start moving"
                                },
                                {
                                    if (finished) { finished = false; left = 120; running = true }
                                    else running = !running
                                },
                                Modifier.fillMaxWidth(0.7f)
                            )
                        }
                        else -> {
                            AppIcon(IconStrong, size = 52.dp, tint = cs.primary)
                            Spacer(Modifier.height(8.dp))
                            Caps("Remember why")
                            Spacer(Modifier.height(10.dp))
                            Text(
                                why.ifBlank { "Add your reason in Settings." },
                                fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center, lineHeight = 32.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "You are $days ${if (days == 1L) "day" else "days"} in. Do not throw it away tonight.",
                                color = cs.onSurfaceVariant, textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                PButton("I'm okay now", onDismiss, Modifier.fillMaxWidth(), BtnKind.Secondary)
            }
        }
    }
}

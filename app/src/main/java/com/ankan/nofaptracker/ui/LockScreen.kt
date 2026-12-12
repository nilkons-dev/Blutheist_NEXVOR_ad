package com.ankan.nofaptracker.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LockScreen(pin: String, onUnlock: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var entry by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(entry) {
        if (entry.length == 4) {
            if (entry == pin) {
                onUnlock()
            } else {
                wrong = true
                repeat(4) { shake.animateTo(if (it % 2 == 0) 24f else -24f, tween(55)) }
                shake.animateTo(0f, tween(55))
                entry = ""
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = cs.background) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppIcon(IconLock, size = 46.dp, tint = cs.primary)
            Spacer(Modifier.height(10.dp))
            Text("Enter your PIN", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                if (wrong) "Wrong PIN, try again" else "Challenge Tracker is locked",
                color = if (wrong) cs.error else cs.onSurfaceVariant, fontSize = 14.sp
            )
            Spacer(Modifier.height(26.dp))
            Row(
                Modifier.graphicsLayer { translationX = shake.value },
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (i in 0 until 4) {
                    Box(
                        Modifier.size(16.dp).clip(CircleShape)
                            .background(if (i < entry.length) cs.primary else Color.Transparent)
                            .border(2.dp, if (wrong) cs.error else cs.primary, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(34.dp))
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<"))
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    row.forEach { k ->
                        if (k.isEmpty()) {
                            Spacer(Modifier.size(72.dp))
                        } else {
                            Box(
                                Modifier.size(72.dp).clip(CircleShape).background(cs.surface)
                                    .border(1.dp, cs.surfaceVariant, CircleShape)
                                    .pressClick {
                                        if (k == "<") entry = entry.dropLast(1)
                                        else if (entry.length < 4) { wrong = false; entry += k }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (k == "<") AppIcon(IconBackspace, size = 26.dp, tint = cs.onSurface)
                                else Text(k, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

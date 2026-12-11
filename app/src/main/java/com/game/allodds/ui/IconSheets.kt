package com.game.allodds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.allodds.model.GameSettings
import com.game.allodds.model.GameStatus
import com.game.allodds.model.GameUiState

@Composable
fun GameOverlays(
    state: GameUiState,
    onUpdateSettings: (GameSettings) -> Unit,
    onDismissSettings: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onConfirmQuit: () -> Unit,
    onDismissQuit: () -> Unit
) {
    // 1. Icon-Only Settings Sheet
    if (state.showSettings) {
        val s = state.settings
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDD090D16))
                .clickable(onClick = onDismissSettings),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .background(Color(0xFF162033), RoundedCornerShape(24.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDismissSettings, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                // Ball Count Selector: 1 (default), 2, 3, 4
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonChecked,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(34.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4).forEach { count ->
                            val selected = s.ballCount == count
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        color = if (selected) Color(0xFF38BDF8) else Color(0xFF0E131F),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onUpdateSettings(s.copy(ballCount = count)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = count.toString(),
                                    color = if (selected) Color(0xFF090D16) else Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
                // Infinite / Zen Mode (∞)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(36.dp))
                    Switch(checked = s.infiniteZenMode, onCheckedChange = { onUpdateSettings(s.copy(infiniteZenMode = it)) })
                }

                // Custom Timer Toggle + Slider (15s to 300s in 5s steps)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(36.dp))
                        Text(
                            text = if (s.infiniteZenMode) "∞" else "${s.customTimerSeconds}",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Switch(
                        checked = s.customTimerEnabled && !s.infiniteZenMode,
                        enabled = !s.infiniteZenMode,
                        onCheckedChange = { onUpdateSettings(s.copy(customTimerEnabled = it)) }
                    )
                }
                if (s.customTimerEnabled && !s.infiniteZenMode) {
                    Slider(
                        value = s.customTimerSeconds.toFloat(),
                        onValueChange = { raw ->
                            val stepped = ((raw / 5f).toInt() * 5).coerceIn(15, 300)
                            onUpdateSettings(s.copy(customTimerSeconds = stepped))
                        },
                        valueRange = 15f..300f,
                        steps = 56
                    )
                }

                // Sound Toggle
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(36.dp))
                    Switch(checked = s.soundEnabled, onCheckedChange = { onUpdateSettings(s.copy(soundEnabled = it)) })
                }

                // Haptics Toggle
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(36.dp))
                    Switch(checked = s.hapticsEnabled, onCheckedChange = { onUpdateSettings(s.copy(hapticsEnabled = it)) })
                }

                // Tilt Sensitivity Slider
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(36.dp))
                    Slider(
                        value = s.tiltSensitivity,
                        onValueChange = { onUpdateSettings(s.copy(tiltSensitivity = it)) },
                        valueRange = 0.5f..2.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // 2. Stop / Quit Confirmation Overlay (Icon-Only)
    if (state.showQuitConfirm) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xDD090D16)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .background(Color(0xFF162033), RoundedCornerShape(24.dp))
                    .padding(28.dp),
                horizontalArrangement = Arrangement.spacedBy(36.dp)
            ) {
                IconButton(onClick = onDismissQuit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(42.dp))
                }
                IconButton(onClick = onConfirmQuit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(42.dp))
                }
            }
        }
    }

    // 3. Pause / Win / Loss Overlay (Icon-Only)
    if (state.status != GameStatus.PLAYING && !state.showSettings && !state.showQuitConfirm) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xCC090D16)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .background(Color(0xFF162033), RoundedCornerShape(24.dp))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                val statusIcon = when (state.status) {
                    GameStatus.WON -> Icons.Rounded.EmojiEvents
                    GameStatus.LOST -> Icons.Rounded.SentimentVeryDissatisfied
                    else -> Icons.Rounded.PlayArrow
                }
                val statusTint = when (state.status) {
                    GameStatus.WON -> Color(0xFFF59E0B)
                    GameStatus.LOST -> Color(0xFFEF4444)
                    else -> Color(0xFF38BDF8)
                }
                Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(56.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    IconButton(onClick = onRestart, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(40.dp))
                    }
                    if (state.status == GameStatus.PAUSED) {
                        IconButton(onClick = onResume, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(40.dp))
                        }
                    } else if (state.status == GameStatus.WON) {
                        IconButton(onClick = onNextLevel, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(40.dp))
                        }
                    }
                    IconButton(onClick = onConfirmQuit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(40.dp))
                    }
                }
            }
        }
    }
}

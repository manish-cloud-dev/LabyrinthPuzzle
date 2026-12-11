package com.game.allodds.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.allodds.model.GameStatus
import com.game.allodds.viewmodel.GameViewModel
import kotlin.math.ceil

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onQuitApp: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.status, state.showSettings, state.showQuitConfirm) {
        var lastNanos = 0L
        while (state.status == GameStatus.PLAYING && !state.showSettings && !state.showQuitConfirm) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    viewModel.onFrameTick(dt)
                }
                lastNanos = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .systemBarsPadding()
            .onSizeChanged { viewModel.initBoardIfNeeded(it.width.toFloat()) }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top 15% Zone: Minimal Icon-Only HUD
            Row(
                modifier = Modifier
                    .weight(0.15f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Concentric-ring icon + Level number
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonChecked,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = state.level.toString(),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Circular Countdown Ring + Numeric Seconds (or ∞)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                    val progress = if (state.settings.infiniteZenMode) 1f
                    else (state.timeRemainingSec / state.totalTimeSec).coerceIn(0f, 1f)
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = if (progress > 0.25f) Color(0xFF10B981) else Color(0xFFEF4444),
                        trackColor = Color(0xFF1E293B),
                        strokeWidth = 4.dp
                    )
                    Text(
                        text = if (state.settings.infiniteZenMode) "∞" else ceil(state.timeRemainingSec).toInt().toString(),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Settings & Pause Icons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { viewModel.setShowSettings(true) }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = { viewModel.togglePause() }, modifier = Modifier.size(42.dp)) {
                        Icon(
                            imageVector = if (state.status == GameStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Middle 65% Zone: Circular Labyrinth Disk
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                state.maze?.let { maze ->
                    MazeCanvas(maze = maze, balls = state.balls)
                }
            }

            // Bottom 20% Zone: Calibrate Tilt, Restart & Stop/Quit Utility Icons
            Row(
                modifier = Modifier
                    .weight(0.20f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { viewModel.calibrateTilt() }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = { viewModel.restartLevel() }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = { viewModel.setShowQuitConfirm(true) }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(38.dp))
                }
            }
        }

        // Icon-Only Overlays (Settings, Pause, Win/Loss, Stop/Quit)
        GameOverlays(
            state = state,
            onUpdateSettings = viewModel::updateSettings,
            onDismissSettings = { viewModel.setShowSettings(false) },
            onResume = viewModel::togglePause,
            onRestart = viewModel::restartLevel,
            onNextLevel = viewModel::nextLevel,
            onConfirmQuit = onQuitApp,
            onDismissQuit = { viewModel.setShowQuitConfirm(false) }
        )
    }
}

package com.game.allodds.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.game.allodds.hardware.SoundAndHapticsManager
import com.game.allodds.hardware.TiltSensorManager
import com.game.allodds.maze.MazeGenerator
import com.game.allodds.model.GameSettings
import com.game.allodds.model.GameStatus
import com.game.allodds.model.GameUiState
import com.game.allodds.physics.PhysicsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val physics = PhysicsEngine()
    val tiltSensor = TiltSensorManager(application)
    private val audioHaptics = SoundAndHapticsManager(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lastScreenWidthPx = 0f

    fun initBoardIfNeeded(screenWidthPx: Float) {
        if (screenWidthPx <= 0f || (lastScreenWidthPx == screenWidthPx && _uiState.value.maze != null)) return
        lastScreenWidthPx = screenWidthPx
        loadLevel(_uiState.value.level)
    }

    fun loadLevel(level: Int) {
        if (lastScreenWidthPx <= 0f) return
        val settings = _uiState.value.settings
        val maze = MazeGenerator.generate(lastScreenWidthPx, level, settings.ballCount)
        val oddCount = maze.initialBalls.count { it.isOdd }
        val timer = computeInitialTimer(maze.ringCount, oddCount, settings)
        audioHaptics.stopLoops()
        _uiState.update {
            it.copy(
                level = level,
                status = GameStatus.PLAYING,
                maze = maze,
                balls = maze.initialBalls.map { b -> b.copy() },
                timeRemainingSec = timer,
                totalTimeSec = timer,
                showQuitConfirm = false
            )
        }
    }

    fun onFrameTick(dtSec: Float) {
        val state = _uiState.value
        if (state.status != GameStatus.PLAYING || state.showSettings || state.showQuitConfirm) {
            audioHaptics.stopLoops()
            return
        }
        val maze = state.maze ?: return
        val tilt = tiltSensor.tilt.value
        val sens = state.settings.tiltSensitivity

        val stepRes = physics.step(
            ballsInput = state.balls,
            maze = maze,
            tiltX = tilt.x * sens,
            tiltY = tilt.y * sens,
            dtSec = dtSec
        )

        audioHaptics.updateMotionAudio(stepRes.maxRollingSpeed, stepRes.maxWallSlideSpeed, state.settings.soundEnabled)
        if (stepRes.maxImpactSpeed > 45f) {
            audioHaptics.playImpact(stepRes.maxImpactSpeed, state.settings.soundEnabled, state.settings.hapticsEnabled)
        }
        if (stepRes.oddScoredCount > 0) {
            audioHaptics.playGoalChime(state.settings.soundEnabled, state.settings.hapticsEnabled)
        }

        val allOddsIn = stepRes.balls.filter { it.isOdd }.all { it.inGoal }
        var newTime = state.timeRemainingSec
        if (!state.settings.infiniteZenMode) {
            newTime = (state.timeRemainingSec - dtSec).coerceAtLeast(0f)
        }

        val nextStatus = when {
            stepRes.evenEnteredGoal -> GameStatus.LOST
            allOddsIn -> GameStatus.WON
            !state.settings.infiniteZenMode && newTime <= 0f -> GameStatus.LOST
            else -> GameStatus.PLAYING
        }
        if (nextStatus != GameStatus.PLAYING) audioHaptics.stopLoops()

        _uiState.update {
            it.copy(
                balls = stepRes.balls,
                timeRemainingSec = newTime,
                status = nextStatus
            )
        }
    }

    fun togglePause() {
        audioHaptics.stopLoops()
        _uiState.update {
            val next = if (it.status == GameStatus.PLAYING) GameStatus.PAUSED else GameStatus.PLAYING
            it.copy(status = next)
        }
    }

    fun restartLevel() = loadLevel(_uiState.value.level)
    fun nextLevel() = loadLevel(_uiState.value.level + 1)
    fun calibrateTilt() = tiltSensor.calibrateZeroPoint()

    fun setShowSettings(show: Boolean) {
        if (show) audioHaptics.stopLoops()
        _uiState.update { it.copy(showSettings = show) }
    }

    fun setShowQuitConfirm(show: Boolean) {
        if (show) audioHaptics.stopLoops()
        _uiState.update { it.copy(showQuitConfirm = show) }
    }

    fun updateSettings(newSettings: GameSettings) {
        val prevBallCount = _uiState.value.settings.ballCount
        _uiState.update { it.copy(settings = newSettings) }
        if (newSettings.ballCount != prevBallCount) {
            loadLevel(_uiState.value.level)
        } else {
            val state = _uiState.value
            val oddCount = state.maze?.initialBalls?.count { it.isOdd } ?: 1
            val rings = state.maze?.ringCount ?: 4
            val newTimer = computeInitialTimer(rings, oddCount, newSettings)
            _uiState.update { it.copy(timeRemainingSec = newTimer, totalTimeSec = newTimer) }
        }
    }

    private fun computeInitialTimer(ringCount: Int, oddCount: Int, settings: GameSettings): Float {
        if (settings.infiniteZenMode) return 1f
        if (settings.customTimerEnabled) return settings.customTimerSeconds.toFloat()
        return (20 + (ringCount * 8) + (oddCount * 10)).toFloat()
    }

    override fun onCleared() {
        tiltSensor.stop()
        audioHaptics.release()
        super.onCleared()
    }
}

package com.game.allodds.model

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sqrt

data class ArcGap(
    val centerAngleRad: Float,
    val halfSweepRad: Float
)

data class RadialWall(
    val angleRad: Float,
    val innerRadius: Float,
    val outerRadius: Float
)

data class RingWall(
    val radius: Float,
    val gaps: List<ArcGap>
)

data class Ball(
    val id: Int,
    val number: Int,
    val isOdd: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float,
    var inGoal: Boolean = false
)

data class MazeGeometry(
    val diskRadius: Float,
    val centerChamberRadius: Float,
    val trackWidth: Float,
    val ballRadius: Float,
    val wallThickness: Float,
    val ringCount: Int,
    val rings: List<RingWall>,
    val radialWalls: List<RadialWall>,
    val initialBalls: List<Ball>
) {
    companion object {
        fun calculateDimensions(screenWidthPx: Float, ringCount: Int, oddCount: Int): Dimensions {
            val diskDiameter = 0.90f * screenWidthPx
            val diskRadius = diskDiameter / 2f
            // Reserve 25% of diskRadius for center chamber, scaled up if many odd balls
            val approxTrackWidth = (diskRadius * 0.72f) / ringCount
            val ballDiameter = 0.75f * approxTrackWidth
            val ballRadius = ballDiameter / 2f
            val ballArea = (PI * ballRadius * ballRadius).toFloat()
            val minGoalArea = 1.5f * oddCount * ballArea
            val minGoalRadius = sqrt(minGoalArea / PI.toFloat())
            val centerChamberRadius = maxOf(diskRadius * 0.24f, minGoalRadius + ballRadius * 0.6f)
            val actualTrackWidth = (diskRadius - centerChamberRadius) / ringCount
            val actualBallRadius = (0.75f * actualTrackWidth) / 2f
            return Dimensions(
                diskRadius = diskRadius,
                centerChamberRadius = centerChamberRadius,
                trackWidth = actualTrackWidth,
                ballRadius = actualBallRadius,
                wallThickness = maxOf(4f, actualTrackWidth * 0.08f)
            )
        }
    }

    data class Dimensions(
        val diskRadius: Float,
        val centerChamberRadius: Float,
        val trackWidth: Float,
        val ballRadius: Float,
        val wallThickness: Float
    )
}

enum class GameStatus { PLAYING, PAUSED, WON, LOST }

data class GameSettings(
    val customTimerEnabled: Boolean = false,
    val customTimerSeconds: Int = 60,
    val infiniteZenMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tiltSensitivity: Float = 1.0f
)

data class GameUiState(
    val level: Int = 1,
    val status: GameStatus = GameStatus.PLAYING,
    val maze: MazeGeometry? = null,
    val balls: List<Ball> = emptyList(),
    val timeRemainingSec: Float = 60f,
    val totalTimeSec: Float = 60f,
    val showSettings: Boolean = false,
    val showQuitConfirm: Boolean = false,
    val settings: GameSettings = GameSettings()
)

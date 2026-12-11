package com.game.allodds.physics

import com.game.allodds.maze.MazeGenerator
import com.game.allodds.model.Ball
import com.game.allodds.model.MazeGeometry
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class PhysicsStepResult(
    val balls: List<Ball>,
    val maxRollingSpeed: Float,
    val maxWallSlideSpeed: Float,
    val maxImpactSpeed: Float,
    val oddScoredCount: Int,
    val evenEnteredGoal: Boolean
)

class PhysicsEngine {
    private val restitution = 0.38f
    private val rollingDrag = 0.985f
    private val gravityScale = 950f

    fun step(
        ballsInput: List<Ball>,
        maze: MazeGeometry,
        tiltX: Float,
        tiltY: Float,
        dtSec: Float
    ): PhysicsStepResult {
        val dt = dtSec.coerceIn(0.001f, 0.033f)
        val subSteps = 3
        val subDt = dt / subSteps

        val balls = ballsInput.map { it.copy() }
        var maxRoll = 0f
        var maxSlide = 0f
        var maxImpact = 0f
        var oddScored = 0
        var evenFailed = false

        repeat(subSteps) {
            for (b in balls) {
                b.vx = (b.vx + tiltX * gravityScale * subDt) * rollingDrag
                b.vy = (b.vy + tiltY * gravityScale * subDt) * rollingDrag
                b.x += b.vx * subDt
                b.y += b.vy * subDt

                val speed = hypot(b.vx, b.vy)
                if (speed > maxRoll) maxRoll = speed

                // 1. Concentric Ring Wall Collisions
                val dist = hypot(b.x, b.y).coerceAtLeast(0.0001f)
                val angle = MazeGenerator.normalizeAngle(atan2(b.y, b.x))
                val nx = b.x / dist
                val ny = b.y / dist

                for (ring in maze.rings) {
                    val halfWall = maze.wallThickness * 0.5f
                    val minDist = b.radius + halfWall
                    val diff = dist - ring.radius
                    if (kotlin.math.abs(diff) < minDist) {
                        val inGap = ring.gaps.any {
                            MazeGenerator.angularDistance(angle, it.centerAngleRad) <= (it.halfSweepRad - (b.radius * 0.25f / ring.radius))
                        }
                        if (!inGap) {
                            val sign = if (diff >= 0f) 1f else -1f
                            val overlap = minDist - kotlin.math.abs(diff)
                            b.x += nx * sign * overlap
                            b.y += ny * sign * overlap

                            val vn = b.vx * nx + b.vy * ny
                            if (vn * sign < 0f) {
                                val impact = kotlin.math.abs(vn)
                                if (impact > maxImpact) maxImpact = impact
                                b.vx -= (1f + restitution) * vn * nx
                                b.vy -= (1f + restitution) * vn * ny
                            }
                            val tangentSpeed = hypot(b.vx - (b.vx * nx + b.vy * ny) * nx, b.vy - (b.vx * nx + b.vy * ny) * ny)
                            if (tangentSpeed > maxSlide) maxSlide = tangentSpeed
                        }
                    }
                }

                // 2. Radial Divider Wall Collisions
                for (rw in maze.radialWalls) {
                    val wx = cos(rw.angleRad)
                    val wy = sin(rw.angleRad)
                    val proj = b.x * wx + b.y * wy
                    if (proj >= rw.innerRadius - b.radius && proj <= rw.outerRadius + b.radius) {
                        val perpNx = -wy
                        val perpNy = wx
                        val signedPerp = b.x * perpNx + b.y * perpNy
                        val minPerp = b.radius + maze.wallThickness * 0.5f
                        if (kotlin.math.abs(signedPerp) < minPerp) {
                            val sign = if (signedPerp >= 0f) 1f else -1f
                            val overlap = minPerp - kotlin.math.abs(signedPerp)
                            b.x += perpNx * sign * overlap
                            b.y += perpNy * sign * overlap

                            val vn = b.vx * perpNx + b.vy * perpNy
                            if (vn * sign < 0f) {
                                val impact = kotlin.math.abs(vn)
                                if (impact > maxImpact) maxImpact = impact
                                b.vx -= (1f + restitution) * vn * perpNx
                                b.vy -= (1f + restitution) * vn * perpNy
                            }
                            val slide = kotlin.math.abs(b.vx * wx + b.vy * wy)
                            if (slide > maxSlide) maxSlide = slide
                        }
                    }
                }

                // 3. Center Goal Chamber Check
                val newDist = hypot(b.x, b.y)
                if (newDist <= maze.centerChamberRadius - b.radius * 0.45f) {
                    if (!b.inGoal) {
                        b.inGoal = true
                        if (b.isOdd) oddScored++ else evenFailed = true
                    }
                }
            }

            // 4. Ball-to-Ball Elastic Collisions
            for (i in 0 until balls.size) {
                for (j in i + 1 until balls.size) {
                    val a = balls[i]
                    val c = balls[j]
                    val dx = c.x - a.x
                    val dy = c.y - a.y
                    val d = hypot(dx, dy).coerceAtLeast(0.0001f)
                    val minD = a.radius + c.radius
                    if (d < minD) {
                        val nx = dx / d
                        val ny = dy / d
                        val overlap = (minD - d) * 0.5f
                        a.x -= nx * overlap
                        a.y -= ny * overlap
                        c.x += nx * overlap
                        c.y += ny * overlap

                        val rvx = c.vx - a.vx
                        val rvy = c.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny
                        if (velAlongNormal < 0f) {
                            val impact = -velAlongNormal
                            if (impact > maxImpact) maxImpact = impact
                            val impulse = -(1f + restitution) * velAlongNormal * 0.5f
                            a.vx -= impulse * nx
                            a.vy -= impulse * ny
                            c.vx += impulse * nx
                            c.vy += impulse * ny
                        }
                    }
                }
            }
        }

        return PhysicsStepResult(
            balls = balls,
            maxRollingSpeed = maxRoll,
            maxWallSlideSpeed = maxSlide,
            maxImpactSpeed = maxImpact,
            oddScoredCount = oddScored,
            evenEnteredGoal = evenFailed
        )
    }
}

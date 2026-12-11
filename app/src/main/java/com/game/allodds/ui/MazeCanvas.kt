package com.game.allodds.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.game.allodds.model.Ball
import com.game.allodds.model.MazeGeometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MazeCanvas(
    maze: MazeGeometry,
    balls: List<Ball>,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)

        // Outer metallic disk base
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF162033), Color(0xFF0B111E)),
                center = center,
                radius = maze.diskRadius
            ),
            radius = maze.diskRadius,
            center = center
        )

        // Subtle track guide grooves
        for (i in 0 until maze.ringCount) {
            val midR = maze.centerChamberRadius + (i + 0.5f) * maze.trackWidth
            drawCircle(
                color = Color(0xFF1E293B),
                radius = midR,
                center = center,
                style = Stroke(width = 2f)
            )
        }

        // Center goal chamber
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF064E3B), Color(0xFF022C22)),
                center = center,
                radius = maze.centerChamberRadius
            ),
            radius = maze.centerChamberRadius,
            center = center
        )

        // Concentric ring walls with gaps
        maze.rings.forEachIndexed { idx, ring ->
            val wallColor = if (idx == 0) Color(0xFF10B981) else Color(0xFF38BDF8)
            if (ring.gaps.isEmpty()) {
                drawCircle(
                    color = wallColor,
                    radius = ring.radius,
                    center = center,
                    style = Stroke(width = maze.wallThickness)
                )
            } else {
                val sorted = ring.gaps.sortedBy { it.centerAngleRad }
                for (g in sorted.indices) {
                    val curr = sorted[g]
                    val next = sorted[(g + 1) % sorted.size]
                    val startRad = curr.centerAngleRad + curr.halfSweepRad
                    var endRad = next.centerAngleRad - next.halfSweepRad
                    if (endRad <= startRad) endRad += (2.0 * PI).toFloat()

                    val startDeg = Math.toDegrees(startRad.toDouble()).toFloat()
                    val sweepDeg = Math.toDegrees((endRad - startRad).toDouble()).toFloat()
                    if (sweepDeg > 0.5f) {
                        drawArc(
                            color = wallColor,
                            startAngle = startDeg,
                            sweepAngle = sweepDeg,
                            useCenter = false,
                            topLeft = Offset(cx - ring.radius, cy - ring.radius),
                            size = Size(ring.radius * 2f, ring.radius * 2f),
                            style = Stroke(width = maze.wallThickness, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        // Radial divider walls
        maze.radialWalls.forEach { rw ->
            val cosA = cos(rw.angleRad)
            val sinA = sin(rw.angleRad)
            drawLine(
                color = Color(0xFF818CF8),
                start = Offset(cx + rw.innerRadius * cosA, cy + rw.innerRadius * sinA),
                end = Offset(cx + rw.outerRadius * cosA, cy + rw.outerRadius * sinA),
                strokeWidth = maze.wallThickness,
                cap = StrokeCap.Round
            )
        }

        // Steel balls with number engravings
        balls.forEach { ball ->
            val bx = cx + ball.x
            val by = cy + ball.y
            val ballCenter = Offset(bx, by)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFF94A3B8), Color(0xFF334155)),
                    center = Offset(bx - ball.radius * 0.3f, by - ball.radius * 0.3f),
                    radius = ball.radius * 1.3f
                ),
                radius = ball.radius,
                center = ballCenter
            )

            // Crisp ring tint to distinguish odd (amber) vs even (slate) at a glance alongside numbers
            drawCircle(
                color = if (ball.isOdd) Color(0xFFF59E0B) else Color(0xFF475569),
                radius = ball.radius * 0.88f,
                center = ballCenter,
                style = Stroke(width = ball.radius * 0.14f)
            )

            textPaint.color = if (ball.isOdd) android.graphics.Color.BLACK else android.graphics.Color.DKGRAY
            textPaint.textSize = ball.radius * 1.15f
            val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
            drawContext.canvas.nativeCanvas.drawText(
                ball.number.toString(),
                bx,
                by - yOffset,
                textPaint
            )
        }
    }
}

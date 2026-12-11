package com.game.allodds.maze

import com.game.allodds.model.ArcGap
import com.game.allodds.model.Ball
import com.game.allodds.model.MazeGeometry
import com.game.allodds.model.RadialWall
import com.game.allodds.model.RingWall
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object MazeGenerator {
    private const val TWO_PI = (2.0 * PI).toFloat()

    fun generate(screenWidthPx: Float, level: Int): MazeGeometry {
        val ringCount = (4 + ((level - 1) / 3)).coerceIn(4, 6)
        val oddCount = (2 + ((level - 1) / 2)).coerceIn(2, 5)
        val evenCount = (1 + (level / 2)).coerceIn(1, 4)

        val dims = MazeGeometry.calculateDimensions(screenWidthPx, ringCount, oddCount)
        val ballDiameter = dims.ballRadius * 2f
        val gapArcWidth = 1.5f * ballDiameter

        // Spanning-tree sectors per ring (4 sectors per track)
        val sectors = 4
        val sectorAngle = TWO_PI / sectors
        val rings = mutableListOf<RingWall>()
        val radialWalls = mutableListOf<RadialWall>()

        // Build from center outward (ringIndex 0 = inner goal boundary, ringCount = outer rim)
        for (i in 0 until ringCount) {
            val r = dims.centerChamberRadius + i * dims.trackWidth
            val halfSweep = (gapArcWidth / (2f * r)).coerceAtMost(0.42f)
            // Safe angular clearance = 1 ball diameter along arc + halfSweep
            val minWallClearance = (ballDiameter / r) + halfSweep

            val primarySector = Random.nextInt(sectors)
            val gap1Angle = normalizeAngle(primarySector * sectorAngle + sectorAngle * 0.5f)
            val gaps = mutableListOf(ArcGap(gap1Angle, halfSweep))

            // Add secondary opening in outer tracks for alternate routing
            if (i >= 2 && Random.nextBoolean()) {
                val oppSector = (primarySector + 2) % sectors
                val gap2Angle = normalizeAngle(oppSector * sectorAngle + sectorAngle * 0.5f)
                gaps.add(ArcGap(gap2Angle, halfSweep))
            }
            rings.add(RingWall(radius = r, gaps = gaps))

            // Place 1 to 2 radial walls in this track to create dead-end parking alcoves
            val rInner = r
            val rOuter = r + dims.trackWidth
            val wallCandidates = (0 until sectors).map { normalizeAngle(it * sectorAngle) }
            var placed = 0
            for (candAngle in wallCandidates.shuffled()) {
                if (placed >= 2) break
                val safeFromThisRing = gaps.all { angularDistance(candAngle, it.centerAngleRad) >= minWallClearance }
                val prevGaps = if (i > 0) rings[i - 1].gaps else emptyList()
                val safeFromInnerRing = prevGaps.all {
                    angularDistance(candAngle, it.centerAngleRad) >= (ballDiameter / rInner) + it.halfSweepRad
                }
                if (safeFromThisRing && safeFromInnerRing) {
                    radialWalls.add(RadialWall(candAngle, rInner, rOuter))
                    placed++
                }
            }
        }
        // Solid outer boundary ring (no gaps)
        rings.add(RingWall(radius = dims.diskRadius, gaps = emptyList()))

        val balls = spawnBalls(dims, ringCount, oddCount, evenCount, radialWalls)
        return MazeGeometry(
            diskRadius = dims.diskRadius,
            centerChamberRadius = dims.centerChamberRadius,
            trackWidth = dims.trackWidth,
            ballRadius = dims.ballRadius,
            wallThickness = dims.wallThickness,
            ringCount = ringCount,
            rings = rings,
            radialWalls = radialWalls,
            initialBalls = balls
        )
    }

    private fun spawnBalls(
        dims: MazeGeometry.Dimensions,
        ringCount: Int,
        oddCount: Int,
        evenCount: Int,
        radialWalls: List<RadialWall>
    ): List<Ball> {
        val numbers = mutableListOf<Pair<Int, Boolean>>()
        repeat(oddCount) { numbers.add((it * 2 + 1) to true) }
        repeat(evenCount) { numbers.add(((it + 1) * 2) to false) }
        numbers.shuffle()

        val balls = mutableListOf<Ball>()
        val outerTracks = (maxOf(1, ringCount - 2) until ringCount).toList()

        numbers.forEachIndexed { idx, (num, isOdd) ->
            val trackIdx = outerTracks[idx % outerTracks.size]
            val trackMidR = dims.centerChamberRadius + (trackIdx + 0.5f) * dims.trackWidth
            var angle = normalizeAngle((idx * TWO_PI / numbers.size) + 0.35f)
            // Nudge away from any radial wall in this track
            val trackWalls = radialWalls.filter { it.innerRadius <= trackMidR && it.outerRadius >= trackMidR }
            if (trackWalls.any { angularDistance(angle, it.angleRad) < (dims.ballRadius * 1.5f / trackMidR) }) {
                angle = normalizeAngle(angle + 0.45f)
            }
            balls.add(
                Ball(
                    id = idx,
                    number = num,
                    isOdd = isOdd,
                    x = trackMidR * cos(angle),
                    y = trackMidR * sin(angle),
                    radius = dims.ballRadius
                )
            )
        }
        return balls
    }

    fun normalizeAngle(rad: Float): Float {
        var a = rad % TWO_PI
        if (a < 0f) a += TWO_PI
        return a
    }

    fun angularDistance(a: Float, b: Float): Float {
        val diff = kotlin.math.abs(normalizeAngle(a) - normalizeAngle(b))
        return minOf(diff, TWO_PI - diff)
    }
}

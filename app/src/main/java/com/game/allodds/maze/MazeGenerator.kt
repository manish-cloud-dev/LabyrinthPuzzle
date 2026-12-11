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
        val gapArcWidth = 1.65f * ballDiameter

        val sectors = 4
        val sectorAngle = TWO_PI / sectors
        val visited = Array(ringCount) { BooleanArray(sectors) }
        val openInner = Array(ringCount) { BooleanArray(sectors) }
        val openCW = Array(ringCount) { BooleanArray(sectors) }

        // Open 1 entry from center chamber into ring 0
        val entrySector = Random.nextInt(sectors)
        openInner[0][entrySector] = true

        // Depth-first spanning tree starting from (0, entrySector) guarantees 100% solvability
        fun carve(r: Int, s: Int) {
            visited[r][s] = true
            val dirs = listOf(0, 1, 2, 3).shuffled() // 0=out, 1=in, 2=CW, 3=CCW
            for (d in dirs) {
                when (d) {
                    0 -> if (r + 1 < ringCount && !visited[r + 1][s]) {
                        openInner[r + 1][s] = true
                        carve(r + 1, s)
                    }
                    1 -> if (r - 1 >= 0 && !visited[r - 1][s]) {
                        openInner[r][s] = true
                        carve(r - 1, s)
                    }
                    2 -> {
                        val ns = (s + 1) % sectors
                        if (!visited[r][ns]) {
                            openCW[r][s] = true
                            carve(r, ns)
                        }
                    }
                    3 -> {
                        val ps = (s + sectors - 1) % sectors
                        if (!visited[r][ps]) {
                            openCW[r][ps] = true
                            carve(r, ps)
                        }
                    }
                }
            }
        }
        carve(0, entrySector)

        // Add 1 extra loop per outer ring for maneuvering around even balls
        for (r in 1 until ringCount) {
            val s = Random.nextInt(sectors)
            openCW[r][s] = true
        }

        val rings = mutableListOf<RingWall>()
        val radialWalls = mutableListOf<RadialWall>()

        for (r in 0 until ringCount) {
            val radius = dims.centerChamberRadius + r * dims.trackWidth
            val halfSweep = (gapArcWidth / (2f * radius)).coerceAtMost(0.45f)
            val gaps = mutableListOf<ArcGap>()
            for (s in 0 until sectors) {
                if (openInner[r][s]) {
                    gaps.add(ArcGap(normalizeAngle((s + 0.5f) * sectorAngle), halfSweep))
                }
                if (!openCW[r][s]) {
                    val wallAngle = normalizeAngle((s + 1) * sectorAngle)
                    radialWalls.add(RadialWall(wallAngle, radius, radius + dims.trackWidth))
                }
            }
            rings.add(RingWall(radius = radius, gaps = gaps))
        }
        rings.add(RingWall(radius = dims.diskRadius, gaps = emptyList()))

        val balls = spawnBalls(dims, ringCount, oddCount, evenCount, sectors, sectorAngle)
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
        sectors: Int,
        sectorAngle: Float
    ): List<Ball> {
        val numbers = mutableListOf<Pair<Int, Boolean>>()
        repeat(oddCount) { numbers.add((it * 2 + 1) to true) }
        repeat(evenCount) { numbers.add(((it + 1) * 2) to false) }
        numbers.shuffle()

        val cells = mutableListOf<Pair<Int, Int>>()
        for (r in maxOf(1, ringCount - 2) until ringCount) {
            for (s in 0 until sectors) cells.add(r to s)
        }
        cells.shuffle()

        return numbers.mapIndexed { idx, (num, isOdd) ->
            val (r, s) = cells[idx % cells.size]
            val midR = dims.centerChamberRadius + (r + 0.5f) * dims.trackWidth
            val angle = normalizeAngle((s + 0.5f) * sectorAngle)
            Ball(
                id = idx,
                number = num,
                isOdd = isOdd,
                x = midR * cos(angle),
                y = midR * sin(angle),
                radius = dims.ballRadius
            )
        }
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

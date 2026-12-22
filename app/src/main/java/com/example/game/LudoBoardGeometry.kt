package com.example.game

/**
 * Exact 15x15 classic Ludo board coordinates.
 * Row/Col values are zero-indexed tile coordinates (0..14).
 */
object LudoBoardGeometry {

    // 52 outer track tiles moving clockwise from Red's start square (6, 1)
    val MAIN_TRACK: List<Pair<Int, Int>> = listOf(
        // Red arm top edge (0..4)
        6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
        // Green arm left edge (5..10)
        5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
        // Green arm top center (11)
        0 to 7,
        // Green arm top right (12) + Green start (13..17)
        0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
        // Yellow arm top edge (18..23)
        6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
        // Yellow arm right center (24)
        7 to 14,
        // Yellow arm bottom right (25) + Yellow start (26..30)
        8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
        // Blue arm right edge (31..36)
        9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
        // Blue arm bottom center (37)
        14 to 7,
        // Blue arm bottom left (38) + Blue start (39..43)
        14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
        // Red arm bottom edge (44..49)
        8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
        // Red arm left center (50) & wrap (51)
        7 to 0, 6 to 0
    )

    // 5 private home-stretch cells for each color (progress 51..55)
    private val HOME_COLUMNS: Map<LudoColor, List<Pair<Int, Int>>> = mapOf(
        LudoColor.RED to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
        LudoColor.GREEN to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
        LudoColor.YELLOW to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
        LudoColor.BLUE to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7)
    )

    // 4 yard pedestal coordinates (float tile center) inside each 6x6 quadrant
    private val YARD_SLOTS: Map<LudoColor, List<TokenCoord>> = mapOf(
        LudoColor.RED to listOf(
            TokenCoord(1.55f, 1.55f),
            TokenCoord(1.55f, 3.45f),
            TokenCoord(3.45f, 1.55f),
            TokenCoord(3.45f, 3.45f)
        ),
        LudoColor.GREEN to listOf(
            TokenCoord(1.55f, 10.55f),
            TokenCoord(1.55f, 12.45f),
            TokenCoord(3.45f, 10.55f),
            TokenCoord(3.45f, 12.45f)
        ),
        LudoColor.YELLOW to listOf(
            TokenCoord(10.55f, 10.55f),
            TokenCoord(10.55f, 12.45f),
            TokenCoord(12.45f, 10.55f),
            TokenCoord(12.45f, 12.45f)
        ),
        LudoColor.BLUE to listOf(
            TokenCoord(10.55f, 1.55f),
            TokenCoord(10.55f, 3.45f),
            TokenCoord(12.45f, 1.55f),
            TokenCoord(12.45f, 3.45f)
        )
    )

    // Subtle finished resting spot inside center triangle per color
    private val FINISH_SLOTS: Map<LudoColor, List<TokenCoord>> = mapOf(
        LudoColor.RED to listOf(
            TokenCoord(6.75f, 6.22f), TokenCoord(7.25f, 6.22f),
            TokenCoord(6.9f, 6.5f), TokenCoord(7.1f, 6.5f)
        ),
        LudoColor.GREEN to listOf(
            TokenCoord(6.22f, 6.75f), TokenCoord(6.22f, 7.25f),
            TokenCoord(6.5f, 6.9f), TokenCoord(6.5f, 7.1f)
        ),
        LudoColor.YELLOW to listOf(
            TokenCoord(6.75f, 7.78f), TokenCoord(7.25f, 7.78f),
            TokenCoord(6.9f, 7.5f), TokenCoord(7.1f, 7.5f)
        ),
        LudoColor.BLUE to listOf(
            TokenCoord(7.78f, 6.75f), TokenCoord(7.78f, 7.25f),
            TokenCoord(7.5f, 6.9f), TokenCoord(7.5f, 7.1f)
        )
    )

    val STAR_COORDS: List<Pair<Int, Int>> =
        listOf(8, 21, 34, 47).map { MAIN_TRACK[it] }

    val START_COORDS: Map<LudoColor, Pair<Int, Int>> =
        LudoColor.entries.associateWith { MAIN_TRACK[it.startTrackOffset] }

    fun globalTrackIndex(color: LudoColor, progress: Int): Int? {
        if (progress !in 0 until LudoConstants.HOME_COLUMN_START) return null
        return (color.startTrackOffset + progress) % LudoConstants.MAIN_TRACK_LENGTH
    }

    fun isSafeProgress(color: LudoColor, progress: Int): Boolean {
        if (progress < 0 || progress >= LudoConstants.HOME_COLUMN_START) return true
        val idx = globalTrackIndex(color, progress) ?: return true
        return idx in LudoConstants.SAFE_TRACK_INDICES
    }

    fun cellCoordFor(color: LudoColor, tokenIndex: Int, progress: Int): TokenCoord {
        val safeTokenIdx = tokenIndex.coerceIn(0, 3)
        return when {
            progress < 0 -> YARD_SLOTS.getValue(color)[safeTokenIdx]
            progress < LudoConstants.HOME_COLUMN_START -> {
                val (r, c) = MAIN_TRACK[(color.startTrackOffset + progress) % LudoConstants.MAIN_TRACK_LENGTH]
                TokenCoord(r.toFloat(), c.toFloat())
            }
            progress < LudoConstants.FINISH_PROGRESS -> {
                val colIndex = (progress - LudoConstants.HOME_COLUMN_START).coerceIn(0, 4)
                val (r, c) = HOME_COLUMNS.getValue(color)[colIndex]
                TokenCoord(r.toFloat(), c.toFloat())
            }
            else -> FINISH_SLOTS.getValue(color)[safeTokenIdx]
        }
    }

    fun buildHopPath(color: LudoColor, tokenIndex: Int, fromProgress: Int, toProgress: Int): List<TokenCoord> {
        if (fromProgress == LudoConstants.YARD_PROGRESS && toProgress == 0) {
            return listOf(
                cellCoordFor(color, tokenIndex, LudoConstants.YARD_PROGRESS),
                cellCoordFor(color, tokenIndex, 0)
            )
        }
        val path = mutableListOf<TokenCoord>()
        val start = fromProgress.coerceAtLeast(-1)
        val end = toProgress.coerceIn(-1, LudoConstants.FINISH_PROGRESS)
        if (end >= start) {
            for (step in start..end) {
                path.add(cellCoordFor(color, tokenIndex, step))
            }
        } else {
            // Capture return glides smoothly back to yard
            path.add(cellCoordFor(color, tokenIndex, start))
            path.add(cellCoordFor(color, tokenIndex, LudoConstants.YARD_PROGRESS))
        }
        return path
    }
}

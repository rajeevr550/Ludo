package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.example.game.ActiveTokenAnim
import com.example.game.BurstEffect
import com.example.game.LudoBoardGeometry
import com.example.game.LudoColor
import com.example.game.LudoConstants
import com.example.game.LudoEngine
import com.example.game.PlayerSeat
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.IvoryBoard
import com.example.ui.theme.IvoryCell
import com.example.ui.theme.IvoryLine
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderToken(
    val color: LudoColor,
    val tokenIndex: Int,
    val baseCenter: Offset,
    val sizeScale: Float,
    val hopElevation: Float,
    val isMovable: Boolean
)

@Composable
fun LudoBoardCanvas(
    tokens: List<Int>,
    seats: List<PlayerSeat>,
    activeColor: LudoColor?,
    movableTokens: List<Int>,
    activeAnim: ActiveTokenAnim?,
    burstEffect: BurstEffect?,
    showConfetti: Boolean,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val confettiTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti"
    )

    var burstProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(burstEffect?.id) {
        if (burstEffect != null) {
            burstProgress = 0f
            val start = System.currentTimeMillis()
            while (true) {
                val t = ((System.currentTimeMillis() - start) / 700f).coerceIn(0f, 1f)
                burstProgress = t
                if (t >= 1f) break
                delay(16L)
            }
        }
    }

    val activeColorsSet = remember(seats) { seats.map { it.color }.toSet() }
    val seatByColor = remember(seats) { seats.associateBy { it.color } }

    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(tokens, activeColor, movableTokens, activeColorsSet) {
                    detectTapGestures { tapOffset ->
                        if (activeColor == null || movableTokens.isEmpty()) return@detectTapGestures
                        val boardPad = size.width * 0.012f
                        val boardSize = size.width - boardPad * 2f
                        val cell = boardSize / 15f

                        var bestToken = -1
                        var bestDist = cell * 1.35f
                        for (tIdx in movableTokens) {
                            val prog = tokens[LudoEngine.tokenArrayIndex(activeColor, tIdx)]
                            val coord = LudoBoardGeometry.cellCoordFor(activeColor, tIdx, prog)
                            val cx = boardPad + (coord.col + 0.5f) * cell
                            val cy = boardPad + (coord.row + 0.42f) * cell
                            val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                            if (dist < bestDist) {
                                bestDist = dist
                                bestToken = tIdx
                            }
                        }
                        if (bestToken >= 0) {
                            onTokenTapped(bestToken)
                        }
                    }
                }
        ) {
            val boardPad = size.width * 0.012f
            val boardSize = size.width - boardPad * 2f
            val cell = boardSize / 15f

            // Champagne gold outer hairline rim
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(GoldBright, AntiqueGold, GoldDark, AntiqueGold)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(size.width * 0.025f, size.width * 0.025f)
            )
            drawRoundRect(
                color = IvoryBoard,
                topLeft = Offset(boardPad, boardPad),
                size = Size(boardSize, boardSize),
                cornerRadius = CornerRadius(size.width * 0.018f, size.width * 0.018f)
            )

            // 1. Track Grid Cells
            for (r in 0..14) {
                for (c in 0..14) {
                    val isCorner = (r < 6 && c < 6) || (r < 6 && c > 8) || (r > 8 && c < 6) || (r > 8 && c > 8)
                    val isCenter = r in 6..8 && c in 6..8
                    if (isCorner || isCenter) continue
                    val topLeft = Offset(boardPad + c * cell, boardPad + r * cell)
                    val fill = cellFillColor(r, c)
                    drawRect(color = fill, topLeft = topLeft, size = Size(cell, cell))
                    drawRect(
                        color = IvoryLine,
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        style = Stroke(width = 1.4f)
                    )
                }
            }

            // 2. Entry Arrows pointing into Home Stretch
            drawHomeArrow(boardPad + 0.5f * cell, boardPad + 7.5f * cell, cell, 0f, LudoRed)
            drawHomeArrow(boardPad + 7.5f * cell, boardPad + 0.5f * cell, cell, 90f, LudoGreen)
            drawHomeArrow(boardPad + 14.5f * cell, boardPad + 7.5f * cell, cell, 180f, LudoYellow)
            drawHomeArrow(boardPad + 7.5f * cell, boardPad + 14.5f * cell, cell, 270f, LudoBlue)

            // 3. Crisp Outlined Star Safe Markers (matching classic screenshot)
            LudoBoardGeometry.STAR_COORDS.forEach { (r, c) ->
                val cx = boardPad + (c + 0.5f) * cell
                val cy = boardPad + (r + 0.5f) * cell
                drawStar(Offset(cx, cy), cell * 0.36f, Color(0xFF4F5D75), Color.White.copy(alpha = 0.8f))
            }

            // 4. Four Crisp Corner Yards (Red TL, Green TR, Yellow BR, Blue BL)
            drawCornerYard(boardPad, boardPad, cell, LudoColor.RED, activeColor == LudoColor.RED, pulse)
            drawCornerYard(boardPad + 9 * cell, boardPad, cell, LudoColor.GREEN, activeColor == LudoColor.GREEN, pulse)
            drawCornerYard(boardPad + 9 * cell, boardPad + 9 * cell, cell, LudoColor.YELLOW, activeColor == LudoColor.YELLOW, pulse)
            drawCornerYard(boardPad, boardPad + 9 * cell, cell, LudoColor.BLUE, activeColor == LudoColor.BLUE, pulse)

            // 5. Center Finish Triangles
            drawCenterHome(boardPad + 6 * cell, boardPad + 6 * cell, cell * 3f)

            // 6. Compute render positions (handling stacks & active hop animations)
            val renderList = mutableListOf<RenderToken>()
            val cellGroups = mutableMapOf<Pair<Int, Int>, MutableList<Pair<LudoColor, Int>>>()

            for (color in LudoColor.entries) {
                if (color !in activeColorsSet) continue
                for (tIdx in 0 until LudoConstants.TOKENS_PER_PLAYER) {
                    if (activeAnim != null && activeAnim.color == color && activeAnim.tokenIndex == tIdx) {
                        continue
                    }
                    val progress = tokens[LudoEngine.tokenArrayIndex(color, tIdx)]
                    val isMovable = color == activeColor && tIdx in movableTokens && activeAnim == null
                    if (progress in 0 until LudoConstants.FINISH_PROGRESS) {
                        val coord = LudoBoardGeometry.cellCoordFor(color, tIdx, progress)
                        val key = coord.row.toInt() to coord.col.toInt()
                        cellGroups.getOrPut(key) { mutableListOf() }.add(color to tIdx)
                    } else {
                        val coord = LudoBoardGeometry.cellCoordFor(color, tIdx, progress)
                        renderList.add(
                            RenderToken(
                                color = color,
                                tokenIndex = tIdx,
                                baseCenter = Offset(
                                    boardPad + (coord.col + 0.5f) * cell,
                                    boardPad + (coord.row + 0.5f) * cell
                                ),
                                sizeScale = if (progress == LudoConstants.FINISH_PROGRESS) 0.58f else 1.05f,
                                hopElevation = 0f,
                                isMovable = isMovable
                            )
                        )
                    }
                }
            }

            cellGroups.forEach { (cellKey, list) ->
                val baseX = boardPad + (cellKey.second + 0.5f) * cell
                val baseY = boardPad + (cellKey.first + 0.5f) * cell
                val scale = when (list.size) {
                    1 -> 0.92f
                    2 -> 0.72f
                    else -> 0.60f
                }
                list.forEachIndexed { idx, (color, tIdx) ->
                    val offset = stackOffset(idx, list.size, cell * 0.22f)
                    val isMovable = color == activeColor && tIdx in movableTokens && activeAnim == null
                    renderList.add(
                        RenderToken(
                            color = color,
                            tokenIndex = tIdx,
                            baseCenter = Offset(baseX + offset.x, baseY + offset.y),
                            sizeScale = scale,
                            hopElevation = 0f,
                            isMovable = isMovable
                        )
                    )
                }
            }

            // Draw back-to-front so overlapping pins look natural & movable ones pop on top
            renderList.sortedWith(
                compareBy<RenderToken> { if (it.isMovable) 1 else 0 }.thenBy { it.baseCenter.y }
            ).forEach { rt ->
                drawTeardropPawn(rt.baseCenter, cell * rt.sizeScale, rt.color, rt.hopElevation, rt.isMovable, pulse)
            }

            // 7. Active Hopping Pawn drawn on very top
            if (activeAnim != null && activeAnim.path.size >= 2) {
                val segments = activeAnim.path.size - 1
                val scaled = (activeAnim.progress * segments).coerceIn(0f, segments.toFloat())
                val segIdx = scaled.toInt().coerceAtMost(segments - 1)
                val segT = scaled - segIdx
                val from = activeAnim.path[segIdx]
                val to = activeAnim.path[segIdx + 1]
                val interpRow = from.row + (to.row - from.row) * segT
                val interpCol = from.col + (to.col - from.col) * segT
                val cx = boardPad + (interpCol + 0.5f) * cell
                val cy = boardPad + (interpRow + 0.5f) * cell
                val arcHeight = if (activeAnim.isCaptureReturn) cell * 1.25f else cell * 0.85f
                val elevation = sin(segT * PI).toFloat() * arcHeight
                drawTeardropPawn(
                    baseCenter = Offset(cx, cy),
                    unit = cell * 1.12f,
                    color = activeAnim.color,
                    hopElevation = elevation,
                    isMovable = false,
                    pulse = 0f
                )
            }

            // 8. Capture / Home Burst Effect
            if (burstEffect != null && burstProgress < 1f) {
                val bx = boardPad + (burstEffect.coord.col + 0.5f) * cell
                val by = boardPad + (burstEffect.coord.row + 0.5f) * cell
                val maxR = cell * (if (burstEffect.isHomeCelebration) 2.2f else 1.6f)
                val alpha = (1f - burstProgress).coerceIn(0f, 1f)
                drawCircle(
                    color = burstEffect.color.copy(alpha = alpha * 0.8f),
                    radius = cell * 0.3f + maxR * burstProgress,
                    center = Offset(bx, by),
                    style = Stroke(width = (1f - burstProgress) * 10f + 2f)
                )
                val count = if (burstEffect.isHomeCelebration) 12 else 8
                for (i in 0 until count) {
                    val angle = (2.0 * PI * i / count) + burstProgress * 0.65
                    val dist = maxR * burstProgress * 1.05f
                    val px = bx + (cos(angle) * dist).toFloat()
                    val py = by + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) GoldBright.copy(alpha = alpha) else burstEffect.color.copy(alpha = alpha),
                        radius = cell * 0.13f * (1f - burstProgress * 0.5f),
                        center = Offset(px, py)
                    )
                }
            }

            // 9. Victory Confetti Shower
            if (showConfetti) {
                val colors = listOf(GoldBright, LudoRed, LudoGreen, LudoBlue, LudoYellow, Color.White)
                for (i in 0 until 34) {
                    val seed = i * 37.3f
                    val x = ((seed * 17f) % boardSize) + boardPad + sin(confettiTime * 2 * PI + i).toFloat() * 14f
                    val y = (((confettiTime + (i / 34f)) % 1f) * (boardSize + 40f)) - 20f
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = 0.9f),
                        radius = 4f + (i % 4) * 2f,
                        center = Offset(x.coerceIn(boardPad, boardPad + boardSize), y)
                    )
                }
            }
        }

        // Integrated crisp player name labels on the outer edge of each occupied quadrant!
        seatByColor[LudoColor.RED]?.let { seat ->
            QuadrantNamePill(
                seat = seat,
                isActive = activeColor == LudoColor.RED,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 5.dp)
            )
        }
        seatByColor[LudoColor.GREEN]?.let { seat ->
            QuadrantNamePill(
                seat = seat,
                isActive = activeColor == LudoColor.GREEN,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 5.dp)
            )
        }
        seatByColor[LudoColor.BLUE]?.let { seat ->
            QuadrantNamePill(
                seat = seat,
                isActive = activeColor == LudoColor.BLUE,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 5.dp)
            )
        }
        seatByColor[LudoColor.YELLOW]?.let { seat ->
            QuadrantNamePill(
                seat = seat,
                isActive = activeColor == LudoColor.YELLOW,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 5.dp)
            )
        }
    }
}

@Composable
private fun QuadrantNamePill(
    seat: PlayerSeat,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 128.dp)
            .border(
                width = if (isActive) 1.5.dp else 0.8.dp,
                color = if (isActive) GoldBright else Color.White.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50)
            ),
        shape = RoundedCornerShape(50),
        color = if (isActive) EmeraldDeep.copy(alpha = 0.92f) else EmeraldDeep.copy(alpha = 0.72f),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = seat.name,
                color = if (isActive) GoldBright else Color.White,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (seat.isBot) {
                Spacer(Modifier.width(3.dp))
                Icon(
                    Icons.Rounded.SmartToy,
                    contentDescription = "Bot",
                    tint = GoldBright,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

private fun cellFillColor(row: Int, col: Int): Color = when {
    row == 7 && col in 1..5 -> LudoRed
    row == 6 && col == 1 -> LudoRed
    col == 7 && row in 1..5 -> LudoGreen
    row == 1 && col == 8 -> LudoGreen
    row == 7 && col in 9..13 -> LudoYellow
    row == 8 && col == 13 -> LudoYellow
    col == 7 && row in 9..13 -> LudoBlue
    row == 13 && col == 6 -> LudoBlue
    else -> IvoryCell
}

private fun DrawScope.drawCornerYard(
    x: Float,
    y: Float,
    cell: Float,
    color: LudoColor,
    isActiveTurn: Boolean,
    pulse: Float
) {
    val yardSize = cell * 6f
    drawRect(color = color.main, topLeft = Offset(x, y), size = Size(yardSize, yardSize))

    // Animated golden corner border highlight on active player's quadrant
    if (isActiveTurn) {
        drawRect(
            color = GoldBright.copy(alpha = 0.45f + pulse * 0.48f),
            topLeft = Offset(x + 2f, y + 2f),
            size = Size(yardSize - 4f, yardSize - 4f),
            style = Stroke(width = cell * 0.17f)
        )
    }

    // Crisp white inner square tray matching screenshot
    val inset = cell * 1.0f
    val innerSize = yardSize - inset * 2f
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(x + inset, y + inset),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f)
    )

    // 4 colored ring pedestals matching screenshot
    val slots = listOf(2.05f to 2.05f, 3.95f to 2.05f, 2.05f to 3.95f, 3.95f to 3.95f)
    slots.forEach { (sx, sy) ->
        val c = Offset(x + sx * cell, y + sy * cell)
        drawCircle(
            color = color.main,
            radius = cell * 0.46f,
            center = c,
            style = Stroke(width = cell * 0.16f)
        )
        drawCircle(
            color = color.dark.copy(alpha = 0.25f),
            radius = cell * 0.34f,
            center = c
        )
    }
}

private fun DrawScope.drawCenterHome(x: Float, y: Float, s: Float) {
    val cx = x + s / 2f
    val cy = y + s / 2f

    drawPath(Path().apply { moveTo(x, y); lineTo(cx, cy); lineTo(x, y + s); close() }, LudoRed)
    drawPath(Path().apply { moveTo(x, y); lineTo(x + s, y); lineTo(cx, cy); close() }, LudoGreen)
    drawPath(Path().apply { moveTo(x + s, y); lineTo(x + s, y + s); lineTo(cx, cy); close() }, LudoYellow)
    drawPath(Path().apply { moveTo(x, y + s); lineTo(cx, cy); lineTo(x + s, y + s); close() }, LudoBlue)

    drawLine(Color.White.copy(alpha = 0.75f), Offset(x, y), Offset(x + s, y + s), strokeWidth = 2.2f)
    drawLine(Color.White.copy(alpha = 0.75f), Offset(x + s, y), Offset(x, y + s), strokeWidth = 2.2f)
    drawRect(color = AntiqueGold, topLeft = Offset(x, y), size = Size(s, s), style = Stroke(width = 3.5f))
}

/**
 * Iconic sculpted 3D teardrop location-pin Ludo pawn with metallic body & jewel orb.
 */
private fun DrawScope.drawTeardropPawn(
    baseCenter: Offset,
    unit: Float,
    color: LudoColor,
    hopElevation: Float,
    isMovable: Boolean,
    pulse: Float
) {
    val bounceScale = if (isMovable) 1.0f + pulse * 0.14f else 1.0f
    val headR = unit * 0.37f * bounceScale
    val pinTipY = baseCenter.y + unit * 0.14f - hopElevation - (if (isMovable) pulse * unit * 0.14f else 0f)
    val headY = pinTipY - unit * 0.56f * bounceScale
    val cx = baseCenter.x

    // Pulsing golden ring on ground for legal movable pawns
    if (isMovable) {
        drawCircle(
            color = GoldBright.copy(alpha = 0.55f + pulse * 0.4f),
            radius = unit * (0.50f + pulse * 0.16f),
            center = baseCenter,
            style = Stroke(width = unit * 0.12f)
        )
        drawCircle(
            color = color.light.copy(alpha = 0.35f),
            radius = unit * 0.48f,
            center = baseCenter
        )
    }

    // Ground contact shadow
    val shadowFactor = (1f - hopElevation / (unit * 3.5f)).coerceIn(0.42f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.35f * shadowFactor),
        topLeft = Offset(cx - unit * 0.28f * shadowFactor, baseCenter.y - unit * 0.04f),
        size = Size(unit * 0.56f * shadowFactor, unit * 0.24f * shadowFactor)
    )

    // Outer white-silver sculpted teardrop pin
    val pinPath = Path().apply {
        moveTo(cx, pinTipY)
        cubicTo(
            cx - headR * 1.18f, pinTipY - headR * 0.65f,
            cx - headR * 1.12f, headY - headR * 0.96f,
            cx, headY - headR * 1.04f
        )
        cubicTo(
            cx + headR * 1.12f, headY - headR * 0.96f,
            cx + headR * 1.18f, pinTipY - headR * 0.65f,
            cx, pinTipY
        )
        close()
    }

    drawPath(
        path = pinPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFD6DFEE), Color.White, Color(0xFFB5C2D9)),
            startX = cx - headR,
            endX = cx + headR
        )
    )
    drawPath(
        path = pinPath,
        color = Color(0xFF28344B),
        style = Stroke(width = (unit * 0.055f).coerceAtLeast(1.8f))
    )

    // Vibrant glossy jewel orb inside teardrop head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.light, color.main, color.dark),
            center = Offset(cx - headR * 0.24f, headY - headR * 0.26f),
            radius = headR * 0.95f
        ),
        radius = headR * 0.64f,
        center = Offset(cx, headY)
    )
    drawCircle(
        color = color.dark.copy(alpha = 0.72f),
        radius = headR * 0.64f,
        center = Offset(cx, headY),
        style = Stroke(width = (unit * 0.04f).coerceAtLeast(1.2f))
    )
    // Specular gloss highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = headR * 0.19f,
        center = Offset(cx - headR * 0.22f, headY - headR * 0.24f)
    )
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, strokeColor: Color, fillColor: Color) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-PI / 2.0) + (i * PI / 5.0)
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, fillColor)
    drawPath(path, strokeColor, style = Stroke(width = 2.0f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHomeArrow(x: Float, y: Float, cell: Float, angleDeg: Float, color: Color) {
    val half = cell * 0.24f
    val shaft = cell * 0.18f
    when (angleDeg.toInt()) {
        0 -> {
            drawLine(color, Offset(x - shaft, y), Offset(x + shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x, y - half * 0.7f), Offset(x + shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x, y + half * 0.7f), Offset(x + shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        90 -> {
            drawLine(color, Offset(x, y - shaft), Offset(x, y + shaft), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x - half * 0.7f, y), Offset(x, y + shaft), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x + half * 0.7f, y), Offset(x, y + shaft), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        180 -> {
            drawLine(color, Offset(x + shaft, y), Offset(x - shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x, y - half * 0.7f), Offset(x - shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x, y + half * 0.7f), Offset(x - shaft, y), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        else -> {
            drawLine(color, Offset(x, y + shaft), Offset(x, y - shaft), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x - half * 0.7f, y), Offset(x, y - shaft), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(x + half * 0.7f, y), Offset(x, y - shaft), strokeWidth = 4f, cap = StrokeCap.Round)
        }
    }
}

private fun stackOffset(index: Int, count: Int, spread: Float): Offset = when (count) {
    2 -> if (index == 0) Offset(-spread, 0f) else Offset(spread, 0f)
    3 -> when (index) {
        0 -> Offset(0f, -spread * 0.8f)
        1 -> Offset(-spread, spread * 0.5f)
        else -> Offset(spread, spread * 0.5f)
    }
    4 -> when (index) {
        0 -> Offset(-spread, -spread * 0.6f)
        1 -> Offset(spread, -spread * 0.6f)
        2 -> Offset(-spread, spread * 0.6f)
        else -> Offset(spread, spread * 0.6f)
    }
    else -> Offset.Zero
}

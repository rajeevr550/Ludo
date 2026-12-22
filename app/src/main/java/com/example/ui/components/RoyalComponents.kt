package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoColor
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CreamText
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.GoldBright
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unique tilted geometric Ludo-board mosaic backdrop in Midnight Sapphire & Gold.
 */
@Composable
fun RoyalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF14387A),
                        EmeraldVelvet,
                        EmeraldDeep,
                        Color(0xFF050E21)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft diagonal spotlight glow behind center board
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2860C2).copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = center
            )

            // Subtle tilted geometric board mosaic (inspired by classic tabletop wallpaper)
            rotate(degrees = -22f, pivot = center) {
                val tile = size.minDimension * 0.24f
                val startX = -size.maxDimension * 0.6f
                val startY = -size.maxDimension * 0.6f
                val cols = ((size.maxDimension * 2.2f) / tile).toInt() + 1
                val rows = ((size.maxDimension * 2.2f) / tile).toInt() + 1

                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val x = startX + c * tile
                        val y = startY + r * tile
                        val pattern = (r * 3 + c * 5) % 4
                        val tint = when (pattern) {
                            0 -> Color(0xFF3E78D8).copy(alpha = 0.11f)
                            1 -> Color(0xFF19428A).copy(alpha = 0.13f)
                            2 -> Color(0xFFF3C653).copy(alpha = 0.045f)
                            else -> Color(0xFF0B2559).copy(alpha = 0.14f)
                        }
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(x + 6f, y + 6f),
                            size = Size(tile - 12f, tile - 12f),
                            cornerRadius = CornerRadius(18f, 18f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.04f),
                            topLeft = Offset(x + 6f, y + 6f),
                            size = Size(tile - 12f, tile - 12f),
                            cornerRadius = CornerRadius(18f, 18f),
                            style = Stroke(width = 1.5f)
                        )

                        // Alternate subtle 4-pip squares & star emblems in the mosaic
                        val cx = x + tile / 2f
                        val cy = y + tile / 2f
                        if ((r + c) % 3 == 0) {
                            val d = tile * 0.17f
                            val pipR = tile * 0.075f
                            val pipColor = Color.White.copy(alpha = 0.07f)
                            drawCircle(pipColor, pipR, Offset(cx - d, cy - d))
                            drawCircle(pipColor, pipR, Offset(cx + d, cy - d))
                            drawCircle(pipColor, pipR, Offset(cx - d, cy + d))
                            drawCircle(pipColor, pipR, Offset(cx + d, cy + d))
                        } else if ((r + c) % 3 == 1) {
                            drawMiniStar(Offset(cx, cy), tile * 0.16f, Color(0xFFF3C653).copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize(), content = content)
    }
}

private fun DrawScope.drawMiniStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-PI / 2.0) + (i * PI / 5.0)
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = 2f))
}

@Composable
fun GoldTrimCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AntiqueGold.copy(alpha = 0.48f),
    containerColor: Color = EmeraldCard.copy(alpha = 0.90f),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = 8.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun ColorTokenBadge(
    color: LudoColor,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    TeardropPinBadge(color = color, size = size, modifier = modifier)
}

/**
 * Iconic sculpted teardrop Ludo pin icon used inside dice pods & player badges.
 */
@Composable
fun TeardropPinBadge(
    color: LudoColor,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val headY = h * 0.38f
        val headR = w * 0.34f

        // Soft shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = headR * 0.52f,
            center = Offset(cx, h * 0.91f)
        )

        // Outer metallic silver-white teardrop body
        val pinPath = Path().apply {
            moveTo(cx, h * 0.92f)
            cubicTo(
                cx - headR * 1.15f, h * 0.62f,
                cx - headR * 1.08f, headY - headR * 0.95f,
                cx, headY - headR
            )
            cubicTo(
                cx + headR * 1.08f, headY - headR * 0.95f,
                cx + headR * 1.15f, h * 0.62f,
                cx, h * 0.92f
            )
            close()
        }
        drawPath(
            path = pinPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White, Color(0xFFE6ECF7), Color(0xFFBAC6DC))
            )
        )
        drawPath(
            path = pinPath,
            color = Color(0xFF2B3A57),
            style = Stroke(width = w * 0.055f)
        )

        // Vibrant jewel spherical core inside the teardrop
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.light, color.main, color.dark),
                center = Offset(cx - headR * 0.25f, headY - headR * 0.25f),
                radius = headR * 0.95f
            ),
            radius = headR * 0.66f,
            center = Offset(cx, headY)
        )
        drawCircle(
            color = color.dark.copy(alpha = 0.7f),
            radius = headR * 0.66f,
            center = Offset(cx, headY),
            style = Stroke(width = w * 0.04f)
        )
        // Specular gloss dot
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = headR * 0.20f,
            center = Offset(cx - headR * 0.22f, headY - headR * 0.22f)
        )
    }
}

@Composable
fun InitialAvatar(
    name: String,
    accentColor: Color = AntiqueGold,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "R"
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.2f),
        border = BorderStroke(1.5.dp, accentColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = CreamText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    backgroundColor: Color = AntiqueGold.copy(alpha = 0.2f),
    textColor: Color = GoldBright,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

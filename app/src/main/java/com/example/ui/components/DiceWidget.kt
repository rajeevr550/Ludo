package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoColor
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.PodTrayBottom
import com.example.ui.theme.PodTrayTop

/**
 * Corner Dice Pod attached directly above/below each Ludo quadrant:
 * - Pin icon + recessed frosted dice tray framed in champagne gold
 * - Animated bouncing golden pointer arrow pointing at the active player's die
 */
@Composable
fun DicePod(
    color: LudoColor,
    isLeftSide: Boolean,
    isSeatOccupied: Boolean,
    isActiveTurn: Boolean,
    face: Int,
    isRolling: Boolean,
    canTapToRoll: Boolean,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pod_arrow")
    val arrowBounce by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_bounce"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isLeftSide) Arrangement.Start else Arrangement.End
    ) {
        if (!isLeftSide && isActiveTurn && canTapToRoll) {
            PointerArrow(pointsRight = true, modifier = Modifier.offset(x = arrowBounce.dp))
            Spacer(Modifier.width(4.dp))
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            shadowElevation = if (isActiveTurn) 10.dp else 4.dp,
            border = BorderStroke(
                width = if (isActiveTurn) 2.2.dp else 1.4.dp,
                brush = Brush.linearGradient(
                    if (isActiveTurn) listOf(GoldBright, AntiqueGold, GoldDark)
                    else listOf(AntiqueGold.copy(alpha = 0.65f), GoldDark.copy(alpha = 0.55f))
                )
            ),
            modifier = Modifier
                .height(64.dp)
                .graphicsLayer { alpha = if (isSeatOccupied) 1f else 0.35f }
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            if (isActiveTurn) listOf(Color(0xFF1F4E9A), Color(0xFF102E61))
                            else listOf(Color(0xFF12366E), Color(0xFF0A2045))
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLeftSide) {
                    TeardropPinBadge(color = color, size = 34.dp)
                }

                // Recessed Dice Tray Box
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isActiveTurn) listOf(PodTrayTop, PodTrayBottom)
                                else listOf(Color(0xFFD8D0D5), Color(0xFFB7AEB5))
                            )
                        )
                        .border(
                            width = if (canTapToRoll) 2.dp else 1.2.dp,
                            color = if (canTapToRoll) GoldBright.copy(alpha = glowPulse) else Color(0xFF6B5C63).copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    if (isActiveTurn && isSeatOccupied) {
                        DiceWidget(
                            face = face,
                            isRolling = isRolling,
                            isInteractive = canTapToRoll,
                            accentColor = color,
                            size = 44.dp,
                            onRoll = onRoll
                        )
                    }
                }

                if (!isLeftSide) {
                    TeardropPinBadge(color = color, size = 34.dp)
                }
            }
        }

        if (isLeftSide && isActiveTurn && canTapToRoll) {
            Spacer(Modifier.width(4.dp))
            PointerArrow(pointsRight = false, modifier = Modifier.offset(x = (-arrowBounce).dp))
        }
    }
}

@Composable
private fun PointerArrow(pointsRight: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(28.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (pointsRight) {
                moveTo(w * 0.1f, h * 0.30f)
                lineTo(w * 0.52f, h * 0.30f)
                lineTo(w * 0.52f, h * 0.08f)
                lineTo(w * 0.95f, h * 0.50f)
                lineTo(w * 0.52f, h * 0.92f)
                lineTo(w * 0.52f, h * 0.70f)
                lineTo(w * 0.1f, h * 0.70f)
            } else {
                moveTo(w * 0.9f, h * 0.30f)
                lineTo(w * 0.48f, h * 0.30f)
                lineTo(w * 0.48f, h * 0.08f)
                lineTo(w * 0.05f, h * 0.50f)
                lineTo(w * 0.48f, h * 0.92f)
                lineTo(w * 0.48f, h * 0.70f)
                lineTo(w * 0.9f, h * 0.70f)
            }
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(listOf(GoldBright, Color(0xFFFF9800)))
        )
        drawPath(
            path = path,
            color = Color(0xFF703B00),
            style = Stroke(width = 2.2f)
        )
    }
}

@Composable
fun DiceWidget(
    face: Int,
    isRolling: Boolean,
    isInteractive: Boolean,
    accentColor: LudoColor,
    size: Dp = 44.dp,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val infinite = rememberInfiniteTransition(label = "dice_glow")

    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dice_spin"
    )
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 1.2f else if (isInteractive) 1.03f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dice_scale"
    )

    val safeFace = face.coerceIn(1, 6)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size + 6.dp)
            .semantics {
                contentDescription = if (isInteractive) "Roll dice, showing $safeFace" else "Dice showing $safeFace"
            }
            .testTag("dice_roll_button")
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = isInteractive && !isRolling,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = GoldBright)
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRoll()
            }
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (isRolling) spin else 0f
                }
                .shadow(elevation = if (isRolling) 10.dp else 5.dp, shape = RoundedCornerShape(9.dp))
                .clip(RoundedCornerShape(9.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.White, Color(0xFFECEEF4), Color(0xFFD5DAE6))
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = if (isInteractive) Color.White else Color(0xFF9EA7B8),
                    shape = RoundedCornerShape(9.dp)
                )
                .padding(5.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val pipR = w * 0.145f
                val pipColor = if (safeFace == 6 || safeFace == 1) Color(0xFF1A1E28) else accentColor.dark

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.6f),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val l = w * 0.22f
                val r = w * 0.78f
                val c = w * 0.50f
                val t = h * 0.22f
                val b = h * 0.78f
                val m = h * 0.50f

                val pips = when (safeFace) {
                    1 -> listOf(Offset(c, m))
                    2 -> listOf(Offset(l, t), Offset(r, b))
                    3 -> listOf(Offset(l, t), Offset(c, m), Offset(r, b))
                    4 -> listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
                    5 -> listOf(Offset(l, t), Offset(r, t), Offset(c, m), Offset(l, b), Offset(r, b))
                    else -> listOf(Offset(l, t), Offset(r, t), Offset(l, m), Offset(r, m), Offset(l, b), Offset(r, b))
                }
                pips.forEach { p ->
                    drawCircle(color = pipColor, radius = pipR, center = p)
                }
            }
        }
    }
}

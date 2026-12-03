package com.soundscene.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.ElectricBlueDeep
import com.soundscene.app.ui.theme.TextWhite
import kotlin.math.sin

/**
 * Original SoundScene emblem combining concentric acoustic waves
 * with a sleek cinema aperture/play motif.
 */
@Composable
fun SoundSceneLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "SoundScene Logo" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        // Subtle dark circular backdrop
        drawCircle(
            color = Color(0xFF101B30),
            radius = w * 0.46f,
            center = center
        )

        // Outer electric blue cinema ring
        drawCircle(
            brush = Brush.linearGradient(listOf(ElectricBlue, CyanAccent)),
            radius = w * 0.44f,
            center = center,
            style = Stroke(width = w * 0.075f)
        )

        // Acoustic wave arcs
        drawArc(
            color = CyanAccent,
            startAngle = 138f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )
        drawArc(
            color = ElectricBlue,
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )

        // Cinema play triangle
        val playPath = Path().apply {
            moveTo(w * 0.43f, h * 0.34f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.43f, h * 0.66f)
            close()
        }
        drawPath(path = playPath, color = TextWhite)

        // Acoustic bar accent
        drawRoundRect(
            color = CyanAccent,
            topLeft = Offset(w * 0.32f, h * 0.41f),
            size = Size(w * 0.055f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
    }
}

/**
 * Controlled glowing circular recognition button with multi-ring listening animation.
 */
@Composable
fun RecognitionOrbButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.28f else 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 850 else 2100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val secondaryRingScale by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = if (isActive) 1.42f else 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 1150 else 2400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_secondary_scale"
    )
    val outerAlpha by infiniteTransition.animateFloat(
        initialValue = if (isActive) 0.46f else 0.24f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 850 else 2100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_alpha"
    )

    Box(
        modifier = modifier.size(size * 1.44f),
        contentAlignment = Alignment.Center
    ) {
        // Outer subtle listening wave ring
        Box(
            modifier = Modifier
                .size(size * 1.24f)
                .scale(secondaryRingScale)
                .clip(CircleShape)
                .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = CyanAccent.copy(alpha = outerAlpha * 0.7f),
                    shape = CircleShape
                )
        )

        // Controlled radial electric-blue halo
        Box(
            modifier = Modifier
                .size(size * 1.18f)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = outerAlpha),
                            CyanAccent.copy(alpha = outerAlpha * 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Crisp inner halo ring
        Box(
            modifier = Modifier
                .size(size * 1.08f)
                .clip(CircleShape)
                .background(ElectricBlue.copy(alpha = 0.14f))
                .border(
                    width = 1.dp,
                    color = CyanAccent.copy(alpha = if (isActive) 0.55f else 0.26f),
                    shape = CircleShape
                )
        )

        // Tactile elevated primary orb
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (isActive) 22.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = ElectricBlue,
                    spotColor = CyanAccent
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(ElectricBlue, ElectricBlueDeep)
                    )
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                CyanAccent.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = TextWhite,
                    modifier = Modifier.size(size * 0.38f)
                )
            }
        }
    }
}

/**
 * Smooth animated electric-blue and cyan acoustic waveform visualizer.
 */
@Composable
fun WaveformVisualizer(
    amplitude: Float,
    isListening: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 26
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Row(
        modifier = modifier.height(58.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val centerIndex = (barCount - 1) / 2f
        for (i in 0 until barCount) {
            val distanceFactor = 1f - (kotlin.math.abs(i - centerIndex) / (centerIndex + 1f)) * 0.45f
            val targetFactor = if (isListening) {
                val wave = (sin(phase + i * 0.42f) + 1f) / 2f
                ((0.20f + amplitude * 0.80f * (0.35f + 0.65f * wave)) * distanceFactor)
                    .coerceIn(0.14f, 1f)
            } else {
                (0.18f * distanceFactor).coerceIn(0.12f, 0.26f)
            }
            val barHeight by animateDpAsState(
                targetValue = 52.dp * targetFactor,
                animationSpec = tween(durationMillis = 120),
                label = "bar_$i"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = if (i % 3 == 0) {
                                listOf(CyanAccent, ElectricBlue)
                            } else {
                                listOf(ElectricBlue, ElectricBlueDeep)
                            }
                        )
                    )
            )
        }
    }
}

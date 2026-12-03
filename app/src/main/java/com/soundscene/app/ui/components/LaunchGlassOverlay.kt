package com.soundscene.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundscene.app.ui.theme.CoolGrey
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.NavyBackground
import com.soundscene.app.ui.theme.NavySurface
import com.soundscene.app.ui.theme.TextWhite
import kotlinx.coroutines.delay

private data class GlassShardSpec(
    val points: List<Pair<Float, Float>>,
    val dxDp: Float,
    val dyDp: Float,
    val rotateDeg: Float,
    val targetScale: Float
)

private data class BrandLetterSpec(
    val glyph: String,
    val isAccent: Boolean,
    val patternIdx: Int,
    val biasXDp: Float,
    val biasYDp: Float
)

private val BackdropShardSpecs = listOf(
    GlassShardSpec(
        points = listOf(0f to 0f, 0.36f to 0f, 0.42f to 0.34f, 0.20f to 0.40f, 0f to 0.30f),
        dxDp = -185f, dyDp = -175f, rotateDeg = -36f, targetScale = 0.76f
    ),
    GlassShardSpec(
        points = listOf(0.36f to 0f, 0.67f to 0f, 0.58f to 0.32f, 0.49f to 0.47f, 0.42f to 0.34f),
        dxDp = 14f, dyDp = -215f, rotateDeg = 18f, targetScale = 0.80f
    ),
    GlassShardSpec(
        points = listOf(0.67f to 0f, 1f to 0f, 1f to 0.32f, 0.76f to 0.38f, 0.58f to 0.32f),
        dxDp = 190f, dyDp = -180f, rotateDeg = 40f, targetScale = 0.75f
    ),
    GlassShardSpec(
        points = listOf(0f to 0.30f, 0.20f to 0.40f, 0.31f to 0.50f, 0.16f to 0.60f, 0f to 0.65f),
        dxDp = -215f, dyDp = -20f, rotateDeg = -44f, targetScale = 0.72f
    ),
    GlassShardSpec(
        points = listOf(0.20f to 0.40f, 0.42f to 0.34f, 0.49f to 0.47f, 0.31f to 0.50f),
        dxDp = -130f, dyDp = -90f, rotateDeg = -30f, targetScale = 0.84f
    ),
    GlassShardSpec(
        points = listOf(0.58f to 0.32f, 0.76f to 0.38f, 0.69f to 0.50f, 0.49f to 0.47f),
        dxDp = 134f, dyDp = -85f, rotateDeg = 32f, targetScale = 0.84f
    ),
    GlassShardSpec(
        points = listOf(0.76f to 0.38f, 1f to 0.32f, 1f to 0.64f, 0.82f to 0.58f, 0.69f to 0.50f),
        dxDp = 220f, dyDp = -12f, rotateDeg = 46f, targetScale = 0.72f
    ),
    GlassShardSpec(
        points = listOf(0.31f to 0.50f, 0.49f to 0.47f, 0.44f to 0.65f, 0.23f to 0.61f),
        dxDp = -115f, dyDp = 100f, rotateDeg = -34f, targetScale = 0.82f
    ),
    GlassShardSpec(
        points = listOf(0.49f to 0.47f, 0.69f to 0.50f, 0.74f to 0.62f, 0.56f to 0.66f),
        dxDp = 122f, dyDp = 108f, rotateDeg = 36f, targetScale = 0.82f
    ),
    GlassShardSpec(
        points = listOf(0f to 0.65f, 0.23f to 0.61f, 0.32f to 0.84f, 0f to 1f),
        dxDp = -185f, dyDp = 190f, rotateDeg = -50f, targetScale = 0.72f
    ),
    GlassShardSpec(
        points = listOf(0.23f to 0.61f, 0.44f to 0.65f, 0.51f to 0.78f, 0.43f to 1f, 0f to 1f, 0.32f to 0.84f),
        dxDp = -76f, dyDp = 225f, rotateDeg = -25f, targetScale = 0.76f
    ),
    GlassShardSpec(
        points = listOf(0.44f to 0.65f, 0.56f to 0.66f, 0.72f to 0.85f, 1f to 1f, 0.43f to 1f, 0.51f to 0.78f),
        dxDp = 82f, dyDp = 230f, rotateDeg = 28f, targetScale = 0.75f
    ),
    GlassShardSpec(
        points = listOf(0.56f to 0.66f, 0.74f to 0.62f, 0.82f to 0.58f, 1f to 0.64f, 1f to 1f, 0.72f to 0.85f),
        dxDp = 200f, dyDp = 190f, rotateDeg = 48f, targetScale = 0.72f
    )
)

private val LogoShardSpecs = listOf(
    GlassShardSpec(
        points = listOf(0f to 0f, 0.58f to 0f, 0.48f to 0.52f, 0f to 0.44f),
        dxDp = -95f, dyDp = -115f, rotateDeg = -48f, targetScale = 0.85f
    ),
    GlassShardSpec(
        points = listOf(0.58f to 0f, 1f to 0f, 1f to 0.54f, 0.48f to 0.52f),
        dxDp = 105f, dyDp = -105f, rotateDeg = 42f, targetScale = 0.85f
    ),
    GlassShardSpec(
        points = listOf(0f to 0.44f, 0.48f to 0.52f, 0.44f to 1f, 0f to 1f),
        dxDp = -110f, dyDp = 65f, rotateDeg = -62f, targetScale = 0.82f
    ),
    GlassShardSpec(
        points = listOf(0.48f to 0.52f, 1f to 0.54f, 1f to 1f, 0.44f to 1f),
        dxDp = 98f, dyDp = 78f, rotateDeg = 56f, targetScale = 0.82f
    )
)

private val LetterShardPatterns: List<List<GlassShardSpec>> = listOf(
    listOf(
        GlassShardSpec(listOf(0f to 0f, 0.64f to 0f, 0.44f to 0.48f, 0f to 0.42f), -115f, -135f, -54f, 0.82f),
        GlassShardSpec(listOf(0.64f to 0f, 1f to 0f, 1f to 0.56f, 0.44f to 0.48f), 92f, -145f, 46f, 0.84f),
        GlassShardSpec(listOf(0f to 0.42f, 0.44f to 0.48f, 0.52f to 1f, 0f to 1f), -125f, 120f, -68f, 0.78f),
        GlassShardSpec(listOf(0.44f to 0.48f, 1f to 0.56f, 1f to 1f, 0.52f to 1f), 118f, 135f, 64f, 0.80f)
    ),
    listOf(
        GlassShardSpec(listOf(0f to 0f, 0.48f to 0f, 0.54f to 0.55f, 0f to 0.62f), -95f, -110f, -42f, 0.85f),
        GlassShardSpec(listOf(0.48f to 0f, 1f to 0f, 1f to 0.38f, 0.54f to 0.55f), 120f, -128f, 58f, 0.82f),
        GlassShardSpec(listOf(0.54f to 0.55f, 1f to 0.38f, 1f to 1f, 0.42f to 1f), 132f, 115f, 72f, 0.78f),
        GlassShardSpec(listOf(0f to 0.62f, 0.54f to 0.55f, 0.42f to 1f, 0f to 1f), -72f, 155f, -52f, 0.80f)
    ),
    listOf(
        GlassShardSpec(listOf(0f to 0f, 1f to 0f, 0.66f to 0.42f, 0.28f to 0.36f), 15f, -165f, 24f, 0.84f),
        GlassShardSpec(listOf(0f to 0f, 0.28f to 0.36f, 0.46f to 0.68f, 0f to 1f), -145f, 42f, -74f, 0.80f),
        GlassShardSpec(listOf(1f to 0f, 1f to 1f, 0.56f to 0.72f, 0.66f to 0.42f), 148f, 38f, 68f, 0.80f),
        GlassShardSpec(listOf(0.28f to 0.36f, 0.66f to 0.42f, 0.56f to 0.72f, 1f to 1f, 0f to 1f, 0.46f to 0.68f), -18f, 170f, -34f, 0.78f)
    ),
    listOf(
        GlassShardSpec(listOf(0f to 0f, 0.54f to 0f, 0.34f to 0.50f, 0f to 0.46f), -110f, -148f, -62f, 0.82f),
        GlassShardSpec(listOf(0.54f to 0f, 1f to 0f, 1f to 0.50f, 0.62f to 0.46f, 0.34f to 0.50f), 115f, -118f, 52f, 0.84f),
        GlassShardSpec(listOf(0f to 0.46f, 0.34f to 0.50f, 0.62f to 0.46f, 0.40f to 1f, 0f to 1f), -95f, 142f, -48f, 0.80f),
        GlassShardSpec(listOf(0.62f to 0.46f, 1f to 0.50f, 1f to 1f, 0.40f to 1f), 135f, 148f, 76f, 0.78f)
    )
)

private val BrandLetters = listOf(
    BrandLetterSpec("S", isAccent = false, patternIdx = 0, biasXDp = -95f, biasYDp = -20f),
    BrandLetterSpec("o", isAccent = false, patternIdx = 1, biasXDp = -70f, biasYDp = 12f),
    BrandLetterSpec("u", isAccent = false, patternIdx = 2, biasXDp = -48f, biasYDp = -18f),
    BrandLetterSpec("n", isAccent = false, patternIdx = 3, biasXDp = -26f, biasYDp = 14f),
    BrandLetterSpec("d", isAccent = false, patternIdx = 0, biasXDp = -8f, biasYDp = -14f),
    BrandLetterSpec("S", isAccent = true, patternIdx = 2, biasXDp = 12f, biasYDp = 16f),
    BrandLetterSpec("c", isAccent = true, patternIdx = 3, biasXDp = 34f, biasYDp = -16f),
    BrandLetterSpec("e", isAccent = true, patternIdx = 1, biasXDp = 56f, biasYDp = 14f),
    BrandLetterSpec("n", isAccent = true, patternIdx = 0, biasXDp = 78f, biasYDp = -18f),
    BrandLetterSpec("e", isAccent = true, patternIdx = 3, biasXDp = 102f, biasYDp = 12f)
)

/**
 * Full-screen startup animation presenting the "SoundScene" brand mark on tempered dark glass,
 * fracturing across the letters, and shattering both the pane and each individual letter into pieces
 * flying outward in separate directions to reveal the app.
 */
@Composable
fun LaunchGlassOverlay(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 0 = intact, 1 = cracking, 2 = shattering
    var stage by remember { mutableIntStateOf(0) }
    val introAlpha = remember { Animatable(0f) }
    val crackAlpha = remember { Animatable(0f) }
    val shatterProgress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val burstEasing = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }

    LaunchedEffect(Unit) {
        introAlpha.animateTo(1f, animationSpec = tween(420))
        delay(230)
        stage = 1
        crackAlpha.animateTo(1f, animationSpec = tween(160))
        delay(170)
        stage = 2
        shatterProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 980, easing = burstEasing)
        )
        onComplete()
    }

    val p = shatterProgress.value
    val backdropAlpha = (1f - (p * 1.6f)).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Backing dark canvas that dissolves as shards scatter
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(backdropAlpha)
                .background(NavyBackground)
        )

        // Layer 1: Shattering outer tempered glass pane shards
        BackdropShardSpecs.forEach { shard ->
            val shape = remember(shard) {
                GenericShape { size, _ ->
                    shard.points.forEachIndexed { idx, (nx, ny) ->
                        val px = size.width * nx
                        val py = size.height * ny
                        if (idx == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
            }

            val dxPx = with(density) { (shard.dxDp * p).dp.toPx() }
            val dyPx = with(density) { ((shard.dyDp + 85f) * p).dp.toPx() }
            val currentScale = 1f + (shard.targetScale - 1f) * p

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = dxPx
                        translationY = dyPx
                        rotationZ = shard.rotateDeg * p
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = (1f - p).coerceIn(0f, 1f)
                    }
                    .clip(shape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ElectricBlue.copy(alpha = 0.22f),
                                NavySurface.copy(alpha = 0.94f),
                                NavyBackground.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val edgePath = Path().apply {
                        shard.points.forEachIndexed { idx, (nx, ny) ->
                            val px = size.width * nx
                            val py = size.height * ny
                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(
                        path = edgePath,
                        color = CyanAccent.copy(alpha = 0.30f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
        }

        // Layer 2: Shattering Emblem + Per-Letter Fractured "SoundScene" Wordmark
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(introAlpha.value)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 4-piece shattering emblem
            Box(modifier = Modifier.size(68.dp)) {
                LogoShardSpecs.forEach { shard ->
                    val shape = remember(shard) {
                        GenericShape { size, _ ->
                            shard.points.forEachIndexed { idx, (nx, ny) ->
                                val px = size.width * nx
                                val py = size.height * ny
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                    }
                    val dxPx = with(density) { (shard.dxDp * p).dp.toPx() }
                    val dyPx = with(density) { ((shard.dyDp + 45f) * p).dp.toPx() }
                    val currentScale = 1f + (shard.targetScale - 1f) * p

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                translationX = dxPx
                                translationY = dyPx
                                rotationZ = shard.rotateDeg * p
                                scaleX = currentScale
                                scaleY = currentScale
                                alpha = (1f - p).coerceIn(0f, 1f)
                            }
                            .clip(shape),
                        contentAlignment = Alignment.Center
                    ) {
                        SoundSceneLogo(size = 68.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Per-letter shattering wordmark: every letter breaks into 4 flying pieces
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLetters.forEach { letter ->
                    val pieces = LetterShardPatterns[letter.patternIdx]
                    val glyphColor = if (letter.isAccent) CyanAccent else TextWhite

                    Box {
                        // Invisible baseline glyph establishes exact letter bounds & kerning
                        Text(
                            text = letter.glyph,
                            color = Color.Transparent,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        pieces.forEach { piece ->
                            val pieceShape = remember(piece) {
                                GenericShape { size, _ ->
                                    piece.points.forEachIndexed { idx, (nx, ny) ->
                                        val px = size.width * nx
                                        val py = size.height * ny
                                        if (idx == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                            }
                            val dxPx = with(density) { ((piece.dxDp + letter.biasXDp) * p).dp.toPx() }
                            val dyPx = with(density) { ((piece.dyDp + letter.biasYDp + 55f) * p).dp.toPx() }
                            val currentScale = 1f + (piece.targetScale - 1f) * p

                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        translationX = dxPx
                                        translationY = dyPx
                                        rotationZ = piece.rotateDeg * p
                                        scaleX = currentScale
                                        scaleY = currentScale
                                        alpha = (1f - p).coerceIn(0f, 1f)
                                    }
                                    .clip(pieceShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter.glyph,
                                    color = glyphColor,
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Music & Cinema Recognition",
                color = CoolGrey,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.graphicsLayer {
                    translationY = with(density) { (42f * p).dp.toPx() }
                    alpha = (1f - p * 1.8f).coerceIn(0f, 1f)
                }
            )
        }

        // Radial fracture web across the pane and letters during impact
        if (stage >= 1) {
            val lineAlpha = (crackAlpha.value * (1f - p * 2.2f)).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.50f
                val cy = size.height * 0.48f
                val vertices = BackdropShardSpecs.flatMap { it.points }
                vertices.forEach { (nx, ny) ->
                    drawLine(
                        color = Color(0xFFE6F4FF).copy(alpha = lineAlpha * 0.85f),
                        start = Offset(cx, cy),
                        end = Offset(size.width * nx, size.height * ny),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = CyanAccent.copy(alpha = lineAlpha * 0.7f),
                    radius = (24.dp.toPx() + 90.dp.toPx() * p),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        if (stage < 2) {
            TextButton(
                onClick = onComplete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 12.dp)
            ) {
                Text(text = "Skip", color = CoolGrey, fontSize = 13.sp)
            }
        }
    }
}

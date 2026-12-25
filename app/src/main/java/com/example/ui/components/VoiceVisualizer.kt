package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.engine.AssistantMode
import com.example.ui.theme.IshaBlue
import com.example.ui.theme.IshaCyan
import com.example.ui.theme.IshaError
import com.example.ui.theme.IshaPurple
import com.example.ui.theme.IshaVioletBright
import com.example.ui.theme.IshaVoid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Native Jetpack Compose Canvas energy orb reacting smoothly to actual AssistantMode
 * and live microphone RMS audio level. No static images used.
 */
@Composable
fun VoiceVisualizer(
    mode: AssistantMode,
    audioLevel: Float,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "isha_orb")

    val slowOrbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_orbit"
    )
    val midOrbit by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mid_orbit"
    )
    val fastOrbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_orbit"
    )
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val smoothedAudio by animateFloatAsState(
        targetValue = if (mode == AssistantMode.LISTENING) audioLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.65f),
        label = "audio_level"
    )

    val speedFactor = when (mode) {
        AssistantMode.IDLE -> 1f
        AssistantMode.LISTENING -> 1.55f + smoothedAudio * 0.9f
        AssistantMode.THINKING -> 2.85f
        AssistantMode.SPEAKING -> 1.9f
        AssistantMode.ERROR -> 0.8f
    }

    val primaryGlowColor = when (mode) {
        AssistantMode.ERROR -> IshaError
        AssistantMode.THINKING -> IshaVioletBright
        else -> IshaCyan
    }
    val secondaryGlowColor = when (mode) {
        AssistantMode.ERROR -> IshaPurple
        AssistantMode.SPEAKING -> IshaVioletBright
        else -> IshaPurple
    }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxSize()
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension
        val baseScale = when (mode) {
            AssistantMode.IDLE -> 0.96f + breathe * 0.05f
            AssistantMode.LISTENING -> 0.98f + breathe * 0.04f + smoothedAudio * 0.14f
            AssistantMode.THINKING -> 0.95f + breathe * 0.08f
            AssistantMode.SPEAKING -> 0.99f + sin(wavePhase * 2f) * 0.045f + cos(wavePhase) * 0.03f
            AssistantMode.ERROR -> 0.94f + breathe * 0.03f
        }
        val orbRadius = minDim * 0.36f * baseScale

        // 1. Deep soft outer ambient aura
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to primaryGlowColor.copy(alpha = if (mode == AssistantMode.IDLE) 0.14f else 0.24f),
                    0.45f to IshaBlue.copy(alpha = 0.12f),
                    0.72f to secondaryGlowColor.copy(alpha = 0.10f),
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = minDim * 0.5f * (0.98f + smoothedAudio * 0.12f)
            ),
            radius = minDim * 0.5f * (0.98f + smoothedAudio * 0.12f),
            center = center
        )

        // 2. Listening reactive ripple halo
        if (mode == AssistantMode.LISTENING) {
            val rippleRadius = orbRadius * (1.18f + smoothedAudio * 0.26f)
            drawCircle(
                color = IshaCyan.copy(alpha = 0.18f + smoothedAudio * 0.35f),
                radius = rippleRadius,
                center = center,
                style = Stroke(width = minDim * (0.008f + smoothedAudio * 0.01f))
            )
            drawCircle(
                color = IshaPurple.copy(alpha = 0.12f + smoothedAudio * 0.22f),
                radius = rippleRadius * 1.1f,
                center = center,
                style = Stroke(width = minDim * 0.004f)
            )
        }

        // 3. Overlapping translucent tilted orbital rings (outer nebula lattice)
        val angle1 = (slowOrbit * speedFactor) % 360f
        val angle2 = (midOrbit * speedFactor) % 360f
        val angle3 = (fastOrbit * if (mode == AssistantMode.THINKING) 1.4f else 0.55f) % 360f

        drawOrbitalEllipse(
            center = center,
            rx = orbRadius * 1.14f,
            ry = orbRadius * 0.94f,
            rotation = angle1,
            strokeWidth = minDim * 0.016f,
            colors = listOf(primaryGlowColor.copy(0.75f), IshaBlue.copy(0.42f), Color.Transparent, secondaryGlowColor.copy(0.68f), primaryGlowColor.copy(0.75f))
        )

        drawOrbitalEllipse(
            center = center,
            rx = orbRadius * 1.09f,
            ry = orbRadius * 0.89f,
            rotation = angle2 + 54f,
            strokeWidth = minDim * 0.013f,
            colors = listOf(secondaryGlowColor.copy(0.8f), Color.Transparent, IshaBlue.copy(0.55f), primaryGlowColor.copy(0.7f), secondaryGlowColor.copy(0.8f))
        )

        drawOrbitalEllipse(
            center = center,
            rx = orbRadius * 1.03f,
            ry = orbRadius * 0.84f,
            rotation = angle1 * -1.1f + 122f,
            strokeWidth = minDim * 0.011f,
            colors = listOf(IshaBlue.copy(0.75f), primaryGlowColor.copy(0.65f), Color.Transparent, secondaryGlowColor.copy(0.5f), IshaBlue.copy(0.75f))
        )

        drawOrbitalEllipse(
            center = center,
            rx = orbRadius * 0.95f,
            ry = orbRadius * 0.8f,
            rotation = angle3 + 18f,
            strokeWidth = minDim * 0.01f,
            colors = listOf(Color.Transparent, primaryGlowColor.copy(0.85f), secondaryGlowColor.copy(0.78f), Color.Transparent)
        )

        // 4. Concentric crisp luminous plasma rings
        rotate(degrees = angle2 * 0.85f, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryGlowColor.copy(0.88f),
                        IshaBlue.copy(0.35f),
                        secondaryGlowColor.copy(0.86f),
                        IshaBlue.copy(0.25f),
                        primaryGlowColor.copy(0.88f)
                    ),
                    center = center
                ),
                radius = orbRadius * 0.94f,
                center = center,
                style = Stroke(width = minDim * 0.0085f),
                blendMode = BlendMode.Plus
            )
        }

        // Dynamic chasing arc segments (highlighted prominently in THINKING mode)
        val arcAlpha = if (mode == AssistantMode.THINKING) 0.95f else 0.62f
        rotate(degrees = angle3 * 1.25f, pivot = center) {
            val arcRadius = orbRadius * 1.02f
            val arcRect = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            drawArc(
                color = primaryGlowColor.copy(alpha = arcAlpha),
                startAngle = 0f,
                sweepAngle = if (mode == AssistantMode.THINKING) 84f else 56f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcRect,
                style = Stroke(width = minDim * 0.014f, cap = StrokeCap.Round),
                blendMode = BlendMode.Plus
            )
            drawArc(
                color = secondaryGlowColor.copy(alpha = arcAlpha),
                startAngle = 180f,
                sweepAngle = if (mode == AssistantMode.THINKING) 96f else 62f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcRect,
                style = Stroke(width = minDim * 0.013f, cap = StrokeCap.Round),
                blendMode = BlendMode.Plus
            )
        }

        // 5. Speaking radial energy wave ring
        if (mode == AssistantMode.SPEAKING || mode == AssistantMode.LISTENING) {
            val waveCount = 48
            val innerWaveR = orbRadius * 0.68f
            val ampFactor = if (mode == AssistantMode.SPEAKING) 0.075f else (0.03f + smoothedAudio * 0.1f)
            for (i in 0 until waveCount) {
                val theta = (i.toFloat() / waveCount) * (2f * PI).toFloat()
                val harmonic = (sin(theta * 6f + wavePhase * 2f) * 0.6f + cos(theta * 3f - wavePhase) * 0.4f)
                val barLen = orbRadius * ampFactor * (0.45f + 0.55f * (harmonic * 0.5f + 0.5f))
                val start = Offset(
                    center.x + cos(theta) * innerWaveR,
                    center.y + sin(theta) * innerWaveR
                )
                val end = Offset(
                    center.x + cos(theta) * (innerWaveR + barLen),
                    center.y + sin(theta) * (innerWaveR + barLen)
                )
                val color = if (i % 2 == 0) primaryGlowColor else secondaryGlowColor
                drawLine(
                    color = color.copy(alpha = 0.68f),
                    start = start,
                    end = end,
                    strokeWidth = minDim * 0.008f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 6. Luminous corona rim around dark void core
        val coreRadius = orbRadius * 0.56f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to IshaVoid.copy(alpha = 0.96f),
                    0.72f to Color(0xFF070B1E).copy(alpha = 0.94f),
                    0.88f to IshaBlue.copy(alpha = 0.45f),
                    0.96f to primaryGlowColor.copy(alpha = 0.72f),
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = coreRadius * 1.38f
            ),
            radius = coreRadius * 1.38f,
            center = center
        )

        // Crisp dark transparent inner center
        drawCircle(
            color = IshaVoid.copy(alpha = 0.9f),
            radius = coreRadius * 0.88f,
            center = center
        )

        // Soft glowing rim encircling center
        rotate(degrees = angle1 * -1.4f, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryGlowColor.copy(alpha = 0.95f),
                        Color.White.copy(alpha = 0.85f),
                        secondaryGlowColor.copy(alpha = 0.9f),
                        IshaBlue.copy(alpha = 0.75f),
                        primaryGlowColor.copy(alpha = 0.95f)
                    ),
                    center = center
                ),
                radius = coreRadius * 0.92f,
                center = center,
                style = Stroke(width = minDim * 0.011f)
            )
        }

        // 7. Inner subtle specular glow ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlowColor.copy(alpha = 0.24f + breathe * 0.1f),
                    secondaryGlowColor.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.28f),
                radius = coreRadius * 0.9f
            ),
            radius = coreRadius * 0.82f,
            center = center
        )

        // 8. Orbiting luminous energy nodes
        val nodeAngles = listOf(angle1 * 1.4f, angle2 * 1.7f + 120f, angle3 + 240f, angle1 * -2f + 45f)
        val nodeRadii = listOf(1.13f, 1.04f, 0.96f, 0.86f)
        nodeAngles.forEachIndexed { idx, deg ->
            val rad = deg * (PI / 180.0)
            val dist = orbRadius * nodeRadii[idx]
            val pos = Offset(
                center.x + (cos(rad) * dist).toFloat(),
                center.y + (sin(rad) * dist * 0.86).toFloat()
            )
            val nodeColor = if (idx % 2 == 0) primaryGlowColor else secondaryGlowColor
            drawCircle(
                color = nodeColor.copy(alpha = 0.35f),
                radius = minDim * 0.022f,
                center = pos,
                blendMode = BlendMode.Plus
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = minDim * 0.007f,
                center = pos
            )
        }
    }
}

private fun DrawScope.drawOrbitalEllipse(
    center: Offset,
    rx: Float,
    ry: Float,
    rotation: Float,
    strokeWidth: Float,
    colors: List<Color>
) {
    rotate(degrees = rotation, pivot = center) {
        val topLeft = Offset(center.x - rx, center.y - ry)
        val ovalSize = Size(rx * 2f, ry * 2f)
        drawOval(
            brush = Brush.sweepGradient(colors = colors, center = center),
            topLeft = topLeft,
            size = ovalSize,
            style = Stroke(width = strokeWidth),
            blendMode = BlendMode.Plus
        )
    }
}

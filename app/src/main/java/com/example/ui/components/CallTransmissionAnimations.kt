package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.model.CallAnimationStyle
import com.example.data.model.TransmissionPhase
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverGrey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders any of LINK's 6 built-in futuristic call transmission Canvas animations.
 * Adapts to [isIncoming] direction, active [phase], and dynamic [accentColor].
 */
@Composable
fun CallTransmissionCanvas(
    style: CallAnimationStyle,
    isIncoming: Boolean,
    phase: TransmissionPhase,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "call_anim_${style.name}")

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_angle",
    )

    val waveProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_progress",
    )

    val hoverOffset by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hover_offset",
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Canvas(modifier = modifier) {
        when (style) {
            CallAnimationStyle.ORBITAL_SATELLITE -> drawOrbitalSatelliteScene(
                isIncoming = isIncoming,
                phase = phase,
                accentColor = accentColor,
                orbitAngle = orbitAngle,
                waveProgress = waveProgress,
                hoverNormalized = hoverOffset,
                pulseAlpha = pulseAlpha,
            )

            CallAnimationStyle.RADAR_SWEEP -> drawRadarSweepScene(
                isIncoming = isIncoming,
                accentColor = accentColor,
                sweepAngle = if (isIncoming) -orbitAngle * 2f else orbitAngle * 2f,
                waveProgress = waveProgress,
                pulseAlpha = pulseAlpha,
            )

            CallAnimationStyle.QUANTUM_CORE -> drawQuantumCoreScene(
                isIncoming = isIncoming,
                accentColor = accentColor,
                orbitAngle = orbitAngle,
                waveProgress = waveProgress,
                pulseAlpha = pulseAlpha,
            )

            CallAnimationStyle.WAVE_MATRIX -> drawWaveMatrixScene(
                isIncoming = isIncoming,
                accentColor = accentColor,
                waveProgress = waveProgress,
                pulseAlpha = pulseAlpha,
            )

            CallAnimationStyle.HEX_GRID_PULSE -> drawHexLatticeScene(
                isIncoming = isIncoming,
                accentColor = accentColor,
                orbitAngle = orbitAngle,
                waveProgress = waveProgress,
                pulseAlpha = pulseAlpha,
            )

            CallAnimationStyle.HYPERSPACE_TUNNEL -> drawWarpTunnelScene(
                isIncoming = isIncoming,
                accentColor = accentColor,
                orbitAngle = orbitAngle,
                waveProgress = waveProgress,
                pulseAlpha = pulseAlpha,
            )
        }
    }
}

private fun DrawScope.drawOrbitalSatelliteScene(
    isIncoming: Boolean,
    phase: TransmissionPhase,
    accentColor: Color,
    orbitAngle: Float,
    waveProgress: Float,
    hoverNormalized: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.44f
    val hoverPx = hoverNormalized * (maxRadius * 0.055f)
    val strokeScale = (maxRadius / 190f).coerceIn(0.45f, 1.4f)

    val ringRadii = listOf(maxRadius * 0.46f, maxRadius * 0.72f, maxRadius)
    ringRadii.forEachIndexed { idx, r ->
        drawCircle(
            color = accentColor.copy(alpha = if (idx == 2) 0.25f else 0.12f),
            radius = r,
            center = center,
            style = Stroke(
                width = (if (idx == 2) 1.5f else 1f) * strokeScale,
                pathEffect = if (idx == 1) PathEffect.dashPathEffect(floatArrayOf(10f * strokeScale, 12f * strokeScale)) else null,
            ),
        )
    }

    rotate(degrees = orbitAngle, pivot = center) {
        drawArc(
            color = accentColor.copy(alpha = 0.8f),
            startAngle = -35f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
            size = Size(maxRadius * 2f, maxRadius * 2f),
            style = Stroke(width = 3.5f * strokeScale, cap = StrokeCap.Round),
        )
        drawArc(
            color = PureWhite.copy(alpha = 0.45f),
            startAngle = 145f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
            size = Size(maxRadius * 2f, maxRadius * 2f),
            style = Stroke(width = 2.5f * strokeScale, cap = StrokeCap.Round),
        )
    }

    rotate(degrees = -orbitAngle * 0.7f, pivot = center) {
        val tickInner = maxRadius * 0.84f
        val tickOuter = maxRadius * 0.91f
        for (deg in 0 until 360 step 30) {
            val rad = deg * PI / 180.0
            val p1 = Offset(
                center.x + (tickInner * cos(rad)).toFloat(),
                center.y + (tickInner * sin(rad)).toFloat(),
            )
            val p2 = Offset(
                center.x + (tickOuter * cos(rad)).toFloat(),
                center.y + (tickOuter * sin(rad)).toFloat(),
            )
            drawLine(
                color = accentColor.copy(alpha = if (deg % 90 == 0) 0.7f else 0.25f),
                start = p1,
                end = p2,
                strokeWidth = (if (deg % 90 == 0) 2.5f else 1.2f) * strokeScale,
            )
        }
    }

    val satellitePos = Offset(center.x, center.y - maxRadius * 0.24f + hoverPx)
    val groundNodePos = Offset(center.x, center.y + maxRadius * 0.52f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.26f * pulseAlpha),
                accentColor.copy(alpha = 0.08f),
                Color.Transparent,
            ),
            center = satellitePos,
            radius = maxRadius * 0.55f,
        ),
        radius = maxRadius * 0.55f,
        center = satellitePos,
    )

    val beamOffset = maxRadius * 0.18f
    val beamStart = if (isIncoming) satellitePos.copy(y = satellitePos.y + beamOffset) else groundNodePos
    val beamEnd = if (isIncoming) groundNodePos else satellitePos.copy(y = satellitePos.y + beamOffset)

    drawLine(
        color = accentColor.copy(alpha = 0.35f),
        start = beamStart,
        end = beamEnd,
        strokeWidth = 2f * strokeScale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * strokeScale, 10f * strokeScale), phase = -waveProgress * 36f),
    )

    val packetY = beamStart.y + (beamEnd.y - beamStart.y) * waveProgress
    drawCircle(
        color = PureWhite,
        radius = 5.5f * strokeScale,
        center = Offset(center.x, packetY),
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.5f),
        radius = 12f * strokeScale,
        center = Offset(center.x, packetY),
    )

    for (i in 0 until 3) {
        val localProgress = (waveProgress + i / 3f) % 1f
        val alpha = (1f - localProgress) * 0.75f
        if (isIncoming) {
            val arcRadius = maxRadius * 0.14f + localProgress * (maxRadius * 0.62f)
            drawArc(
                color = accentColor.copy(alpha = alpha),
                startAngle = 45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(satellitePos.x - arcRadius, satellitePos.y + maxRadius * 0.1f - arcRadius * 0.5f),
                size = Size(arcRadius * 2f, arcRadius * 1.4f),
                style = Stroke(width = 3f * strokeScale, cap = StrokeCap.Round),
            )
        } else {
            val arcRadius = maxRadius * 0.12f + localProgress * (maxRadius * 0.58f)
            drawArc(
                color = accentColor.copy(alpha = alpha),
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(groundNodePos.x - arcRadius, groundNodePos.y - arcRadius * 0.9f),
                size = Size(arcRadius * 2f, arcRadius * 1.4f),
                style = Stroke(width = 3f * strokeScale, cap = StrokeCap.Round),
            )
        }
    }

    drawCircle(
        color = accentColor.copy(alpha = 0.25f),
        radius = 18f * strokeScale,
        center = groundNodePos,
    )
    drawCircle(
        color = PureWhite,
        radius = 6f * strokeScale,
        center = groundNodePos,
    )

    drawSatelliteCraft(
        center = satellitePos,
        scale = (maxRadius / 190f).coerceIn(0.32f, 1.45f),
        accentColor = accentColor,
        beaconAlpha = if (phase == TransmissionPhase.UPLINK_LOCKED || phase == TransmissionPhase.CARRIER_ACTIVE) 1f else pulseAlpha,
    )
}

private fun DrawScope.drawRadarSweepScene(
    isIncoming: Boolean,
    accentColor: Color,
    sweepAngle: Float,
    waveProgress: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.45f
    val s = (maxRadius / 190f).coerceIn(0.4f, 1.4f)

    // Subtle sonar background glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent),
            center = center,
            radius = maxRadius,
        ),
        radius = maxRadius,
        center = center,
    )

    // Concentric range rings
    for (i in 1..4) {
        val r = maxRadius * (i / 4f)
        drawCircle(
            color = accentColor.copy(alpha = if (i == 4) 0.45f else 0.18f),
            radius = r,
            center = center,
            style = Stroke(width = (if (i == 4) 2f else 1.1f) * s),
        )
    }

    // Tactical crosshairs
    drawLine(
        color = accentColor.copy(alpha = 0.2f),
        start = Offset(center.x - maxRadius, center.y),
        end = Offset(center.x + maxRadius, center.y),
        strokeWidth = 1.2f * s,
    )
    drawLine(
        color = accentColor.copy(alpha = 0.2f),
        start = Offset(center.x, center.y - maxRadius),
        end = Offset(center.x, center.y + maxRadius),
        strokeWidth = 1.2f * s,
    )

    // Sweeping phosphor wedge trail
    rotate(degrees = sweepAngle, pivot = center) {
        val trailSteps = 8
        for (i in 0 until trailSteps) {
            val alpha = ((trailSteps - i).toFloat() / trailSteps) * 0.26f
            drawArc(
                color = accentColor.copy(alpha = alpha),
                startAngle = -i * 9f - 9f,
                sweepAngle = 10f,
                useCenter = true,
                topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                size = Size(maxRadius * 2f, maxRadius * 2f),
            )
        }
        drawLine(
            color = PureWhite,
            start = center,
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = 2.6f * s,
            cap = StrokeCap.Round,
        )
    }

    // Expanding / contracting telemetry ping ring
    val pingFrac = if (isIncoming) 1f - waveProgress else waveProgress
    drawCircle(
        color = accentColor.copy(alpha = (1f - waveProgress) * 0.75f),
        radius = maxRadius * pingFrac,
        center = center,
        style = Stroke(width = 2.5f * s),
    )

    // Pulsing target blips
    val blips = listOf(
        Triple(42.0, 0.62f, 0.9f),
        Triple(158.0, 0.44f, 0.7f),
        Triple(286.0, 0.76f, 0.85f),
    )
    blips.forEach { (deg, distFrac, baseAlpha) ->
        val rad = deg * PI / 180.0
        val pos = Offset(
            center.x + (maxRadius * distFrac * cos(rad)).toFloat(),
            center.y + (maxRadius * distFrac * sin(rad)).toFloat(),
        )
        drawCircle(
            color = accentColor.copy(alpha = baseAlpha * pulseAlpha * 0.45f),
            radius = 12f * s,
            center = pos,
        )
        drawCircle(
            color = PureWhite.copy(alpha = baseAlpha),
            radius = 4f * s,
            center = pos,
        )
    }

    drawCircle(color = accentColor, radius = 6f * s, center = center)
    drawCircle(color = PureWhite, radius = 2.8f * s, center = center)
}

private fun DrawScope.drawQuantumCoreScene(
    isIncoming: Boolean,
    accentColor: Color,
    orbitAngle: Float,
    waveProgress: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.44f
    val s = (maxRadius / 190f).coerceIn(0.4f, 1.4f)
    val dir = if (isIncoming) -1f else 1f

    // Plasma core glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.75f * pulseAlpha),
                accentColor.copy(alpha = 0.48f),
                accentColor.copy(alpha = 0.08f),
                Color.Transparent,
            ),
            center = center,
            radius = maxRadius * 0.68f,
        ),
        radius = maxRadius * 0.68f,
        center = center,
    )

    // 3 inclined elliptical gyroscope rings
    val ringTilts = listOf(0f, 60f, 120f)
    ringTilts.forEachIndexed { idx, baseTilt ->
        val rotation = baseTilt + orbitAngle * dir * (0.8f + idx * 0.35f)
        rotate(degrees = rotation, pivot = center) {
            val rx = maxRadius * (0.94f - idx * 0.08f)
            val ry = maxRadius * (0.36f + idx * 0.05f)
            drawOval(
                color = accentColor.copy(alpha = 0.65f - idx * 0.12f),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.4f * s),
            )

            // Orbiting energy node along the ellipse
            val nodeRad = (waveProgress * 2f * PI + idx * 2.1) * dir
            val nx = center.x + (rx * cos(nodeRad)).toFloat()
            val ny = center.y + (ry * sin(nodeRad)).toFloat()
            drawCircle(
                color = accentColor.copy(alpha = 0.4f),
                radius = 10f * s,
                center = Offset(nx, ny),
            )
            drawCircle(
                color = PureWhite,
                radius = 4.2f * s,
                center = Offset(nx, ny),
            )
        }
    }

    // Outer dashed containment ring
    rotate(degrees = -orbitAngle * 0.5f * dir, pivot = center) {
        drawCircle(
            color = accentColor.copy(alpha = 0.25f),
            radius = maxRadius,
            center = center,
            style = Stroke(
                width = 1.4f * s,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * s, 10f * s)),
            ),
        )
    }

    // Core nucleus
    drawCircle(
        color = accentColor,
        radius = maxRadius * (0.14f + 0.03f * pulseAlpha),
        center = center,
    )
    drawCircle(
        color = PureWhite,
        radius = maxRadius * 0.07f,
        center = center,
    )
}

private fun DrawScope.drawWaveMatrixScene(
    isIncoming: Boolean,
    accentColor: Color,
    waveProgress: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.45f
    val s = (maxRadius / 190f).coerceIn(0.4f, 1.4f)
    val widthSpan = size.width * 0.88f
    val startX = (size.width - widthSpan) / 2f
    val phaseShift = waveProgress * 2f * PI * (if (isIncoming) -1.0 else 1.0)

    // Horizontal telemetry baseline
    drawLine(
        color = accentColor.copy(alpha = 0.25f),
        start = Offset(startX, center.y),
        end = Offset(startX + widthSpan, center.y),
        strokeWidth = 1.2f * s,
    )

    // Vertical spectrum bars in background
    val barCount = 19
    val barStep = widthSpan / (barCount - 1)
    for (i in 0 until barCount) {
        val x = startX + i * barStep
        val norm = (i.toFloat() / (barCount - 1)) * 2f - 1f
        val envelope = (1f - norm * norm).coerceAtLeast(0.12f)
        val waveVal = sin(i * 0.65 + phaseShift * 1.4).toFloat()
        val barHalfH = maxRadius * 0.52f * envelope * (0.35f + 0.65f * kotlin.math.abs(waveVal))
        drawLine(
            color = accentColor.copy(alpha = 0.28f + 0.22f * envelope),
            start = Offset(x, center.y - barHalfH),
            end = Offset(x, center.y + barHalfH),
            strokeWidth = 3.2f * s,
            cap = StrokeCap.Round,
        )
    }

    // 3 layered harmonic sine waves
    val waveConfigs = listOf(
        Triple(1.0f, 1.0f, 3.0f),
        Triple(0.68f, 1.6f, 2.0f),
        Triple(0.42f, 2.3f, 1.4f),
    )
    waveConfigs.forEachIndexed { idx, (ampFactor, freqFactor, strokeW) ->
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = startX + t * widthSpan
            val env = sin(t * PI).toFloat()
            val yOffset = sin(t * 2.0 * PI * 2.0 * freqFactor + phaseShift * (idx + 1) * 0.7).toFloat() *
                maxRadius * 0.44f * ampFactor * env
            val y = center.y + yOffset
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = if (idx == 0) PureWhite.copy(alpha = 0.9f) else accentColor.copy(alpha = 0.75f - idx * 0.2f),
            style = Stroke(width = strokeW * s, cap = StrokeCap.Round),
        )
    }

    // Traveling carrier packet along baseline
    val packetT = if (isIncoming) 1f - waveProgress else waveProgress
    val packetX = startX + packetT * widthSpan
    drawCircle(
        color = accentColor.copy(alpha = 0.45f * pulseAlpha),
        radius = 14f * s,
        center = Offset(packetX, center.y),
    )
    drawCircle(
        color = PureWhite,
        radius = 4.5f * s,
        center = Offset(packetX, center.y),
    )
}

private fun DrawScope.drawHexLatticeScene(
    isIncoming: Boolean,
    accentColor: Color,
    orbitAngle: Float,
    waveProgress: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.44f
    val s = (maxRadius / 190f).coerceIn(0.4f, 1.4f)

    // Static outer hexagonal frame
    drawRegularHexagon(
        center = center,
        radius = maxRadius,
        color = accentColor.copy(alpha = 0.35f),
        strokeWidth = 2f * s,
    )

    // Counter-rotating inner hex frame
    rotate(degrees = orbitAngle * 0.5f * (if (isIncoming) -1f else 1f), pivot = center) {
        drawRegularHexagon(
            center = center,
            radius = maxRadius * 0.64f,
            color = accentColor.copy(alpha = 0.65f),
            strokeWidth = 2.2f * s,
        )
    }

    // 3 radiating/converging hexagonal shockwaves
    for (i in 0 until 3) {
        val raw = (waveProgress + i / 3f) % 1f
        val frac = if (isIncoming) 1f - raw else raw
        val alpha = (1f - raw) * 0.85f
        drawRegularHexagon(
            center = center,
            radius = maxRadius * (0.16f + frac * 0.84f),
            color = accentColor.copy(alpha = alpha),
            strokeWidth = 2.8f * s,
        )
    }

    // Perimeter glowing nodes on outer hex vertices
    for (v in 0 until 6) {
        val rad = (v * 60.0 - 30.0) * PI / 180.0
        val pt = Offset(
            center.x + (maxRadius * cos(rad)).toFloat(),
            center.y + (maxRadius * sin(rad)).toFloat(),
        )
        drawLine(
            color = accentColor.copy(alpha = 0.16f),
            start = center,
            end = pt,
            strokeWidth = 1.2f * s,
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.4f * pulseAlpha),
            radius = 8f * s,
            center = pt,
        )
        drawCircle(
            color = PureWhite,
            radius = 3.2f * s,
            center = pt,
        )
    }

    // Center crystal hex core
    drawRegularHexagon(
        center = center,
        radius = maxRadius * 0.18f,
        color = PureWhite.copy(alpha = 0.9f),
        strokeWidth = 2.4f * s,
    )
}

private fun DrawScope.drawWarpTunnelScene(
    isIncoming: Boolean,
    accentColor: Color,
    orbitAngle: Float,
    waveProgress: Float,
    pulseAlpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = size.minDimension * 0.46f
    val s = (maxRadius / 190f).coerceIn(0.4f, 1.4f)

    // Radial starlight warp streaks
    val streakCount = 12
    for (i in 0 until streakCount) {
        val deg = i * (360.0 / streakCount) + orbitAngle * 0.25
        val rad = deg * PI / 180.0
        val phase = (waveProgress + (i % 4) * 0.25f) % 1f
        val t1 = if (isIncoming) 1f - phase else phase
        val t0 = (t1 - 0.22f).coerceIn(0.06f, 1f)
        val r0 = maxRadius * t0
        val r1 = maxRadius * t1.coerceAtLeast(0.08f)
        drawLine(
            color = accentColor.copy(alpha = (1f - phase) * 0.6f),
            start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
            end = Offset(center.x + (r1 * cos(rad)).toFloat(), center.y + (r1 * sin(rad)).toFloat()),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round,
        )
    }

    // Perspective nested rotating diamonds streaming through warp tunnel
    val frameCount = 6
    for (i in 0 until frameCount) {
        val raw = (waveProgress + i.toFloat() / frameCount) % 1f
        val depth = if (isIncoming) 1f - raw else raw
        // Non-linear perspective curve
        val perspectiveRadius = maxRadius * (0.08f + depth * depth * 0.92f)
        val alpha = sin(depth * PI).toFloat().coerceIn(0.1f, 0.95f)
        val rot = 45f + depth * 35f * (if (isIncoming) -1f else 1f)
        rotate(degrees = rot, pivot = center) {
            drawRect(
                color = if (i % 2 == 0) accentColor.copy(alpha = alpha) else PureWhite.copy(alpha = alpha * 0.65f),
                topLeft = Offset(center.x - perspectiveRadius * 0.72f, center.y - perspectiveRadius * 0.72f),
                size = Size(perspectiveRadius * 1.44f, perspectiveRadius * 1.44f),
                style = Stroke(width = (1.4f + depth * 2.2f) * s),
            )
        }
    }

    // Singularity center glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.85f * pulseAlpha),
                accentColor.copy(alpha = 0.4f),
                Color.Transparent,
            ),
            center = center,
            radius = maxRadius * 0.34f,
        ),
        radius = maxRadius * 0.34f,
        center = center,
    )
}

private fun DrawScope.drawRegularHexagon(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    val path = Path()
    for (i in 0 until 6) {
        val rad = (i * 60.0 - 30.0) * PI / 180.0
        val x = center.x + (radius * cos(rad)).toFloat()
        val y = center.y + (radius * sin(rad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawSatelliteCraft(
    center: Offset,
    scale: Float,
    accentColor: Color,
    beaconAlpha: Float,
) {
    rotate(degrees = -18f, pivot = center) {
        val bodyW = 34f * scale
        val bodyH = 44f * scale
        val wingW = 58f * scale
        val wingH = 26f * scale
        val wingGap = 10f * scale

        val leftWingTopLeft = Offset(center.x - bodyW / 2f - wingGap - wingW, center.y - wingH / 2f)
        drawRoundRect(
            color = Color(0xFF0A2433),
            topLeft = leftWingTopLeft,
            size = Size(wingW, wingH),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
        )
        drawRoundRect(
            color = accentColor,
            topLeft = leftWingTopLeft,
            size = Size(wingW, wingH),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
            style = Stroke(width = 2.2f * scale),
        )
        for (col in 1..2) {
            val x = leftWingTopLeft.x + (wingW / 3f) * col
            drawLine(
                color = accentColor.copy(alpha = 0.5f),
                start = Offset(x, leftWingTopLeft.y),
                end = Offset(x, leftWingTopLeft.y + wingH),
                strokeWidth = 1.4f * scale,
            )
        }
        drawLine(
            color = accentColor.copy(alpha = 0.5f),
            start = Offset(leftWingTopLeft.x, center.y),
            end = Offset(leftWingTopLeft.x + wingW, center.y),
            strokeWidth = 1.4f * scale,
        )

        val rightWingTopLeft = Offset(center.x + bodyW / 2f + wingGap, center.y - wingH / 2f)
        drawRoundRect(
            color = Color(0xFF0A2433),
            topLeft = rightWingTopLeft,
            size = Size(wingW, wingH),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
        )
        drawRoundRect(
            color = accentColor,
            topLeft = rightWingTopLeft,
            size = Size(wingW, wingH),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
            style = Stroke(width = 2.2f * scale),
        )
        for (col in 1..2) {
            val x = rightWingTopLeft.x + (wingW / 3f) * col
            drawLine(
                color = accentColor.copy(alpha = 0.5f),
                start = Offset(x, rightWingTopLeft.y),
                end = Offset(x, rightWingTopLeft.y + wingH),
                strokeWidth = 1.4f * scale,
            )
        }
        drawLine(
            color = accentColor.copy(alpha = 0.5f),
            start = Offset(rightWingTopLeft.x, center.y),
            end = Offset(rightWingTopLeft.x + wingW, center.y),
            strokeWidth = 1.4f * scale,
        )

        drawLine(
            color = SilverGrey,
            start = Offset(center.x - bodyW / 2f - wingGap, center.y),
            end = Offset(center.x - bodyW / 2f, center.y),
            strokeWidth = 3f * scale,
        )
        drawLine(
            color = SilverGrey,
            start = Offset(center.x + bodyW / 2f, center.y),
            end = Offset(center.x + bodyW / 2f + wingGap, center.y),
            strokeWidth = 3f * scale,
        )

        val bodyTopLeft = Offset(center.x - bodyW / 2f, center.y - bodyH / 2f)
        drawRoundRect(
            color = Color(0xFF15202E),
            topLeft = bodyTopLeft,
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(7f * scale, 7f * scale),
        )
        drawRoundRect(
            color = PureWhite,
            topLeft = bodyTopLeft,
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(7f * scale, 7f * scale),
            style = Stroke(width = 2.4f * scale),
        )

        drawRoundRect(
            color = accentColor.copy(alpha = beaconAlpha),
            topLeft = Offset(center.x - 5f * scale, center.y - 11f * scale),
            size = Size(10f * scale, 22f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale),
        )

        drawLine(
            color = PureWhite,
            start = Offset(center.x, center.y - bodyH / 2f),
            end = Offset(center.x, center.y - bodyH / 2f - 16f * scale),
            strokeWidth = 2.2f * scale,
        )
        drawCircle(
            color = accentColor.copy(alpha = beaconAlpha),
            radius = 4.5f * scale,
            center = Offset(center.x, center.y - bodyH / 2f - 18f * scale),
        )

        val dishY = center.y + bodyH / 2f + 4f * scale
        val dishPath = Path().apply {
            moveTo(center.x - 16f * scale, dishY)
            quadraticTo(center.x, dishY + 14f * scale, center.x + 16f * scale, dishY)
        }
        drawPath(
            path = dishPath,
            color = PureWhite,
            style = Stroke(width = 2.6f * scale, cap = StrokeCap.Round),
        )
        drawCircle(
            color = accentColor,
            radius = 3.5f * scale,
            center = Offset(center.x, dishY + 10f * scale),
        )
    }
}

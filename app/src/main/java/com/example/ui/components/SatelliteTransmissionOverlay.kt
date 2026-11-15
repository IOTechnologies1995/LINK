package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.SatelliteTransmissionState
import com.example.data.model.TransmissionPhase
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DtmfRows = listOf(
    listOf('1', '2', '3'),
    listOf('4', '5', '6'),
    listOf('7', '8', '9'),
    listOf('*', '0', '#'),
)

@Composable
fun SatelliteTransmissionOverlay(
    state: SatelliteTransmissionState,
    onHandoffNow: () -> Unit,
    onAnswer: () -> Unit,
    onRejectOrHangup: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onDtmfDigit: (Char) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler {
        if (!state.isLiveTelecomCall) {
            onDismiss()
        }
    }

    var showInCallKeypad by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(state.startedAtMillis) { mutableIntStateOf(0) }
    LaunchedEffect(state.startedAtMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L)
                .toInt()
                .coerceAtLeast(0)
            delay(1000L)
        }
    }

    val isIncoming = state.direction == CallDirection.INCOMING
    val accentColor = when (state.phase) {
        TransmissionPhase.UPLINK_LOCKED, TransmissionPhase.CARRIER_ACTIVE -> SignalEmerald
        else -> NeonCyan
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1D29),
                        VoidBlack.copy(alpha = 0.98f),
                        VoidBlack,
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Telemetry Status Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SatelliteAlt,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when (state.phase) {
                                TransmissionPhase.ACQUIRING_SATELLITE -> stringResource(R.string.satellite_uplink_title)
                                TransmissionPhase.UPLINK_LOCKED -> "UPLINK LOCKED • L-BAND"
                                TransmissionPhase.INCOMING_RINGING -> stringResource(R.string.satellite_downlink_title)
                                TransmissionPhase.CARRIER_ACTIVE -> {
                                    if (state.isOnHold) "ORBITAL LINK ON HOLD" else stringResource(R.string.satellite_active_title)
                                }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor,
                        )
                    }
                }

                if (state.isPreview) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AUDIO & ORBITAL PREVIEW MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverGrey,
                    )
                }
            }

            // Centerpiece Animated Orbital Satellite Canvas OR In-Call DTMF Keypad
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (showInCallKeypad && state.isLiveTelecomCall) {
                    InCallDtmfPad(
                        onDigit = onDtmfDigit,
                        onClose = { showInCallKeypad = false },
                    )
                } else {
                    OrbitalSatelliteCanvas(
                        isIncoming = isIncoming,
                        phase = state.phase,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Target Identity, Telemetry Metrics, and Live Call Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.targetName?.uppercase() ?: "CELLULAR TARGET",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.phoneNumber,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = ElectricCyan,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GraphiteBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TelemetryStat("FREQ", if (isIncoming) "1544.2 MHz" else "1621.4 MHz")
                        TelemetryStat(
                            "SIGNAL",
                            when (state.phase) {
                                TransmissionPhase.ACQUIRING_SATELLITE -> "LOCKING…"
                                TransmissionPhase.INCOMING_RINGING -> "BEACON 98%"
                                else -> "LOCKED 100%"
                            },
                        )
                        TelemetryStat(
                            "TIMER",
                            String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60),
                        )
                    }
                }

                // Mute / Speaker / Keypad bar during active or outgoing live calls
                AnimatedVisibility(
                    visible = state.isLiveTelecomCall && state.phase != TransmissionPhase.INCOMING_RINGING,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InCallToggleTile(
                            icon = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = if (state.isMuted) "MUTED" else "MUTE",
                            active = state.isMuted,
                            onClick = onToggleMute,
                            testTag = "in_call_mute_button",
                            modifier = Modifier.weight(1f),
                        )
                        InCallToggleTile(
                            icon = Icons.Rounded.Dialpad,
                            label = "KEYPAD",
                            active = showInCallKeypad,
                            onClick = { showInCallKeypad = !showInCallKeypad },
                            testTag = "in_call_keypad_button",
                            modifier = Modifier.weight(1f),
                        )
                        InCallToggleTile(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = "SPEAKER",
                            active = state.isSpeakerOn,
                            onClick = onToggleSpeaker,
                            testTag = "in_call_speaker_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary Action Buttons
                if (state.isLiveTelecomCall && state.phase == TransmissionPhase.INCOMING_RINGING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRejectOrHangup,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("satellite_decline_button"),
                            shape = RectangleShape,
                            border = BorderStroke(1.2.dp, CrimsonAlert.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CrimsonAlert.copy(alpha = 0.16f),
                                contentColor = PureWhite,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = null,
                                tint = CrimsonAlert,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.satellite_decline_action),
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                            )
                        }

                        Button(
                            onClick = onAnswer,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("satellite_answer_button"),
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalEmerald,
                                contentColor = VoidBlack,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.satellite_answer_action),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isIncoming && !state.isPreview && !state.isLiveTelecomCall) {
                            Button(
                                onClick = onHandoffNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("satellite_handoff_button"),
                                shape = RectangleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = VoidBlack,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.satellite_handoff_action),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (state.isLiveTelecomCall) onRejectOrHangup() else onDismiss()
                            },
                            modifier = Modifier
                                .weight(if (!isIncoming && !state.isPreview && !state.isLiveTelecomCall) 0.7f else 1f)
                                .height(54.dp)
                                .testTag("satellite_dismiss_button"),
                            shape = RectangleShape,
                            border = BorderStroke(1.2.dp, CrimsonAlert.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CrimsonAlert.copy(alpha = 0.16f),
                                contentColor = PureWhite,
                            ),
                        ) {
                            Icon(
                                imageVector = if (state.isPreview) Icons.Rounded.Close else Icons.Rounded.CallEnd,
                                contentDescription = null,
                                tint = CrimsonAlert,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (state.isPreview) {
                                    stringResource(R.string.satellite_close_action)
                                } else {
                                    stringResource(R.string.satellite_cancel_action)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RectangleShape,
        color = if (active) DeepCyanContainer else CarbonPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (active) NeonCyan else GraphiteBorder),
        modifier = modifier
            .height(56.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) NeonCyan else PureWhite,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) NeonCyan else SilverGrey,
            )
        }
    }
}

@Composable
private fun InCallDtmfPad(
    onDigit: (Char) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DtmfRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { digit ->
                    Surface(
                        shape = RectangleShape,
                        color = CarbonPanel,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clickable { onDigit(digit) }
                            .testTag("incall_dtmf_$digit"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit.toString(),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Light,
                                ),
                                color = PureWhite,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = onClose,
            shape = RectangleShape,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
        ) {
            Text(
                text = "RETURN TO SATELLITE VIEW",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan,
            )
        }
    }
}

@Composable
private fun TelemetryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateGrey,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = PureWhite,
        )
    }
}

@Composable
private fun OrbitalSatelliteCanvas(
    isIncoming: Boolean,
    phase: TransmissionPhase,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "satellite_orbital")

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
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
        initialValue = -10f,
        targetValue = 10f,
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
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.44f

        val ringRadii = listOf(maxRadius * 0.46f, maxRadius * 0.72f, maxRadius)
        ringRadii.forEachIndexed { idx, r ->
            drawCircle(
                color = accentColor.copy(alpha = if (idx == 2) 0.25f else 0.12f),
                radius = r,
                center = center,
                style = Stroke(
                    width = if (idx == 2) 1.5f else 1f,
                    pathEffect = if (idx == 1) PathEffect.dashPathEffect(floatArrayOf(10f, 12f)) else null,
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
                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = PureWhite.copy(alpha = 0.45f),
                startAngle = 145f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                size = Size(maxRadius * 2f, maxRadius * 2f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round),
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
                    strokeWidth = if (deg % 90 == 0) 2.5f else 1.2f,
                )
            }
        }

        val satellitePos = Offset(center.x, center.y - maxRadius * 0.24f + hoverOffset)
        val groundNodePos = Offset(center.x, center.y + maxRadius * 0.52f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.26f * pulseAlpha),
                    CyanGlowSoft.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = satellitePos,
                radius = maxRadius * 0.55f,
            ),
            radius = maxRadius * 0.55f,
            center = satellitePos,
        )

        val beamStart = if (isIncoming) satellitePos.copy(y = satellitePos.y + 34f) else groundNodePos
        val beamEnd = if (isIncoming) groundNodePos else satellitePos.copy(y = satellitePos.y + 34f)

        drawLine(
            color = accentColor.copy(alpha = 0.35f),
            start = beamStart,
            end = beamEnd,
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), phase = -waveProgress * 36f),
        )

        val packetY = beamStart.y + (beamEnd.y - beamStart.y) * waveProgress
        drawCircle(
            color = PureWhite,
            radius = 5.5f,
            center = Offset(center.x, packetY),
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.5f),
            radius = 12f,
            center = Offset(center.x, packetY),
        )

        for (i in 0 until 3) {
            val localProgress = (waveProgress + i / 3f) % 1f
            val alpha = (1f - localProgress) * 0.75f
            if (isIncoming) {
                val arcRadius = 26f + localProgress * (maxRadius * 0.62f)
                drawArc(
                    color = accentColor.copy(alpha = alpha),
                    startAngle = 45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(satellitePos.x - arcRadius, satellitePos.y + 20f - arcRadius * 0.5f),
                    size = Size(arcRadius * 2f, arcRadius * 1.4f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
            } else {
                val arcRadius = 22f + localProgress * (maxRadius * 0.58f)
                drawArc(
                    color = accentColor.copy(alpha = alpha),
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(groundNodePos.x - arcRadius, groundNodePos.y - arcRadius * 0.9f),
                    size = Size(arcRadius * 2f, arcRadius * 1.4f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
            }
        }

        drawCircle(
            color = accentColor.copy(alpha = 0.25f),
            radius = 18f,
            center = groundNodePos,
        )
        drawCircle(
            color = PureWhite,
            radius = 6f,
            center = groundNodePos,
        )

        drawSatelliteCraft(
            center = satellitePos,
            scale = (maxRadius / 190f).coerceIn(0.8f, 1.45f),
            accentColor = accentColor,
            beaconAlpha = if (phase == TransmissionPhase.UPLINK_LOCKED || phase == TransmissionPhase.CARRIER_ACTIVE) 1f else pulseAlpha,
        )
    }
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

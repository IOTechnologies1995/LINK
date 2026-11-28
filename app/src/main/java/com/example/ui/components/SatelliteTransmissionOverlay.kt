package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CallAnimationStyle
import com.example.data.model.CallDirection
import com.example.data.model.SatelliteTransmissionState
import com.example.data.model.TransmissionPhase
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

private val DtmfRows = listOf(
    listOf('1', '2', '3'),
    listOf('4', '5', '6'),
    listOf('7', '8', '9'),
    listOf('*', '0', '#'),
)

@Composable
fun SatelliteTransmissionOverlay(
    state: SatelliteTransmissionState,
    outgoingAnimation: CallAnimationStyle,
    incomingAnimation: CallAnimationStyle,
    isProximityNear: Boolean,
    onHandoffNow: () -> Unit,
    onAnswer: () -> Unit,
    onRejectOrHangup: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onDtmfDigit: (Char) -> Unit,
    onDismiss: () -> Unit,
) {
    val linkColors = LocalLinkColors.current

    BackHandler {
        if (!state.isLiveTelecomCall) {
            onDismiss()
        }
    }

    var showInCallKeypad by remember { mutableStateOf(false) }
    var isTouchLocked by remember(state.startedAtMillis, state.phoneNumber) { mutableStateOf(false) }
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
    val activeAnimation = if (isIncoming) incomingAnimation else outgoingAnimation
    val accentColor = when (state.phase) {
        TransmissionPhase.UPLINK_LOCKED, TransmissionPhase.CARRIER_ACTIVE -> SignalEmerald
        else -> linkColors.accent
    }
    val showProximityShield = isProximityNear &&
        state.isLiveTelecomCall &&
        state.phase != TransmissionPhase.INCOMING_RINGING &&
        !state.isSpeakerOn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        linkColors.overlayCenterTint,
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
                                    if (state.isOnHold) "SL8 LINK ON HOLD" else stringResource(R.string.satellite_active_title)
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
                        text = "${activeAnimation.label.uppercase()} • PREVIEW MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverGrey,
                    )
                } else if (state.isLiveTelecomCall && state.phase != TransmissionPhase.INCOMING_RINGING && !state.isSpeakerOn) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PROXIMITY SCREEN LOCK ARMED",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateGrey,
                    )
                }
            }

            // Centerpiece Animated Transmission Canvas OR In-Call DTMF Keypad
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
                    CallTransmissionCanvas(
                        style = activeAnimation,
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
                    color = linkColors.accentBright,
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

                // Mute / Keypad / Speaker / Lock bar during active or outgoing live calls
                AnimatedVisibility(
                    visible = state.isLiveTelecomCall && state.phase != TransmissionPhase.INCOMING_RINGING,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        InCallToggleTile(
                            icon = Icons.Rounded.Lock,
                            label = "LOCK",
                            active = isTouchLocked,
                            onClick = {
                                showInCallKeypad = false
                                isTouchLocked = true
                            },
                            testTag = "in_call_lock_button",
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
                                    containerColor = linkColors.accent,
                                    contentColor = linkColors.onAccent,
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

        // Manual Touch-Lock Shield (blocks accidental taps; requires press-and-hold to unlock)
        if (isTouchLocked && !showProximityShield) {
            ManualTouchLockShield(
                accentColor = linkColors.accent,
                onUnlock = { isTouchLocked = false },
            )
        }

        // Hardware-backed Proximity Blackout Shield (absorbs all touches immediately when near ear)
        if (showProximityShield) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                    .testTag("proximity_blackout_shield"),
            )
        }
    }
}

@Composable
private fun ManualTouchLockShield(
    accentColor: Color,
    onUnlock: () -> Unit,
) {
    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val steps = 24
            for (step in 1..steps) {
                delay(24L)
                holdProgress = step / steps.toFloat()
            }
            onUnlock()
        } else {
            holdProgress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.82f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("manual_touch_lock_shield"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = CarbonPanel,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.7f)),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (isHolding) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = "Screen touch lock active",
                    tint = accentColor,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "CALL CONTROLS LOCKED",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Accidental touches are blocked. Press and hold below to unlock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverGrey,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RectangleShape,
                    color = accentColor.copy(alpha = if (isHolding) 0.28f else 0.14f),
                    border = BorderStroke(1.2.dp, accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHolding = true
                                    tryAwaitRelease()
                                    isHolding = false
                                }
                            )
                        }
                        .testTag("hold_to_unlock_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isHolding) "UNLOCKING…" else "HOLD TO UNLOCK",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                        )
                    }
                }
                if (holdProgress > 0f) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { holdProgress },
                        color = accentColor,
                        trackColor = GraphiteBorder,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
    val linkColors = LocalLinkColors.current
    Surface(
        shape = RectangleShape,
        color = if (active) linkColors.accentContainer else CarbonPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (active) linkColors.accent else GraphiteBorder),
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
                tint = if (active) linkColors.accent else PureWhite,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) linkColors.accent else SilverGrey,
            )
        }
    }
}

@Composable
private fun InCallDtmfPad(
    onDigit: (Char) -> Unit,
    onClose: () -> Unit,
) {
    val linkColors = LocalLinkColors.current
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
            border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.6f)),
        ) {
            Text(
                text = "RETURN TO CALL VISUALS",
                style = MaterialTheme.typography.labelMedium,
                color = linkColors.accent,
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

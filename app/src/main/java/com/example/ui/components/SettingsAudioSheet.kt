package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneForwarded
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CallAnimationStyle
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.RingtonePreset
import com.example.data.model.SoundProfile
import com.example.data.model.TelemetrySettings
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAudioSheet(
    settings: TelemetrySettings,
    previewingRingtone: RingtonePreset?,
    isDefaultDialer: Boolean,
    hasAllPhonePermissions: Boolean,
    onDismiss: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoHandoff: (Boolean) -> Unit,
    onSelectSoundProfile: (SoundProfile) -> Unit,
    onSelectRingtone: (RingtonePreset) -> Unit,
    onTogglePreviewRingtone: (RingtonePreset) -> Unit,
    onPickSystemRingtone: () -> Unit,
    onSelectOutgoingAnimation: (CallAnimationStyle) -> Unit,
    onSelectIncomingAnimation: (CallAnimationStyle) -> Unit,
    onSelectColorTheme: (InterfaceColorTheme) -> Unit,
    onCustomAccentChange: (Long) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPhonePermissions: () -> Unit,
    onPreviewOutgoingSatellite: () -> Unit,
    onPreviewIncomingSatellite: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val linkColors = LocalLinkColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = PureWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = linkColors.accent,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Configure default phone status, interface colors, call animations, and crystal audio synthesis.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverGrey,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Default Phone App Card
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isDefaultDialer) CarbonPanel else linkColors.accentContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (isDefaultDialer) SignalEmerald.copy(alpha = 0.6f) else linkColors.accentBorderGlow),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(
                        imageVector = if (isDefaultDialer) Icons.Rounded.CheckCircle else Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = if (isDefaultDialer) SignalEmerald else linkColors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDefaultDialer) {
                                stringResource(R.string.default_dialer_active)
                            } else {
                                stringResource(R.string.default_dialer_banner_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                        )
                        Text(
                            text = if (isDefaultDialer) {
                                "LINK handles incoming and outgoing cellular calls directly."
                            } else {
                                stringResource(R.string.default_dialer_banner_body)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverGrey,
                        )
                    }
                    if (!isDefaultDialer) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onRequestDefaultDialer,
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = linkColors.accent,
                                contentColor = linkColors.onAccent,
                            ),
                            modifier = Modifier.testTag("settings_set_default_dialer"),
                        ) {
                            Text(
                                text = stringResource(R.string.default_dialer_action),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            if (!hasAllPhonePermissions) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, linkColors.accentBorderGlow),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.phone_state_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.phone_state_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverGrey,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onRequestPhonePermissions,
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = linkColors.accent,
                                contentColor = linkColors.onAccent,
                            ),
                            modifier = Modifier.testTag("grant_phone_state_button"),
                        ) {
                            Text(
                                text = "ALLOW",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SettingToggleRow(
                icon = Icons.Rounded.GraphicEq,
                title = "Crystal Sound Effects",
                subtitle = "Quartz chimes for keys, uplink lock & incoming beacon",
                checked = settings.soundEffectsEnabled,
                onCheckedChange = onToggleSound,
                testTag = "toggle_sound_effects",
            )
            Spacer(modifier = Modifier.height(10.dp))
            SettingToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Tactile Haptic Pulse",
                subtitle = "Micro-vibration feedback on keypad & link lock",
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = onToggleHaptics,
                testTag = "toggle_haptics",
            )
            if (!isDefaultDialer) {
                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.PhoneForwarded,
                    title = "Auto-Handoff Fallback",
                    subtitle = "Open dialer automatically if direct calling is unavailable",
                    checked = settings.autoHandoffToDialer,
                    onCheckedChange = onToggleAutoHandoff,
                    testTag = "toggle_auto_handoff",
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = GraphiteBorder)
            Spacer(modifier = Modifier.height(16.dp))

            InterfaceColorSelectorSection(
                settings = settings,
                onSelectColorTheme = onSelectColorTheme,
                onCustomAccentChange = onCustomAccentChange,
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = GraphiteBorder)
            Spacer(modifier = Modifier.height(16.dp))

            CallAnimationSelectorSection(
                outgoingAnimation = settings.outgoingAnimation,
                incomingAnimation = settings.incomingAnimation,
                onSelectOutgoingAnimation = onSelectOutgoingAnimation,
                onSelectIncomingAnimation = onSelectIncomingAnimation,
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = GraphiteBorder)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "CRYSTAL AUDIO PROFILE",
                style = MaterialTheme.typography.labelMedium,
                color = SlateGrey,
            )
            Spacer(modifier = Modifier.height(8.dp))

            SoundProfile.entries.forEach { profile ->
                val selected = settings.soundProfile == profile
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectSoundProfile(profile) }
                        .testTag("sound_profile_${profile.name.lowercase()}"),
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) linkColors.accentContainer.copy(alpha = 0.65f) else CarbonPanel,
                    border = BorderStroke(1.dp, if (selected) linkColors.accent else GraphiteBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectSoundProfile(profile) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = linkColors.accent,
                                unselectedColor = SlateGrey,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = profile.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                            )
                            Text(
                                text = profile.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverGrey,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = GraphiteBorder)
            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = linkColors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "INCOMING RINGTONE",
                    style = MaterialTheme.typography.labelMedium,
                    color = linkColors.accent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            RingtonePreset.entries.forEach { preset ->
                val selected = settings.ringtonePreset == preset
                val isPreviewing = previewingRingtone == preset
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectRingtone(preset) }
                        .testTag("ringtone_preset_${preset.name.lowercase()}"),
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) linkColors.accentContainer.copy(alpha = 0.65f) else CarbonPanel,
                    border = BorderStroke(1.dp, if (selected) linkColors.accent else GraphiteBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectRingtone(preset) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = linkColors.accent,
                                    unselectedColor = SlateGrey,
                                ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                )
                                Text(
                                    text = if (preset == RingtonePreset.SYSTEM_RINGTONE) {
                                        settings.systemRingtoneName ?: "Default System Ringtone"
                                    } else {
                                        preset.description
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (preset == RingtonePreset.SYSTEM_RINGTONE) linkColors.accentBright else SilverGrey,
                                )
                            }
                            IconButton(
                                onClick = { onTogglePreviewRingtone(preset) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ringtone_preview_${preset.name.lowercase()}"),
                            ) {
                                Icon(
                                    imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPreviewing) {
                                        "Stop ${preset.label} preview"
                                    } else {
                                        "Preview ${preset.label}"
                                    },
                                    tint = if (isPreviewing || selected) linkColors.accent else SilverGrey,
                                )
                            }
                        }

                        if (preset == RingtonePreset.SYSTEM_RINGTONE) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onPickSystemRingtone,
                                shape = RectangleShape,
                                border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ElevatedCarbon,
                                    contentColor = PureWhite,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 48.dp)
                                    .height(48.dp)
                                    .testTag("pick_device_ringtone_button"),
                            ) {
                                Text(
                                    text = if (settings.systemRingtoneUri != null) {
                                        "CHANGE DEVICE RINGTONE"
                                    } else {
                                        "CHOOSE FROM DEVICE"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = linkColors.accent,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = GraphiteBorder)
            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = linkColors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FULL-SCREEN CALL PREVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    color = linkColors.accent,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onPreviewOutgoingSatellite,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("preview_outgoing_satellite_button"),
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ElevatedCarbon,
                        contentColor = PureWhite,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CallMade,
                        contentDescription = null,
                        tint = linkColors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OUTGOING", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onPreviewIncomingSatellite,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("preview_incoming_satellite_button"),
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ElevatedCarbon,
                        contentColor = PureWhite,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CallReceived,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("INCOMING", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val linkColors = LocalLinkColors.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, GraphiteBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) linkColors.accent else SlateGrey,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverGrey,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = linkColors.onAccent,
                    checkedTrackColor = linkColors.accent,
                    uncheckedThumbColor = SilverGrey,
                    uncheckedTrackColor = ElevatedCarbon,
                ),
            )
        }
    }
}

package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallAnimationStyle
import com.example.data.model.InterfaceColorTheme
import com.example.data.model.TelemetrySettings
import com.example.data.model.TransmissionPhase
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey
import com.example.ui.theme.VoidBlack

@Composable
fun InterfaceColorSelectorSection(
    settings: TelemetrySettings,
    onSelectColorTheme: (InterfaceColorTheme) -> Unit,
    onCustomAccentChange: (Long) -> Unit,
) {
    val linkColors = LocalLinkColors.current
    val activeHex = remember(settings.activeAccentArgb) {
        String.format("#%06X", (settings.activeAccentArgb and 0xFFFFFFL))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = linkColors.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "INTERFACE COLORS",
                style = MaterialTheme.typography.labelMedium,
                color = linkColors.accent,
            )
        }
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.55f)),
        ) {
            Text(
                text = activeHex,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = linkColors.accentBright,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
    Spacer(modifier = Modifier.height(10.dp))

    val rows = remember { InterfaceColorTheme.entries.chunked(4) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowThemes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowThemes.forEach { theme ->
                    val selected = settings.interfaceColorTheme == theme
                    val swatchColor = if (theme == InterfaceColorTheme.CUSTOM) {
                        Color(settings.customAccentArgb)
                    } else {
                        Color(theme.defaultArgb)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) linkColors.accentContainer.copy(alpha = 0.7f) else CarbonPanel,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) swatchColor else GraphiteBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clickable { onSelectColorTheme(theme) }
                            .testTag("color_theme_${theme.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PureWhite else SilverGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (settings.interfaceColorTheme == InterfaceColorTheme.CUSTOM) {
        Spacer(modifier = Modifier.height(10.dp))
        CustomAccentColorStudio(
            currentArgb = settings.customAccentArgb,
            onAccentChanged = onCustomAccentChange,
        )
    }
}

@Composable
private fun CustomAccentColorStudio(
    currentArgb: Long,
    onAccentChanged: (Long) -> Unit,
) {
    val initialHsv = remember(currentArgb) {
        FloatArray(3).also { hsv ->
            AndroidColor.colorToHSV(currentArgb.toInt(), hsv)
        }
    }
    var hue by remember(currentArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(currentArgb) { mutableFloatStateOf(initialHsv[1].coerceIn(0.15f, 1f)) }
    var brightness by remember(currentArgb) { mutableFloatStateOf(initialHsv[2].coerceIn(0.60f, 1f)) }

    val previewColor = Color(
        AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)).toLong() and 0xFFFFFFFFL or 0xFF000000L
    )

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, previewColor.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "CUSTOM COLOR STUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = SilverGrey,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Rainbow spectrum strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF3333),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF66),
                                Color(0xFF00F0FF),
                                Color(0xFF3366FF),
                                Color(0xFFCC33FF),
                                Color(0xFFFF3366),
                            )
                        )
                    ),
            )
            Slider(
                value = hue,
                onValueChange = { nextHue ->
                    hue = nextHue
                    val argb = (AndroidColor.HSVToColor(floatArrayOf(nextHue, saturation, brightness)).toLong() and 0xFFFFFFFFL) or 0xFF000000L
                    onAccentChanged(argb)
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = previewColor,
                    activeTrackColor = previewColor,
                    inactiveTrackColor = ElevatedCarbon,
                ),
                modifier = Modifier.testTag("custom_color_hue_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("VIBRANCE", style = MaterialTheme.typography.labelSmall, color = SlateGrey)
                Text("${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SilverGrey)
            }
            Slider(
                value = saturation,
                onValueChange = { nextSat ->
                    saturation = nextSat
                    val argb = (AndroidColor.HSVToColor(floatArrayOf(hue, nextSat, brightness)).toLong() and 0xFFFFFFFFL) or 0xFF000000L
                    onAccentChanged(argb)
                },
                valueRange = 0.15f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = previewColor,
                    activeTrackColor = previewColor,
                    inactiveTrackColor = ElevatedCarbon,
                ),
                modifier = Modifier.testTag("custom_color_saturation_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("LUMINANCE", style = MaterialTheme.typography.labelSmall, color = SlateGrey)
                Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SilverGrey)
            }
            Slider(
                value = brightness,
                onValueChange = { nextVal ->
                    brightness = nextVal
                    val argb = (AndroidColor.HSVToColor(floatArrayOf(hue, saturation, nextVal)).toLong() and 0xFFFFFFFFL) or 0xFF000000L
                    onAccentChanged(argb)
                },
                valueRange = 0.60f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = previewColor,
                    activeTrackColor = previewColor,
                    inactiveTrackColor = ElevatedCarbon,
                ),
                modifier = Modifier.testTag("custom_color_brightness_slider"),
            )
        }
    }
}

@Composable
fun CallAnimationSelectorSection(
    outgoingAnimation: CallAnimationStyle,
    incomingAnimation: CallAnimationStyle,
    onSelectOutgoingAnimation: (CallAnimationStyle) -> Unit,
    onSelectIncomingAnimation: (CallAnimationStyle) -> Unit,
) {
    val linkColors = LocalLinkColors.current
    var editingIncoming by remember { mutableStateOf(false) }
    val activeSelection = if (editingIncoming) incomingAnimation else outgoingAnimation

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = linkColors.accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "CALL ANIMATIONS",
            style = MaterialTheme.typography.labelMedium,
            color = linkColors.accent,
        )
    }
    Spacer(modifier = Modifier.height(10.dp))

    // Outgoing / Incoming segmented switcher
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DirectionTabTile(
            label = "OUTGOING",
            subLabel = outgoingAnimation.label,
            icon = Icons.AutoMirrored.Rounded.CallMade,
            selected = !editingIncoming,
            onClick = { editingIncoming = false },
            testTag = "anim_tab_outgoing",
            modifier = Modifier.weight(1f),
        )
        DirectionTabTile(
            label = "INCOMING",
            subLabel = incomingAnimation.label,
            icon = Icons.AutoMirrored.Rounded.CallReceived,
            selected = editingIncoming,
            onClick = { editingIncoming = true },
            testTag = "anim_tab_incoming",
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(modifier = Modifier.height(10.dp))

    // Built-in animations list with live mini Canvas previews
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CallAnimationStyle.entries.forEach { style ->
            val selected = activeSelection == style
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (editingIncoming) {
                            onSelectIncomingAnimation(style)
                        } else {
                            onSelectOutgoingAnimation(style)
                        }
                    }
                    .testTag("call_anim_${if (editingIncoming) "in" else "out"}_${style.name.lowercase()}"),
                shape = RoundedCornerShape(6.dp),
                color = if (selected) linkColors.accentContainer.copy(alpha = 0.65f) else CarbonPanel,
                border = BorderStroke(1.dp, if (selected) linkColors.accent else GraphiteBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = VoidBlack,
                        border = BorderStroke(
                            1.dp,
                            if (selected) linkColors.accent.copy(alpha = 0.8f) else GraphiteBorder,
                        ),
                        modifier = Modifier.size(54.dp),
                    ) {
                        CallTransmissionCanvas(
                            style = style,
                            isIncoming = editingIncoming,
                            phase = if (editingIncoming) TransmissionPhase.INCOMING_RINGING else TransmissionPhase.ACQUIRING_SATELLITE,
                            accentColor = linkColors.accent,
                            modifier = Modifier.padding(4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                        )
                        Text(
                            text = style.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverGrey,
                        )
                    }
                    RadioButton(
                        selected = selected,
                        onClick = {
                            if (editingIncoming) {
                                onSelectIncomingAnimation(style)
                            } else {
                                onSelectOutgoingAnimation(style)
                            }
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = linkColors.accent,
                            unselectedColor = SlateGrey,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectionTabTile(
    label: String,
    subLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val linkColors = LocalLinkColors.current
    Surface(
        shape = RectangleShape,
        color = if (selected) linkColors.accent else CarbonPanel,
        border = BorderStroke(1.dp, if (selected) linkColors.accent else GraphiteBorder),
        modifier = modifier
            .height(54.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) linkColors.onAccent else linkColors.accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) linkColors.onAccent else PureWhite,
                )
            }
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) linkColors.onAccent.copy(alpha = 0.82f) else SilverGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

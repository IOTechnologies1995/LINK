package com.example.ui.screens

import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ContactItem
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey

private data class DialKey(
    val digit: Char,
    val letters: String,
)

private val DialPadRows = listOf(
    listOf(DialKey('1', "∞"), DialKey('2', "ABC"), DialKey('3', "DEF")),
    listOf(DialKey('4', "GHI"), DialKey('5', "JKL"), DialKey('6', "MNO")),
    listOf(DialKey('7', "PQRS"), DialKey('8', "TUV"), DialKey('9', "WXYZ")),
    listOf(DialKey('*', "SYM"), DialKey('0', "+"), DialKey('#', "HASH")),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerScreen(
    dialedNumber: String,
    matchedContact: ContactItem?,
    onKeyPress: (Char) -> Unit,
    onLongPressZero: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onPasteNumber: (String) -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val linkColors = LocalLinkColors.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val compactVertical = maxHeight < 580.dp
        val keyHeight: Dp = when {
            maxHeight < 540.dp -> 50.dp
            maxHeight < 650.dp -> 58.dp
            else -> 66.dp
        }
        val rowSpacing: Dp = if (compactVertical) 8.dp else 10.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Readout Display Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(4.dp),
                color = CarbonPanel.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (dialedNumber.isNotEmpty()) linkColors.accentBorderGlow else GraphiteBorder,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = if (compactVertical) 10.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TERMINAL // READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dialedNumber.isNotEmpty()) linkColors.accent else SlateGrey,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (dialedNumber.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                            type = ContactsContract.RawContacts.CONTENT_TYPE
                                            putExtra(ContactsContract.Intents.Insert.PHONE, dialedNumber)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("save_dialed_contact_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = stringResource(R.string.action_add_contact),
                                        tint = SilverGrey,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onClear,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("clear_dialed_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = SilverGrey,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        clipboard.getText()?.text?.let { onPasteNumber(it) }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("paste_number_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = stringResource(R.string.action_paste),
                                        tint = SilverGrey,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compactVertical) 4.dp else 8.dp))

                    val numberFontSize = when {
                        dialedNumber.length > 14 -> 22.sp
                        dialedNumber.length > 10 -> 26.sp
                        else -> 32.sp
                    }

                    Text(
                        text = dialedNumber.ifEmpty { stringResource(R.string.dialer_placeholder) },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = numberFontSize,
                            letterSpacing = if (dialedNumber.isEmpty()) 3.sp else 2.2.sp,
                        ),
                        color = if (dialedNumber.isEmpty()) SlateGrey else PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialed_number_display"),
                    )

                    AnimatedVisibility(
                        visible = matchedContact != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        matchedContact?.let { contact ->
                            Surface(
                                modifier = Modifier.padding(top = 8.dp),
                                shape = RoundedCornerShape(3.dp),
                                color = linkColors.accentContainer,
                                border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "${contact.name} • ${contact.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = linkColors.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Sharp Rectangular Matrix Keypad Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(rowSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DialPadRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowKeys.forEach { key ->
                            SharpRectDialKey(
                                key = key,
                                height = keyHeight,
                                onClick = { onKeyPress(key.digit) },
                                onLongClick = if (key.digit == '0') onLongPressZero else null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Primary LINK Call Action Bar (Sharp Architectural Geometry)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RectangleShape,
                    color = CarbonPanel.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, GraphiteBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.size(width = 64.dp, height = 56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SatelliteAlt,
                            contentDescription = null,
                            tint = if (dialedNumber.isNotEmpty()) linkColors.accent.copy(alpha = 0.85f) else SlateGrey.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Glowing LINK Call Trigger
                val canCall = dialedNumber.isNotBlank()
                Surface(
                    onClick = { if (canCall) onCall() },
                    enabled = canCall,
                    shape = RectangleShape,
                    color = if (canCall) linkColors.accent else ElevatedCarbon,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canCall) PureWhite.copy(alpha = 0.85f) else GraphiteBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .drawBehind {
                            if (canCall) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(linkColors.accentGlowSoft, Color.Transparent),
                                    ),
                                )
                            }
                        }
                        .testTag("call_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.action_call),
                            tint = if (canCall) linkColors.onAccent else SlateGrey,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_call),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 3.sp,
                            ),
                            color = if (canCall) linkColors.onAccent else SlateGrey,
                        )
                    }
                }

                // Backspace (Tap = delete 1, Long Press = clear all)
                Surface(
                    shape = RectangleShape,
                    color = if (dialedNumber.isNotEmpty()) CarbonPanel else CarbonPanel.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (dialedNumber.isNotEmpty()) GraphiteBorder else GraphiteBorder.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 64.dp, height = 56.dp)
                        .clip(RectangleShape)
                        .combinedClickable(
                            enabled = dialedNumber.isNotEmpty(),
                            onClick = onBackspace,
                            onLongClick = onClear,
                        )
                        .testTag("backspace_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.action_backspace),
                            tint = if (dialedNumber.isNotEmpty()) PureWhite else SlateGrey.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SharpRectDialKey(
    key: DialKey,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val linkColors = LocalLinkColors.current

    Surface(
        shape = RectangleShape,
        color = if (isPressed) linkColors.accentContainer else CarbonPanel.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (isPressed) 1.5.dp else 1.dp,
            color = if (isPressed) linkColors.accent else GraphiteBorder,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(RectangleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = linkColors.accent),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .drawBehind {
                // Subtle corner telemetry ticks for sharp precision look
                val tick = 5.dp.toPx()
                val stroke = 1.4.dp.toPx()
                val accent = if (isPressed) linkColors.accent else linkColors.accent.copy(alpha = 0.45f)
                drawLine(accent, Offset(0f, 0f), Offset(tick, 0f), stroke)
                drawLine(accent, Offset(0f, 0f), Offset(0f, tick), stroke)
                drawLine(accent, Offset(size.width - tick, size.height), Offset(size.width, size.height), stroke)
                drawLine(accent, Offset(size.width, size.height - tick), Offset(size.width, size.height), stroke)
            }
            .testTag("dial_key_${key.digit}"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = key.digit.toString(),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = if (height < 56.dp) 22.sp else 26.sp,
                ),
                color = if (isPressed) linkColors.accent else PureWhite,
            )
            Text(
                text = key.letters,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                ),
                color = if (isPressed) PureWhite else SilverGrey,
            )
        }
    }
}

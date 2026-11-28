package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarrierStatus
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey

@Composable
fun LinkHeaderBar(
    carrierStatus: CarrierStatus,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val linkColors = LocalLinkColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Brand Identity
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(4.dp),
                color = CarbonPanel,
                border = BorderStroke(1.2.dp, linkColors.accentBorderGlow),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SatelliteAlt,
                        contentDescription = null,
                        tint = linkColors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = linkColors.accent,
                )
            }
        }

        // Default Dialer / Carrier Badge + Settings Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isDefaultDialer) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = linkColors.accentContainer,
                    border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .clickable(onClick = onRequestDefaultDialer)
                        .testTag("header_set_default_dialer"),
                ) {
                    Text(
                        text = stringResource(R.string.default_dialer_action),
                        style = MaterialTheme.typography.labelSmall,
                        color = linkColors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, GraphiteBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (carrierStatus.isSimReady) SignalEmerald else SlateGrey)
                        )
                        Text(
                            text = if (carrierStatus.isSimReady) {
                                carrierStatus.operatorName
                            } else {
                                stringResource(R.string.sim_no_card)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (carrierStatus.isSimReady) PureWhite else SilverGrey,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, GraphiteBorder),
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = linkColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

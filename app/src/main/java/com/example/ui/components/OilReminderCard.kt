package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.VehicleProfile
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import java.util.Locale

@Composable
fun OilReminderCard(
    profile: VehicleProfile,
    onQuickLogOil: () -> Unit,
    onOpenService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current
    val remaining = profile.oilKmRemaining
    val statusColor = when {
        remaining <= 0 -> extras.brakeRed
        remaining <= 2000 -> extras.amberSignal
        else -> extras.emeraldReady
    }
    val statusText = when {
        remaining <= 0 -> "OVERDUE ${String.format(Locale.US, "%,.0f", -remaining)} km"
        else -> "DUE IN ${String.format(Locale.US, "%,.0f", remaining)} km"
    }

    Surface(
        onClick = onOpenService,
        modifier = modifier.testTag("oil_reminder_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (remaining <= 2000) statusColor.copy(alpha = 0.6f) else extras.cardStroke,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OilBarrel,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Oil Change",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = TelemetryFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sleek horizontal health gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(extras.cardStroke),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(profile.oilProgressFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(statusColor),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "LAST OIL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f km", profile.lastOilChangeKm),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NEXT DUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f km", profile.nextOilDueKm),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                        color = statusColor,
                        maxLines = 1,
                    )
                }

                TextButton(
                    onClick = onQuickLogOil,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("quick_log_oil_button"),
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

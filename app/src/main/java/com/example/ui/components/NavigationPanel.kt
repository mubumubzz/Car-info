package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitUiState
import java.util.Locale

@Composable
fun NavigationPanel(
    uiState: CockpitUiState,
    onQueryChange: (String) -> Unit,
    onNavigateTo: (String) -> Unit,
    expanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current
    val bearing = uiState.effectiveBearingDeg
    val headingCardinal = bearingToCardinal(bearing)
    val coordsText = if (uiState.gps.latitude != null && uiState.gps.longitude != null) {
        String.format(Locale.US, "%.4f, %.4f", uiState.gps.latitude, uiState.gps.longitude)
    } else {
        "GPS ready • Launch Maps for turn-by-turn"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extras.cardStroke),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live vector compass & road radar canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (expanded) Modifier.weight(1f) else Modifier.height(142.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawNavigationRadar(
                        bearingDeg = bearing,
                        cyanColor = extras.cyanGlow,
                        speedKmh = uiState.effectiveSpeedKmh,
                    )
                }

                // Top overlay header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(16.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Navigation",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = coordsText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    // Live Heading Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0A1018).copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, extras.cardStrokeBright),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "$headingCardinal ${bearing.toInt()}°",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = TelemetryFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color(0xFFE2E8F0),
                            )
                        }
                    }
                }
            }

            // Search bar & Quick POI Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = uiState.controls.destinationQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Search destination...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onNavigateTo(uiState.controls.destinationQuery.ifBlank { "nearest fuel station" })
                            },
                            modifier = Modifier.testTag("nav_go_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = "Start navigation",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { onNavigateTo(uiState.controls.destinationQuery) }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = extras.cardStroke,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nav_destination_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PoiChip("Fuel", Icons.Rounded.LocalGasStation, { onNavigateTo("petrol station near me") }, Modifier.weight(1f))
                    PoiChip("Service", Icons.Rounded.Build, { onNavigateTo("car service center near me") }, Modifier.weight(1f))
                    PoiChip("Parking", Icons.Rounded.LocalParking, { onNavigateTo("parking near me") }, Modifier.weight(1f))
                    PoiChip("EV", Icons.Rounded.EvStation, { onNavigateTo("EV charging station near me") }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PoiChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LocalCockpitExtras.current.cardStroke),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNavigationRadar(
    bearingDeg: Float,
    cyanColor: Color,
    speedKmh: Float,
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.56f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A1220), Color(0xFF0D1726), Color(0xFF091019)),
        )
    )

    // Rotating subtle map street grid matched to vehicle heading
    rotate(degrees = -bearingDeg, pivot = Offset(cx, cy)) {
        val gridSpacing = 44f
        val lineColor = Color(0xFF1E324B).copy(alpha = 0.55f)
        val majorColor = Color(0xFF2B4666).copy(alpha = 0.72f)
        var x = cx - w
        while (x < cx + w) {
            val isMajor = ((x / gridSpacing).toInt() % 3 == 0)
            drawLine(
                color = if (isMajor) majorColor else lineColor,
                start = Offset(x, cy - h * 1.4f),
                end = Offset(x, cy + h * 1.4f),
                strokeWidth = if (isMajor) 2.5f else 1.2f,
            )
            x += gridSpacing
        }
        var y = cy - h
        while (y < cy + h) {
            val isMajor = ((y / gridSpacing).toInt() % 3 == 0)
            drawLine(
                color = if (isMajor) majorColor else lineColor,
                start = Offset(cx - w * 1.4f, y),
                end = Offset(cx + w * 1.4f, y),
                strokeWidth = if (isMajor) 2.5f else 1.2f,
            )
            y += gridSpacing
        }
    }

    // Concentric automotive radar rings
    val maxR = minOf(w, h) * 0.42f
    drawCircle(
        color = cyanColor.copy(alpha = 0.16f),
        radius = maxR,
        center = Offset(cx, cy),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
    )
    drawCircle(
        color = cyanColor.copy(alpha = 0.25f),
        radius = maxR * 0.58f,
        center = Offset(cx, cy),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f),
    )

    // Highlighted cyan route line ahead
    val routePath = Path().apply {
        moveTo(cx, cy + 28f)
        lineTo(cx, cy - maxR * 0.65f)
        lineTo(cx + maxR * 0.42f, cy - maxR * 1.15f)
    }
    drawPath(
        path = routePath,
        color = cyanColor.copy(alpha = if (speedKmh > 1f) 0.9f else 0.55f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f, cap = StrokeCap.Round),
    )

    // Glowing vehicle position puck
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cyanColor.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, cy),
            radius = 30f,
        ),
        center = Offset(cx, cy),
        radius = 30f,
    )
    val arrow = Path().apply {
        moveTo(cx, cy - 14f)
        lineTo(cx - 10f, cy + 10f)
        lineTo(cx, cy + 5f)
        lineTo(cx + 10f, cy + 10f)
        close()
    }
    drawPath(path = arrow, color = Color.White)
}

private fun bearingToCardinal(deg: Float): String {
    val normalized = ((deg % 360f) + 360f) % 360f
    return when {
        normalized >= 337.5f || normalized < 22.5f -> "N"
        normalized < 67.5f -> "NE"
        normalized < 112.5f -> "E"
        normalized < 157.5f -> "SE"
        normalized < 202.5f -> "S"
        normalized < 247.5f -> "SW"
        normalized < 292.5f -> "W"
        else -> "NW"
    }
}

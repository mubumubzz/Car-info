package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CarPreset
import com.example.data.ServiceRecord
import com.example.data.ServiceType
import com.example.ui.components.OilReminderCard
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ServiceScreen(
    uiState: CockpitUiState,
    onPickCarPhoto: () -> Unit,
    onSelectPreset: (CarPreset) -> Unit,
    onEditProfileClick: () -> Unit,
    onAddServiceClick: () -> Unit,
    onEditServiceClick: (ServiceRecord) -> Unit,
    onDeleteServiceClick: (ServiceRecord) -> Unit,
    onQuickLogOil: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current
    val profile = uiState.profile
    val hasCustomPhoto = !profile.customPhotoPath.isNullOrBlank() && File(profile.customPhotoPath).exists()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left column: Vehicle Profile + Car Photo + Oil Reminder
                LazyColumn(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        VehicleProfileCard(
                            uiState = uiState,
                            hasCustomPhoto = hasCustomPhoto,
                            onPickCarPhoto = onPickCarPhoto,
                            onSelectPreset = onSelectPreset,
                            onEditProfileClick = onEditProfileClick,
                        )
                    }
                    item {
                        OilReminderCard(
                            profile = profile,
                            onQuickLogOil = onQuickLogOil,
                            onOpenService = onEditProfileClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Right column: Service History list
                LazyColumn(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        ServiceHistoryHeader(
                            count = uiState.serviceRecords.size,
                            onAddServiceClick = onAddServiceClick,
                        )
                    }
                    if (uiState.serviceRecords.isEmpty()) {
                        item { EmptyServiceHistoryCard() }
                    } else {
                        items(uiState.serviceRecords, key = { it.id }) { record ->
                            ServiceRecordCard(
                                record = record,
                                onClick = { onEditServiceClick(record) },
                                onDelete = { onDeleteServiceClick(record) },
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    VehicleProfileCard(
                        uiState = uiState,
                        hasCustomPhoto = hasCustomPhoto,
                        onPickCarPhoto = onPickCarPhoto,
                        onSelectPreset = onSelectPreset,
                        onEditProfileClick = onEditProfileClick,
                    )
                }
                item {
                    OilReminderCard(
                        profile = profile,
                        onQuickLogOil = onQuickLogOil,
                        onOpenService = onEditProfileClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    ServiceHistoryHeader(
                        count = uiState.serviceRecords.size,
                        onAddServiceClick = onAddServiceClick,
                    )
                }
                if (uiState.serviceRecords.isEmpty()) {
                    item { EmptyServiceHistoryCard() }
                } else {
                    items(uiState.serviceRecords, key = { it.id }) { record ->
                        ServiceRecordCard(
                            record = record,
                            onClick = { onEditServiceClick(record) },
                            onDelete = { onDeleteServiceClick(record) },
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun VehicleProfileCard(
    uiState: CockpitUiState,
    hasCustomPhoto: Boolean,
    onPickCarPhoto: () -> Unit,
    onSelectPreset: (CarPreset) -> Unit,
    onEditProfileClick: () -> Unit,
) {
    val extras = LocalCockpitExtras.current
    val profile = uiState.profile

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extras.cardStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_car_sedan_top)
                } else null

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (profile.presetEnum == CarPreset.CUSTOM && hasCustomPhoto) {
                        AsyncImage(
                            model = File(profile.customPhotoPath!!),
                            contentDescription = stringResource(R.string.cd_car_visualization),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val res = if (profile.presetEnum == CarPreset.SUV) {
                            R.drawable.img_car_suv_top
                        } else {
                            R.drawable.img_car_sedan_top
                        }
                        AsyncImage(
                            model = res,
                            contentDescription = stringResource(R.string.cd_car_visualization),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (profile.plateNumber.isNotBlank()) {
                        Text(
                            text = profile.plateNumber,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ODO: ${String.format(Locale.US, "%,.0f km", profile.odometerKm)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onEditProfileClick,
                    modifier = Modifier.testTag("edit_vehicle_profile_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit vehicle profile",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CarPreset.entries.forEach { preset ->
                    val selected = profile.presetEnum == preset
                    val clickableAction = if (preset == CarPreset.CUSTOM && !hasCustomPhoto) {
                        onPickCarPhoto
                    } else {
                        { onSelectPreset(preset) }
                    }
                    Surface(
                        onClick = clickableAction,
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else extras.cardStroke,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preset_${preset.name.lowercase()}_chip"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPickCarPhoto,
                border = BorderStroke(1.dp, extras.cardStrokeBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("service_pick_car_photo_button"),
            ) {
                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (hasCustomPhoto) "Change My Car Photo" else "Upload My Car Photo")
            }
        }
    }
}

@Composable
private fun ServiceHistoryHeader(
    count: Int,
    onAddServiceClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "Service History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$count recorded entries",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onAddServiceClick,
            modifier = Modifier
                .height(48.dp)
                .testTag("add_service_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_service), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Log Service")
        }
    }
}

@Composable
private fun EmptyServiceHistoryCard() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalCockpitExtras.current.cardStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = "No service history yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Tap 'Log Service' to record oil changes, brakes, tyres, or inspections with exact odometer readings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ServiceRecordCard(
    record: ServiceRecord,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val extras = LocalCockpitExtras.current
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    val icon = when (record.typeEnum) {
        ServiceType.OIL_CHANGE -> Icons.Rounded.OilBarrel
        ServiceType.BRAKES -> Icons.Rounded.WarningAmber
        ServiceType.TYRES -> Icons.Rounded.TireRepair
        ServiceType.BATTERY -> Icons.Rounded.BatteryChargingFull
        ServiceType.INSPECTION -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Build
    }
    val tint = when (record.typeEnum) {
        ServiceType.OIL_CHANGE -> extras.amberSignal
        ServiceType.BRAKES -> extras.brakeRed
        ServiceType.INSPECTION -> extras.emeraldReady
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extras.cardStroke),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_record_${record.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = record.title.ifBlank { record.typeEnum.label },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateFormat.format(Date(record.dateMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f km", record.odometerKm),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = TelemetryFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (record.garageName.isNotBlank() || record.notes.isNotBlank()) {
                    Text(
                        text = listOf(record.garageName, record.notes).filter { it.isNotBlank() }.joinToString(" — "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
                if (record.costAmount > 0.0) {
                    Text(
                        text = String.format(Locale.US, "Cost: %.0f", record.costAmount),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryFontFamily),
                        color = extras.emeraldReady,
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_service_${record.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete service entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ServiceRecord
import com.example.data.ServiceType
import com.example.data.VehicleProfile
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitUiState
import com.example.viewmodel.HeadlightMode

@Composable
fun EditVehicleProfileDialog(
    profile: VehicleProfile,
    onDismiss: () -> Unit,
    onSave: (name: String, plate: String, odoKm: Double, lastOilKm: Double, intervalKm: Double) -> Unit,
) {
    var name by remember(profile) { mutableStateOf(profile.name) }
    var plate by remember(profile) { mutableStateOf(profile.plateNumber) }
    var odoText by remember(profile) { mutableStateOf(profile.odometerKm.toInt().toString()) }
    var lastOilText by remember(profile) { mutableStateOf(profile.lastOilChangeKm.toInt().toString()) }
    var intervalText by remember(profile) { mutableStateOf(profile.oilIntervalKm.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vehicle & Oil Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Car Name / Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Number Plate") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_plate_input"),
                )
                OutlinedTextField(
                    value = odoText,
                    onValueChange = { odoText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Current Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_odo_input"),
                )
                OutlinedTextField(
                    value = lastOilText,
                    onValueChange = { lastOilText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Last Oil Change (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_last_oil_input"),
                )
                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { intervalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Oil Change Interval (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_interval_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        plate,
                        odoText.toDoubleOrNull() ?: profile.odometerKm,
                        lastOilText.toDoubleOrNull() ?: profile.lastOilChangeKm,
                        intervalText.toDoubleOrNull() ?: profile.oilIntervalKm,
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_profile_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ServiceRecordDialog(
    initialRecord: ServiceRecord?,
    defaultOdometerKm: Double,
    onDismiss: () -> Unit,
    onSave: (ServiceRecord) -> Unit,
) {
    var type by remember(initialRecord) {
        mutableStateOf(initialRecord?.typeEnum ?: ServiceType.OIL_CHANGE)
    }
    var title by remember(initialRecord) {
        mutableStateOf(initialRecord?.title ?: "")
    }
    var odoText by remember(initialRecord) {
        mutableStateOf((initialRecord?.odometerKm ?: defaultOdometerKm).toInt().toString())
    }
    var garage by remember(initialRecord) {
        mutableStateOf(initialRecord?.garageName ?: "")
    }
    var costText by remember(initialRecord) {
        val c = initialRecord?.costAmount ?: 0.0
        mutableStateOf(if (c > 0.0) c.toInt().toString() else "")
    }
    var notes by remember(initialRecord) {
        mutableStateOf(initialRecord?.notes ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRecord == null) "Log Service Entry" else "Edit Service Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Service Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ServiceType.entries.forEach { st ->
                        FilterChip(
                            selected = type == st,
                            onClick = { type = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    placeholder = { Text(type.label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_title_input"),
                )
                OutlinedTextField(
                    value = odoText,
                    onValueChange = { odoText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Odometer at Service (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_odo_input"),
                )
                OutlinedTextField(
                    value = garage,
                    onValueChange = { garage = it },
                    label = { Text("Service Center / Garage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Cost (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val record = ServiceRecord(
                        id = initialRecord?.id ?: 0,
                        dateMillis = initialRecord?.dateMillis ?: System.currentTimeMillis(),
                        odometerKm = odoText.toDoubleOrNull() ?: defaultOdometerKm,
                        serviceType = type.name,
                        title = title.trim().ifBlank { type.label },
                        garageName = garage.trim(),
                        notes = notes.trim(),
                        costAmount = costText.toDoubleOrNull() ?: 0.0,
                    )
                    onSave(record)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_service_record_button"),
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun VehicleControlsDialog(
    uiState: CockpitUiState,
    onToggleSimMode: (Boolean) -> Unit,
    onSetSimSpeed: (Float) -> Unit,
    onSetHeadlights: (HeadlightMode) -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extras = LocalCockpitExtras.current
    val ctrl = uiState.controls

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cockpit & Simulation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Safety Simulation Mode Banner & Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.amberSignal.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, extras.amberSignal.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Safety Simulation Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = extras.amberSignal,
                            )
                            Text(
                                text = "Test moving car, brakes & signals safely while parked.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = ctrl.isSimulationMode,
                            onCheckedChange = onToggleSimMode,
                            modifier = Modifier.testTag("sim_mode_dialog_switch"),
                        )
                    }
                }

                if (ctrl.isSimulationMode) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Simulated Speed", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${ctrl.simTargetSpeedKmh.toInt()} km/h",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = ctrl.simTargetSpeedKmh,
                            onValueChange = onSetSimSpeed,
                            valueRange = 0f..140f,
                            modifier = Modifier.testTag("sim_speed_slider"),
                        )
                    }
                }

                // Headlight Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Headlights", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeadlightMode.entries.forEach { mode ->
                            FilterChip(
                                selected = ctrl.headlightMode == mode,
                                onClick = { onSetHeadlights(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                }

                // Display Theme Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Dark Obsidian Cockpit", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Night-driving low glare theme",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.profile.darkThemeEnabled,
                        onCheckedChange = { onToggleTheme() },
                        modifier = Modifier.testTag("theme_mode_switch"),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

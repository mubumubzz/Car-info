package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.platform.BtConnectionState
import com.example.platform.BtPairedDevice
import com.example.platform.BtUiState
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily

@Composable
fun BluetoothRemoteScreen(
    btState: BtUiState,
    onRequestPermission: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartHost: () -> Unit,
    onConnectDevice: (BtPairedDevice) -> Unit,
    onDisconnect: () -> Unit,
    onSendCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ConnectionPane(
                    btState = btState,
                    onRequestPermission = onRequestPermission,
                    onRefreshDevices = onRefreshDevices,
                    onStartHost = onStartHost,
                    onConnectDevice = onConnectDevice,
                    onDisconnect = onDisconnect,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                )
                RemoteControlPadPane(
                    btState = btState,
                    onSendCommand = onSendCommand,
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ConnectionStatusCard(
                        btState = btState,
                        onRequestPermission = onRequestPermission,
                        onRefreshDevices = onRefreshDevices,
                        onStartHost = onStartHost,
                        onDisconnect = onDisconnect,
                    )
                }
                if (btState.pairedDevices.isNotEmpty() && btState.connectionState != BtConnectionState.CONNECTED) {
                    items(btState.pairedDevices, key = { it.address }) { dev ->
                        PairedDeviceRow(device = dev, onConnect = { onConnectDevice(dev) })
                    }
                }
                item {
                    RemotePadCard(
                        onSendCommand = onSendCommand,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionPane(
    btState: BtUiState,
    onRequestPermission: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartHost: () -> Unit,
    onConnectDevice: (BtPairedDevice) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ConnectionStatusCard(
                btState = btState,
                onRequestPermission = onRequestPermission,
                onRefreshDevices = onRefreshDevices,
                onStartHost = onStartHost,
                onDisconnect = onDisconnect,
            )
        }
        if (btState.pairedDevices.isNotEmpty() && btState.connectionState != BtConnectionState.CONNECTED) {
            items(btState.pairedDevices, key = { it.address }) { dev ->
                PairedDeviceRow(device = dev, onConnect = { onConnectDevice(dev) })
            }
        }
    }
}

@Composable
private fun RemoteControlPadPane(
    btState: BtUiState,
    onSendCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            RemotePadCard(onSendCommand = onSendCommand)
        }
        if (!btState.lastCommandReceived.isNullOrBlank()) {
            item {
                Text(
                    text = "Last BT Command: ${btState.lastCommandReceived}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ConnectionStatusCard(
    btState: BtUiState,
    onRequestPermission: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartHost: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val extras = LocalCockpitExtras.current
    val statusColor = when (btState.connectionState) {
        BtConnectionState.CONNECTED -> extras.emeraldReady
        BtConnectionState.HOSTING, BtConnectionState.CONNECTING -> extras.amberSignal
        BtConnectionState.ERROR -> extras.brakeRed
        BtConnectionState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (btState.connectionState == BtConnectionState.CONNECTED) statusColor else extras.cardStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        imageVector = if (btState.connectionState == BtConnectionState.CONNECTED) {
                            Icons.Rounded.BluetoothConnected
                        } else {
                            Icons.Rounded.Bluetooth
                        },
                        contentDescription = null,
                        tint = statusColor,
                    )
                    Column {
                        Text("Bluetooth Remote & Pad", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = btState.connectedDeviceName?.let { "${btState.connectionState.label} • $it" }
                                ?: btState.connectionState.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                    }
                }
            }

            Text(
                text = btState.statusDetail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!btState.hasPermission) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_grant_permission_button"),
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable Bluetooth Access")
                }
            } else if (btState.connectionState == BtConnectionState.CONNECTED || btState.connectionState == BtConnectionState.HOSTING) {
                OutlinedButton(
                    onClick = onDisconnect,
                    border = BorderStroke(1.dp, extras.brakeRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.brakeRed),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_disconnect_button"),
                ) {
                    Text("Disconnect Bluetooth")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStartHost,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("bt_start_host_button"),
                    ) {
                        Text("Start Car Host")
                    }
                    OutlinedButton(
                        onClick = onRefreshDevices,
                        border = BorderStroke(1.dp, extras.cardStrokeBright),
                        modifier = Modifier.height(48.dp).testTag("bt_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh paired devices", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PairedDeviceRow(
    device: BtPairedDevice,
    onConnect: () -> Unit,
) {
    Surface(
        onClick = onConnect,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalCockpitExtras.current.cardStroke),
        modifier = Modifier.fillMaxWidth().testTag("bt_device_${device.address}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(device.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    device.address,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Connect",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun RemotePadCard(
    onSendCommand: (String) -> Unit,
) {
    val extras = LocalCockpitExtras.current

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
            Text("Wireless Car & Game Remote", style = MaterialTheme.typography.titleMedium)

            // Car Lighting & Signals Remote
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RemoteActionChip("Lights", Icons.Rounded.Lightbulb, { onSendCommand("LIGHTS_CYCLE") }, Modifier.weight(1f))
                RemoteActionChip("Left", Icons.AutoMirrored.Rounded.ArrowBack, { onSendCommand("IND_LEFT") }, Modifier.weight(1f), extras.amberSignal)
                RemoteActionChip("Brake", Icons.Rounded.Stop, { onSendCommand("BRAKE_TOGGLE") }, Modifier.weight(1f), extras.brakeRed)
                RemoteActionChip("Right", Icons.AutoMirrored.Rounded.ArrowForward, { onSendCommand("IND_RIGHT") }, Modifier.weight(1f), extras.amberSignal)
                RemoteActionChip("Hazard", Icons.Rounded.WarningAmber, { onSendCommand("IND_HAZARD") }, Modifier.weight(1f), extras.amberSignal)
            }

            // Media & Volume Remote
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RemoteActionChip("Prev", Icons.Rounded.SkipPrevious, { onSendCommand("MEDIA_PREV") }, Modifier.weight(1f))
                RemoteActionChip("Play", Icons.Rounded.PlayArrow, { onSendCommand("MEDIA_PLAY_PAUSE") }, Modifier.weight(1f))
                RemoteActionChip("Next", Icons.Rounded.SkipNext, { onSendCommand("MEDIA_NEXT") }, Modifier.weight(1f))
                RemoteActionChip("Vol -", Icons.AutoMirrored.Rounded.VolumeDown, { onSendCommand("VOL_DOWN") }, Modifier.weight(1f))
                RemoteActionChip("Vol +", Icons.AutoMirrored.Rounded.VolumeUp, { onSendCommand("VOL_UP") }, Modifier.weight(1f))
            }

            // Wireless Bluetooth Gamepad Controls
            Text(
                text = "Bluetooth Gamepad (Highway Dodge)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSendCommand("GAME_LEFT") },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("bt_pad_left"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Steer Left")
                }
                Button(
                    onClick = { onSendCommand("GAME_BOOST") },
                    colors = ButtonDefaults.buttonColors(containerColor = extras.cyanGlow, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("bt_pad_boost"),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = "Boost")
                }
                Button(
                    onClick = { onSendCommand("GAME_RIGHT") },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("bt_pad_right"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Steer Right")
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSendCommand("TAB_GAME") },
                    border = BorderStroke(1.dp, extras.cardStrokeBright),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Game on Car")
                }
                OutlinedButton(
                    onClick = { onSendCommand("GAME_PAUSE") },
                    border = BorderStroke(1.dp, extras.cardStrokeBright),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = "Pause Game", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun RemoteActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LocalCockpitExtras.current.cardStroke),
        modifier = modifier.height(50.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint ?: MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

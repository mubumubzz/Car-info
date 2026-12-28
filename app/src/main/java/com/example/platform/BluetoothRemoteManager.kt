package com.example.platform

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

enum class BtConnectionState(val label: String) {
    IDLE("Disconnected"),
    HOSTING("Waiting for phone..."),
    CONNECTING("Connecting..."),
    CONNECTED("Connected"),
    ERROR("Connection failed"),
}

data class BtPairedDevice(
    val name: String,
    val address: String,
)

data class BtUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val hasPermission: Boolean = false,
    val connectionState: BtConnectionState = BtConnectionState.IDLE,
    val isHostingMode: Boolean = false,
    val connectedDeviceName: String? = null,
    val pairedDevices: List<BtPairedDevice> = emptyList(),
    val lastCommandReceived: String? = null,
    val statusDetail: String = "Pair your phone and 10-inch car player via Android Bluetooth settings first.",
)

/**
 * Real Android Bluetooth Classic (RFCOMM SPP) remote bridge between two DriveOS devices:
 * - Car Player runs in HOST mode (listens for incoming phone connections).
 * - Phone runs in REMOTE mode (connects to paired car player and sends live control/gamepad commands).
 */
class BluetoothRemoteManager(
    context: Context,
    private val scope: CoroutineScope,
) {
    companion object {
        private const val SERVICE_NAME = "DriveOSRemote"
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow(
        BtUiState(
            isSupported = adapter != null,
            isEnabled = adapter?.isEnabled == true,
        )
    )
    val state: StateFlow<BtUiState> = _state.asStateFlow()

    private val _incomingCommands = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val incomingCommands: SharedFlow<String> = _incomingCommands.asSharedFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null
    private var writer: BufferedWriter? = null
    private var workerJob: Job? = null

    fun onPermissionUpdated(granted: Boolean) {
        _state.update {
            it.copy(
                hasPermission = granted,
                isSupported = adapter != null,
                isEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false),
            )
        }
        if (granted) {
            refreshPairedDevices()
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val btAdapter = adapter
        if (btAdapter == null || !_state.value.hasPermission) {
            _state.update { it.copy(isEnabled = false, pairedDevices = emptyList()) }
            return
        }
        val enabled = runCatching { btAdapter.isEnabled }.getOrDefault(false)
        if (!enabled) {
            _state.update {
                it.copy(
                    isEnabled = false,
                    pairedDevices = emptyList(),
                    statusDetail = "Turn on Bluetooth to connect with your car player or phone.",
                )
            }
            return
        }

        val devices = runCatching {
            btAdapter.bondedDevices.orEmpty().map { dev: BluetoothDevice ->
                BtPairedDevice(
                    name = runCatching { dev.name }.getOrNull().takeUnless { it.isNullOrBlank() } ?: "Bluetooth Device",
                    address = dev.address,
                )
            }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())

        _state.update {
            it.copy(
                isEnabled = true,
                pairedDevices = devices,
                statusDetail = if (devices.isEmpty()) {
                    "No paired devices found. Pair your phone/car player in Android Settings."
                } else {
                    "Select your paired device or tap Start Car Host."
                },
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startHostServer() {
        if (adapter == null || !_state.value.hasPermission || !adapter.isEnabled) {
            refreshPairedDevices()
            return
        }
        disconnect()

        _state.update {
            it.copy(
                isHostingMode = true,
                connectionState = BtConnectionState.HOSTING,
                statusDetail = "Listening for DriveOS phone remote over Bluetooth...",
            )
        }

        workerJob = scope.launch(Dispatchers.IO) {
            try {
                val srv = adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SPP_UUID)
                serverSocket = srv
                val socket = srv.accept() // blocks until phone connects
                runCatching { srv.close() }
                serverSocket = null
                attachSocket(socket, hosting = true)
            } catch (e: Exception) {
                if (isActive) {
                    _state.update {
                        it.copy(
                            connectionState = BtConnectionState.IDLE,
                            isHostingMode = false,
                            statusDetail = "Bluetooth host stopped: ${e.message ?: "unavailable"}",
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, displayName: String) {
        if (adapter == null || !_state.value.hasPermission || !adapter.isEnabled) {
            refreshPairedDevices()
            return
        }
        disconnect()

        _state.update {
            it.copy(
                isHostingMode = false,
                connectionState = BtConnectionState.CONNECTING,
                connectedDeviceName = displayName,
                statusDetail = "Connecting to $displayName...",
            )
        }

        workerJob = scope.launch(Dispatchers.IO) {
            try {
                runCatching { adapter.cancelDiscovery() }
                val device = adapter.getRemoteDevice(address)
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()
                attachSocket(socket, hosting = false)
            } catch (e: Exception) {
                if (isActive) {
                    _state.update {
                        it.copy(
                            connectionState = BtConnectionState.ERROR,
                            connectedDeviceName = null,
                            statusDetail = "Could not connect to $displayName. Make sure DriveOS Car Host is running.",
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun attachSocket(socket: BluetoothSocket, hosting: Boolean) {
        activeSocket = socket
        val peerName = runCatching { socket.remoteDevice.name }.getOrNull()
            .takeUnless { it.isNullOrBlank() } ?: "DriveOS Peer"

        writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
        val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))

        _state.update {
            it.copy(
                isHostingMode = hosting,
                connectionState = BtConnectionState.CONNECTED,
                connectedDeviceName = peerName,
                statusDetail = if (hosting) {
                    "Phone remote connected: $peerName"
                } else {
                    "Controlling car player: $peerName"
                },
            )
        }

        try {
            while (socket.isConnected) {
                val line = reader.readLine() ?: break
                val cmd = line.trim()
                if (cmd.isNotEmpty()) {
                    _state.update { it.copy(lastCommandReceived = cmd) }
                    _incomingCommands.emit(cmd)
                }
            }
        } catch (_: Exception) {
            // Connection dropped
        } finally {
            disconnect()
        }
    }

    fun sendCommand(command: String): Boolean {
        val w = writer ?: return false
        scope.launch(Dispatchers.IO) {
            runCatching {
                w.write(command)
                w.newLine()
                w.flush()
            }.onFailure {
                disconnect()
            }
        }
        return true
    }

    fun disconnect() {
        workerJob?.cancel()
        workerJob = null
        runCatching { writer?.close() }
        writer = null
        runCatching { activeSocket?.close() }
        activeSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.update {
            it.copy(
                connectionState = BtConnectionState.IDLE,
                isHostingMode = false,
                connectedDeviceName = null,
            )
        }
    }
}

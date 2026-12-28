package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CarPreset
import com.example.data.DriveDatabase
import com.example.data.ServiceRecord
import com.example.data.ServiceType
import com.example.data.VehicleProfile
import com.example.data.VehicleRepository
import com.example.platform.BluetoothRemoteManager
import com.example.platform.BtConnectionState
import com.example.platform.BtUiState
import com.example.platform.GpsSnapshot
import com.example.platform.GpsTelemetryManager
import com.example.platform.MediaControlBridge
import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HeadlightMode(val label: String) {
    OFF("OFF"),
    LOW("LOW"),
    HIGH("HIGH"),
}

enum class IndicatorMode {
    OFF,
    LEFT,
    RIGHT,
    HAZARD,
}

enum class DriveGear(val code: String) {
    P("P"),
    R("R"),
    N("N"),
    D("D"),
}

enum class CockpitTab(val label: String) {
    COCKPIT("Cockpit"),
    NAV("Nav"),
    MUSIC("Music"),
    SERVICE("Service"),
    REMOTE("Remote"),
    GAME("Game"),
}

data class VehicleControlState(
    val headlightMode: HeadlightMode = HeadlightMode.LOW,
    val indicatorMode: IndicatorMode = IndicatorMode.OFF,
    val manualBrakeActive: Boolean = false,
    val selectedGear: DriveGear = DriveGear.P,
    val isSimulationMode: Boolean = false,
    val simTargetSpeedKmh: Float = 68f,
    val simHeadingDeg: Float = 24f,
    val activeTab: CockpitTab = CockpitTab.COCKPIT,
    val tripDistanceKm: Double = 0.0,
    val maxSpeedKmh: Float = 0f,
    val volumeFraction: Float = 0.65f,
    val mediaPlayingHint: Boolean = false,
    val activeTrackLabel: String = "System Media Output",
    val destinationQuery: String = "",
    val statusBannerMessage: String? = null,
    val locationPermissionGranted: Boolean = false,
    val gameHighScore: Int = 0,
)

data class CockpitUiState(
    val profile: VehicleProfile = VehicleProfile(),
    val serviceRecords: List<ServiceRecord> = emptyList(),
    val controls: VehicleControlState = VehicleControlState(),
    val gps: GpsSnapshot = GpsSnapshot(),
    val btState: BtUiState = BtUiState(),
    val effectiveSpeedKmh: Float = 0f,
    val effectiveBearingDeg: Float = 0f,
    val isBrakeLit: Boolean = false,
    val effectiveGear: DriveGear = DriveGear.P,
)

class DriveViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = DriveDatabase.getInstance(application).vehicleDao()
    private val repository = VehicleRepository(application, dao)
    private val gpsManager = GpsTelemetryManager(application)
    private val prefs = application.getSharedPreferences("driveos_prefs", Context.MODE_PRIVATE)
    val mediaBridge = MediaControlBridge(application)
    val btManager = BluetoothRemoteManager(application, viewModelScope)

    private val _gameInputEvents = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val gameInputEvents: SharedFlow<String> = _gameInputEvents.asSharedFlow()

    private val _controls = MutableStateFlow(
        VehicleControlState(
            volumeFraction = mediaBridge.getVolumeFraction(),
            mediaPlayingHint = mediaBridge.isSystemMusicActive(),
            gameHighScore = prefs.getInt("arcade_high_score", 0),
        )
    )

    private val _simSpeedCurrent = MutableStateFlow(0f)
    private val _odometerSessionDelta = MutableStateFlow(0.0)
    private var accumulatedUnsavedKm = 0.0

    val uiState: StateFlow<CockpitUiState> = combine(
        repository.vehicleProfile,
        repository.serviceRecords,
        _controls,
        combine(gpsManager.snapshot, btManager.state) { g, b -> g to b },
        combine(_simSpeedCurrent, _odometerSessionDelta) { simSpd, delta -> simSpd to delta },
    ) { profileOpt, records, controls, (gps, btState), (simSpeed, odoDelta) ->
        val baseProfile = profileOpt ?: VehicleProfile()
        val liveProfile = baseProfile.copy(odometerKm = baseProfile.odometerKm + odoDelta)
        val effSpeed = if (controls.isSimulationMode) simSpeed else gps.speedKmh
        val effBearing = if (controls.isSimulationMode) controls.simHeadingDeg else gps.bearingDeg
        val autoBrake = if (controls.isSimulationMode) false else gps.isBrakingAuto
        val isBraking = controls.manualBrakeActive || autoBrake
        val effGear = when {
            controls.selectedGear == DriveGear.R || controls.selectedGear == DriveGear.N -> controls.selectedGear
            effSpeed > 1.5f -> DriveGear.D
            else -> DriveGear.P
        }
        CockpitUiState(
            profile = liveProfile,
            serviceRecords = records,
            controls = controls,
            gps = gps,
            btState = btState,
            effectiveSpeedKmh = effSpeed,
            effectiveBearingDeg = effBearing,
            isBrakeLit = isBraking,
            effectiveGear = effGear,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CockpitUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
        // Listen for incoming Bluetooth commands from paired phone remote
        viewModelScope.launch {
            btManager.incomingCommands.collect { cmd ->
                handleIncomingRemoteCommand(cmd)
            }
        }
        // Smooth telemetry & simulation loop (100ms tick)
        viewModelScope.launch {
            while (true) {
                delay(100L)
                val ctrl = _controls.value
                val gps = gpsManager.snapshot.value

                if (ctrl.isSimulationMode) {
                    val target = if (ctrl.manualBrakeActive || ctrl.selectedGear == DriveGear.P) {
                        0f
                    } else {
                        ctrl.simTargetSpeedKmh
                    }
                    val curr = _simSpeedCurrent.value
                    val rate = if (ctrl.manualBrakeActive) 8.5f else if (target > curr) 2.2f else 3.2f
                    val next = when {
                        target > curr -> (curr + rate).coerceAtMost(target)
                        target < curr -> (curr - rate).coerceAtLeast(target)
                        else -> curr
                    }
                    _simSpeedCurrent.value = next

                    // Gentle curve drift during sim drive so compass feels alive
                    if (next > 5f) {
                        val deltaKm = (next / 36000.0) // 100ms slice
                        _controls.update {
                            val steerDrift = when (it.indicatorMode) {
                                IndicatorMode.LEFT -> -0.6f
                                IndicatorMode.RIGHT -> 0.6f
                                else -> 0f
                            }
                            it.copy(
                                tripDistanceKm = it.tripDistanceKm + deltaKm,
                                maxSpeedKmh = maxOf(it.maxSpeedKmh, next),
                                simHeadingDeg = ((it.simHeadingDeg + steerDrift) + 360f) % 360f,
                            )
                        }
                    }
                } else {
                    _simSpeedCurrent.value = 0f
                    if (gps.deltaDistanceKm > 0.0) {
                        val addKm = gps.deltaDistanceKm
                        gpsManager.consumeDistance()
                        accumulatedUnsavedKm += addKm
                        _odometerSessionDelta.update { it + addKm }
                        _controls.update {
                            it.copy(
                                tripDistanceKm = it.tripDistanceKm + addKm,
                                maxSpeedKmh = maxOf(it.maxSpeedKmh, gps.speedKmh),
                            )
                        }
                        if (accumulatedUnsavedKm >= 0.25) {
                            flushOdometer()
                        }
                    } else if (gps.speedKmh > ctrl.maxSpeedKmh) {
                        _controls.update { it.copy(maxSpeedKmh = gps.speedKmh) }
                    }
                }
            }
        }

        // Sync system volume state periodically so hardware steering-wheel keys stay reflected
        viewModelScope.launch {
            while (true) {
                delay(1500L)
                _controls.update {
                    it.copy(
                        volumeFraction = mediaBridge.getVolumeFraction(),
                        mediaPlayingHint = mediaBridge.isSystemMusicActive(),
                    )
                }
            }
        }
    }

    private fun flushOdometer() {
        val delta = accumulatedUnsavedKm
        if (delta <= 0.0) return
        accumulatedUnsavedKm = 0.0
        viewModelScope.launch {
            val base = uiState.value.profile.odometerKm
            repository.updateOdometer(base)
            _odometerSessionDelta.value = 0.0
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _controls.update { it.copy(locationPermissionGranted = granted) }
        if (granted) {
            gpsManager.startUpdates()
        }
    }

    fun selectTab(tab: CockpitTab) {
        _controls.update { it.copy(activeTab = tab) }
    }

    fun cycleHeadlights() {
        _controls.update {
            val next = when (it.headlightMode) {
                HeadlightMode.OFF -> HeadlightMode.LOW
                HeadlightMode.LOW -> HeadlightMode.HIGH
                HeadlightMode.HIGH -> HeadlightMode.OFF
            }
            it.copy(headlightMode = next)
        }
    }

    fun setHeadlights(mode: HeadlightMode) {
        _controls.update { it.copy(headlightMode = mode) }
    }

    fun toggleLeftIndicator() {
        _controls.update {
            val next = if (it.indicatorMode == IndicatorMode.LEFT) IndicatorMode.OFF else IndicatorMode.LEFT
            it.copy(indicatorMode = next)
        }
    }

    fun toggleRightIndicator() {
        _controls.update {
            val next = if (it.indicatorMode == IndicatorMode.RIGHT) IndicatorMode.OFF else IndicatorMode.RIGHT
            it.copy(indicatorMode = next)
        }
    }

    fun toggleHazard() {
        _controls.update {
            val next = if (it.indicatorMode == IndicatorMode.HAZARD) IndicatorMode.OFF else IndicatorMode.HAZARD
            it.copy(indicatorMode = next)
        }
    }

    fun setManualBrake(active: Boolean) {
        _controls.update { it.copy(manualBrakeActive = active) }
    }

    fun toggleManualBrake() {
        _controls.update { it.copy(manualBrakeActive = !it.manualBrakeActive) }
    }

    fun selectGear(gear: DriveGear) {
        _controls.update {
            val shouldStartSimDrive = gear == DriveGear.D && it.isSimulationMode && it.simTargetSpeedKmh < 10f
            it.copy(
                selectedGear = gear,
                simTargetSpeedKmh = if (shouldStartSimDrive) 64f else it.simTargetSpeedKmh,
            )
        }
    }

    fun toggleSimulationMode(enabled: Boolean) {
        _controls.update {
            it.copy(
                isSimulationMode = enabled,
                selectedGear = if (enabled) DriveGear.D else DriveGear.P,
                simTargetSpeedKmh = if (enabled) 68f else it.simTargetSpeedKmh,
                manualBrakeActive = false,
            )
        }
        if (!enabled) {
            _simSpeedCurrent.value = 0f
        }
    }

    fun setSimTargetSpeed(kmh: Float) {
        _controls.update {
            it.copy(
                simTargetSpeedKmh = kmh.coerceIn(0f, 160f),
                selectedGear = if (kmh > 1f) DriveGear.D else DriveGear.P,
            )
        }
    }

    fun updateDestinationQuery(query: String) {
        _controls.update { it.copy(destinationQuery = query) }
    }

    fun resetTripStats() {
        _controls.update { it.copy(tripDistanceKm = 0.0, maxSpeedKmh = 0f) }
    }

    fun onVolumeChanged(fraction: Float) {
        mediaBridge.setVolumeFraction(fraction)
        _controls.update { it.copy(volumeFraction = fraction.coerceIn(0f, 1f)) }
    }

    fun onMediaPlayPause() {
        mediaBridge.dispatchPlayPause()
        _controls.update { it.copy(mediaPlayingHint = !it.mediaPlayingHint) }
    }

    fun onMediaNext() {
        mediaBridge.dispatchNext()
    }

    fun onMediaPrevious() {
        mediaBridge.dispatchPrevious()
    }

    fun setStatusBanner(message: String?) {
        _controls.update { it.copy(statusBannerMessage = message) }
    }

    fun selectCarPreset(preset: CarPreset) {
        viewModelScope.launch {
            val current = uiState.value.profile
            repository.saveProfile(current.copy(modelPreset = preset.name))
        }
    }

    fun saveCustomCarPhoto(uri: Uri) {
        viewModelScope.launch {
            val path = repository.persistCarPhotoFromUri(uri)
            if (path != null) {
                val current = uiState.value.profile
                repository.saveProfile(
                    current.copy(
                        customPhotoPath = path,
                        modelPreset = CarPreset.CUSTOM.name,
                    )
                )
                setStatusBanner("Car photo updated")
            } else {
                setStatusBanner("Could not load selected photo")
            }
        }
    }

    fun saveVehicleProfile(
        name: String,
        plateNumber: String,
        odometerKm: Double,
        lastOilChangeKm: Double,
        oilIntervalKm: Double,
    ) {
        viewModelScope.launch {
            val current = uiState.value.profile
            _odometerSessionDelta.value = 0.0
            accumulatedUnsavedKm = 0.0
            repository.saveProfile(
                current.copy(
                    name = name.ifBlank { "My Car" },
                    plateNumber = plateNumber.trim().uppercase(),
                    odometerKm = odometerKm.coerceAtLeast(0.0),
                    lastOilChangeKm = lastOilChangeKm.coerceAtLeast(0.0),
                    oilIntervalKm = oilIntervalKm.coerceAtLeast(1000.0),
                )
            )
            setStatusBanner("Vehicle profile saved")
        }
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            val current = uiState.value.profile
            repository.saveProfile(current.copy(darkThemeEnabled = !current.darkThemeEnabled))
        }
    }

    fun logQuickOilChange() {
        viewModelScope.launch {
            val profile = uiState.value.profile
            val record = ServiceRecord(
                dateMillis = System.currentTimeMillis(),
                odometerKm = profile.odometerKm,
                serviceType = ServiceType.OIL_CHANGE.name,
                title = "Engine Oil & Filter Change",
                garageName = "",
                notes = "Quick reset from cockpit",
                costAmount = 0.0,
            )
            repository.saveServiceRecord(record)
            setStatusBanner("Oil change logged at ${profile.odometerKm.toInt()} km")
        }
    }

    fun saveServiceRecord(record: ServiceRecord) {
        viewModelScope.launch {
            repository.saveServiceRecord(record)
            setStatusBanner("${record.typeEnum.label} saved")
        }
    }

    fun deleteServiceRecord(record: ServiceRecord) {
        viewModelScope.launch {
            repository.deleteServiceRecord(record)
            setStatusBanner("Service entry removed")
        }
    }

    fun sendOrExecuteRemoteCommand(cmd: String) {
        if (btManager.state.value.connectionState == BtConnectionState.CONNECTED && !btManager.state.value.isHostingMode) {
            val sent = btManager.sendCommand(cmd)
            if (!sent) {
                setStatusBanner("Bluetooth disconnected")
            }
        } else {
            // Also work directly locally on the same device if not connected as a phone remote
            handleIncomingRemoteCommand(cmd)
        }
    }

    private fun handleIncomingRemoteCommand(cmd: String) {
        when {
            cmd == "LIGHTS_CYCLE" -> cycleHeadlights()
            cmd == "IND_LEFT" -> toggleLeftIndicator()
            cmd == "IND_RIGHT" -> toggleRightIndicator()
            cmd == "IND_HAZARD" -> toggleHazard()
            cmd == "BRAKE_TOGGLE" -> toggleManualBrake()
            cmd == "MEDIA_PLAY_PAUSE" -> onMediaPlayPause()
            cmd == "MEDIA_NEXT" -> onMediaNext()
            cmd == "MEDIA_PREV" -> onMediaPrevious()
            cmd == "VOL_UP" -> {
                mediaBridge.adjustVolumeStep(up = true)
                _controls.update { it.copy(volumeFraction = mediaBridge.getVolumeFraction()) }
            }
            cmd == "VOL_DOWN" -> {
                mediaBridge.adjustVolumeStep(up = false)
                _controls.update { it.copy(volumeFraction = mediaBridge.getVolumeFraction()) }
            }
            cmd == "TAB_GAME" -> selectTab(CockpitTab.GAME)
            cmd == "TAB_COCKPIT" -> selectTab(CockpitTab.COCKPIT)
            cmd.startsWith("GAME_") -> {
                if (_controls.value.activeTab != CockpitTab.GAME) {
                    selectTab(CockpitTab.GAME)
                }
                _gameInputEvents.tryEmit(cmd)
            }
        }
    }

    fun saveGameHighScore(score: Int) {
        if (score > _controls.value.gameHighScore) {
            prefs.edit().putInt("arcade_high_score", score).apply()
            _controls.update { it.copy(gameHighScore = score) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        gpsManager.stopUpdates()
        btManager.disconnect()
    }
}

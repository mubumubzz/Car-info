package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ServiceRecord
import com.example.platform.NavigationIntents
import com.example.ui.screens.ArcadeScreen
import com.example.ui.screens.BluetoothRemoteScreen
import com.example.ui.screens.CockpitScreen
import com.example.ui.screens.EditVehicleProfileDialog
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NavScreen
import com.example.ui.screens.ServiceRecordDialog
import com.example.ui.screens.ServiceScreen
import com.example.ui.screens.VehicleControlsDialog
import com.example.ui.theme.DriveOSTheme
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitTab
import com.example.viewmodel.CockpitUiState
import com.example.viewmodel.DriveViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: DriveViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            DriveOSTheme(darkTheme = uiState.profile.darkThemeEnabled) {
                DriveOSApp(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DriveOSApp(
    uiState: CockpitUiState,
    viewModel: DriveViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showControlsDialog by remember { mutableStateOf(false) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var editingServiceRecord by remember { mutableStateOf<ServiceRecord?>(null) }

    // Zero-permission Android Photo Picker for user's own car photo
    val carPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomCarPhoto(uri)
        }
    }

    // Runtime location permission flow for live GPS speed & odometer
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    // Runtime Bluetooth permission flow (API 31+ BLUETOOTH_CONNECT & BLUETOOTH_SCAN)
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            grants[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            true
        }
        viewModel.btManager.onPermissionUpdated(granted)
    }

    val requestBluetoothAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                )
            )
        } else {
            viewModel.btManager.onPermissionUpdated(true)
        }
    }

    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            viewModel.onLocationPermissionResult(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }

        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        viewModel.btManager.onPermissionUpdated(btGranted)
    }

    // Display transient feedback messages
    LaunchedEffect(uiState.controls.statusBannerMessage) {
        val msg = uiState.controls.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.setStatusBanner(null)
        }
    }

    // Handle Back button cleanly when inside secondary tabs
    if (uiState.controls.activeTab != CockpitTab.COCKPIT) {
        BackHandler {
            viewModel.selectTab(CockpitTab.COCKPIT)
        }
    }

    val openNavigation: (String) -> Unit = { query ->
        val ok = NavigationIntents.launchNavigation(context, query)
        if (!ok) {
            viewModel.setStatusBanner("No maps app found to start navigation")
        }
    }

    val openMusicApp: () -> Unit = {
        val ok = viewModel.mediaBridge.launchSystemMusicApp()
        if (!ok) {
            viewModel.setStatusBanner("No default music app found")
        }
    }

    val launchPhotoPicker: () -> Unit = {
        carPhotoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CockpitStatusBar(
                uiState = uiState,
                onToggleTheme = viewModel::toggleThemeMode,
                onOpenControls = { showControlsDialog = true },
            )
        },
        bottomBar = {
            TeslaBottomDock(
                activeTab = uiState.controls.activeTab,
                onSelectTab = viewModel::selectTab,
                onOpenControls = { showControlsDialog = true },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState.controls.activeTab) {
                CockpitTab.COCKPIT -> CockpitScreen(
                    uiState = uiState,
                    onCycleHeadlights = viewModel::cycleHeadlights,
                    onToggleLeft = viewModel::toggleLeftIndicator,
                    onToggleRight = viewModel::toggleRightIndicator,
                    onToggleHazard = viewModel::toggleHazard,
                    onSetManualBrake = viewModel::setManualBrake,
                    onToggleManualBrake = viewModel::toggleManualBrake,
                    onSelectGear = viewModel::selectGear,
                    onToggleSimMode = {
                        viewModel.toggleSimulationMode(!uiState.controls.isSimulationMode)
                    },
                    onPickCarPhoto = launchPhotoPicker,
                    onQueryChange = viewModel::updateDestinationQuery,
                    onNavigateTo = openNavigation,
                    onPlayPause = viewModel::onMediaPlayPause,
                    onNext = viewModel::onMediaNext,
                    onPrevious = viewModel::onMediaPrevious,
                    onVolumeChange = viewModel::onVolumeChanged,
                    onOpenMusicApp = openMusicApp,
                    onQuickLogOil = viewModel::logQuickOilChange,
                    onOpenTab = viewModel::selectTab,
                )

                CockpitTab.NAV -> NavScreen(
                    uiState = uiState,
                    onQueryChange = viewModel::updateDestinationQuery,
                    onNavigateTo = openNavigation,
                    onOpenMapApp = {
                        val ok = NavigationIntents.openMapsHome(
                            context = context,
                            latitude = uiState.gps.latitude,
                            longitude = uiState.gps.longitude,
                        )
                        if (!ok) viewModel.setStatusBanner("No maps app installed")
                    },
                    onResetTrip = viewModel::resetTripStats,
                )

                CockpitTab.MUSIC -> MusicScreen(
                    uiState = uiState,
                    onPlayPause = viewModel::onMediaPlayPause,
                    onNext = viewModel::onMediaNext,
                    onPrevious = viewModel::onMediaPrevious,
                    onVolumeChange = viewModel::onVolumeChanged,
                    onOpenMusicApp = openMusicApp,
                )

                CockpitTab.SERVICE -> ServiceScreen(
                    uiState = uiState,
                    onPickCarPhoto = launchPhotoPicker,
                    onSelectPreset = viewModel::selectCarPreset,
                    onEditProfileClick = { showProfileDialog = true },
                    onAddServiceClick = {
                        editingServiceRecord = null
                        showServiceDialog = true
                    },
                    onEditServiceClick = { record ->
                        editingServiceRecord = record
                        showServiceDialog = true
                    },
                    onDeleteServiceClick = viewModel::deleteServiceRecord,
                    onQuickLogOil = viewModel::logQuickOilChange,
                )

                CockpitTab.REMOTE -> BluetoothRemoteScreen(
                    btState = uiState.btState,
                    onRequestPermission = requestBluetoothAccess,
                    onRefreshDevices = { viewModel.btManager.refreshPairedDevices() },
                    onStartHost = { viewModel.btManager.startHostServer() },
                    onConnectDevice = { dev ->
                        viewModel.btManager.connectToDevice(dev.address, dev.name)
                    },
                    onDisconnect = { viewModel.btManager.disconnect() },
                    onSendCommand = viewModel::sendOrExecuteRemoteCommand,
                )

                CockpitTab.GAME -> ArcadeScreen(
                    gameInputEvents = viewModel.gameInputEvents,
                    btState = uiState.btState.connectionState,
                    highScore = uiState.controls.gameHighScore,
                    onHighScoreBeat = viewModel::saveGameHighScore,
                )
            }
        }
    }

    if (showProfileDialog) {
        EditVehicleProfileDialog(
            profile = uiState.profile,
            onDismiss = { showProfileDialog = false },
            onSave = viewModel::saveVehicleProfile,
        )
    }

    if (showServiceDialog) {
        ServiceRecordDialog(
            initialRecord = editingServiceRecord,
            defaultOdometerKm = uiState.profile.odometerKm,
            onDismiss = { showServiceDialog = false },
            onSave = viewModel::saveServiceRecord,
        )
    }

    if (showControlsDialog) {
        VehicleControlsDialog(
            uiState = uiState,
            onToggleSimMode = viewModel::toggleSimulationMode,
            onSetSimSpeed = viewModel::setSimTargetSpeed,
            onSetHeadlights = viewModel::setHeadlights,
            onToggleTheme = viewModel::toggleThemeMode,
            onDismiss = { showControlsDialog = false },
        )
    }
}

@Composable
private fun CockpitStatusBar(
    uiState: CockpitUiState,
    onToggleTheme: () -> Unit,
    onOpenControls: () -> Unit,
) {
    val extras = LocalCockpitExtras.current
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "DriveOS",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = uiState.profile.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (uiState.controls.isSimulationMode) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extras.amberSignal.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extras.amberSignal.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Text(
                        text = "SIMULATION",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = extras.amberSignal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = clockText,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryFontFamily),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(end = 4.dp),
            )

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("topbar_theme_button"),
            ) {
                Icon(
                    imageVector = if (uiState.profile.darkThemeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle display theme",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onOpenControls,
                modifier = Modifier.testTag("topbar_controls_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Cockpit and simulation controls",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun TeslaBottomDock(
    activeTab: CockpitTab,
    onSelectTab: (CockpitTab) -> Unit,
    onOpenControls: () -> Unit,
) {
    val extras = LocalCockpitExtras.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = 0.8.dp, color = extras.cardStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockItem(
                label = CockpitTab.COCKPIT.label,
                icon = Icons.Rounded.DirectionsCar,
                selected = activeTab == CockpitTab.COCKPIT,
                onClick = { onSelectTab(CockpitTab.COCKPIT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_cockpit_tab"),
            )
            DockItem(
                label = CockpitTab.NAV.label,
                icon = Icons.Rounded.Navigation,
                selected = activeTab == CockpitTab.NAV,
                onClick = { onSelectTab(CockpitTab.NAV) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_nav_tab"),
            )
            DockItem(
                label = CockpitTab.MUSIC.label,
                icon = Icons.Rounded.MusicNote,
                selected = activeTab == CockpitTab.MUSIC,
                onClick = { onSelectTab(CockpitTab.MUSIC) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_music_tab"),
            )
            DockItem(
                label = CockpitTab.SERVICE.label,
                icon = Icons.Rounded.Build,
                selected = activeTab == CockpitTab.SERVICE,
                onClick = { onSelectTab(CockpitTab.SERVICE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_service_tab"),
            )
            DockItem(
                label = CockpitTab.REMOTE.label,
                icon = Icons.Rounded.Bluetooth,
                selected = activeTab == CockpitTab.REMOTE,
                onClick = { onSelectTab(CockpitTab.REMOTE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_remote_tab"),
            )
            DockItem(
                label = CockpitTab.GAME.label,
                icon = Icons.Rounded.SportsEsports,
                selected = activeTab == CockpitTab.GAME,
                onClick = { onSelectTab(CockpitTab.GAME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_game_tab"),
            )
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else Color.Transparent,
        modifier = modifier.height(50.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

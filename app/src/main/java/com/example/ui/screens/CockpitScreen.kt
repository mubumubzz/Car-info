package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiveCarStage
import com.example.ui.components.MusicPanel
import com.example.ui.components.NavigationPanel
import com.example.ui.components.OilReminderCard
import com.example.viewmodel.CockpitTab
import com.example.viewmodel.CockpitUiState
import com.example.viewmodel.DriveGear

@Composable
fun CockpitScreen(
    uiState: CockpitUiState,
    onCycleHeadlights: () -> Unit,
    onToggleLeft: () -> Unit,
    onToggleRight: () -> Unit,
    onToggleHazard: () -> Unit,
    onSetManualBrake: (Boolean) -> Unit,
    onToggleManualBrake: () -> Unit,
    onSelectGear: (DriveGear) -> Unit,
    onToggleSimMode: () -> Unit,
    onPickCarPhoto: () -> Unit,
    onQueryChange: (String) -> Unit,
    onNavigateTo: (String) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenMusicApp: () -> Unit,
    onQuickLogOil: () -> Unit,
    onOpenTab: (CockpitTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideHeadUnit = maxWidth >= 600.dp

        if (isWideHeadUnit) {
            // Authentic Tesla 10-Inch Widescreen Car Player Split-Cockpit (fits 853x480dp to 1280x720dp with zero clipping)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // LEFT: Live Moving Car Stage (36% width)
                LiveCarStage(
                    uiState = uiState,
                    onCycleHeadlights = onCycleHeadlights,
                    onToggleLeft = onToggleLeft,
                    onToggleRight = onToggleRight,
                    onToggleHazard = onToggleHazard,
                    onSetManualBrake = onSetManualBrake,
                    onToggleManualBrake = onToggleManualBrake,
                    onSelectGear = onSelectGear,
                    onToggleSimMode = onToggleSimMode,
                    onPickCarPhoto = onPickCarPhoto,
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight(),
                )

                // RIGHT: Navigation Map Top + Side-by-Side Music & Oil Bottom (64% width)
                Column(
                    modifier = Modifier
                        .weight(0.64f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NavigationPanel(
                        uiState = uiState,
                        onQueryChange = onQueryChange,
                        onNavigateTo = onNavigateTo,
                        expanded = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MusicPanel(
                            uiState = uiState,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onVolumeChange = onVolumeChange,
                            onOpenMusicApp = onOpenMusicApp,
                            compact = true,
                            modifier = Modifier.weight(0.58f),
                        )
                        OilReminderCard(
                            profile = uiState.profile,
                            onQuickLogOil = onQuickLogOil,
                            onOpenService = { onOpenTab(CockpitTab.SERVICE) },
                            modifier = Modifier.weight(0.42f),
                        )
                    }
                }
            }
        } else {
            // Portrait Phone / Compact View
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    LiveCarStage(
                        uiState = uiState,
                        onCycleHeadlights = onCycleHeadlights,
                        onToggleLeft = onToggleLeft,
                        onToggleRight = onToggleRight,
                        onToggleHazard = onToggleHazard,
                        onSetManualBrake = onSetManualBrake,
                        onToggleManualBrake = onToggleManualBrake,
                        onSelectGear = onSelectGear,
                        onToggleSimMode = onToggleSimMode,
                        onPickCarPhoto = onPickCarPhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(430.dp),
                    )
                }
                item {
                    OilReminderCard(
                        profile = uiState.profile,
                        onQuickLogOil = onQuickLogOil,
                        onOpenService = { onOpenTab(CockpitTab.SERVICE) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    MusicPanel(
                        uiState = uiState,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onVolumeChange = onVolumeChange,
                        onOpenMusicApp = onOpenMusicApp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    NavigationPanel(
                        uiState = uiState,
                        onQueryChange = onQueryChange,
                        onNavigateTo = onNavigateTo,
                        expanded = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

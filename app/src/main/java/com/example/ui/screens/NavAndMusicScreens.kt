package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import com.example.ui.components.MusicPanel
import com.example.ui.components.NavigationPanel
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitUiState
import java.util.Locale

@Composable
fun NavScreen(
    uiState: CockpitUiState,
    onQueryChange: (String) -> Unit,
    onNavigateTo: (String) -> Unit,
    onOpenMapApp: () -> Unit,
    onResetTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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

        // Live Trip Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryStatCard(
                label = "TRIP DIST",
                value = String.format(Locale.US, "%.2f km", uiState.controls.tripDistanceKm),
                modifier = Modifier.weight(1f),
            )
            TelemetryStatCard(
                label = "MAX SPEED",
                value = "${uiState.controls.maxSpeedKmh.toInt()} km/h",
                modifier = Modifier.weight(1f),
            )
            TelemetryStatCard(
                label = "GPS ACC",
                value = if (uiState.gps.hasFix) "±${uiState.gps.accuracyMeters.toInt()}m" else "--",
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onOpenMapApp,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("open_maps_button"),
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Open Maps")
            }
            OutlinedButton(
                onClick = onResetTrip,
                border = BorderStroke(1.dp, extras.cardStrokeBright),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reset_trip_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Reset Trip")
            }
        }
    }
}

@Composable
fun MusicScreen(
    uiState: CockpitUiState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenMusicApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_drive)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, extras.cardStroke),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_album_drive,
                        contentDescription = stringResource(R.string.cd_album_art),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    )
                    Text(
                        text = "Cabin Audio System",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Controls your active Android head-unit player (Spotify, YouTube Music, Bluetooth Audio) & live system volume.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            MusicPanel(
                uiState = uiState,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onVolumeChange = onVolumeChange,
                onOpenMusicApp = onOpenMusicApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
            )
        }

        item {
            Button(
                onClick = onOpenMusicApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(50.dp)
                    .testTag("launch_music_player_cta"),
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Launch Music App")
                Spacer(modifier = Modifier.size(8.dp))
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TelemetryStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalCockpitExtras.current.cardStroke),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = TelemetryFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

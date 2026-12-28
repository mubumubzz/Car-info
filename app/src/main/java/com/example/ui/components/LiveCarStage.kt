package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CarPreset
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import com.example.viewmodel.CockpitUiState
import com.example.viewmodel.DriveGear
import com.example.viewmodel.HeadlightMode
import com.example.viewmodel.IndicatorMode
import java.io.File
import java.util.Locale
import kotlin.math.sin

@Composable
fun LiveCarStage(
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
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current
    val speed = uiState.effectiveSpeedKmh
    val isSim = uiState.controls.isSimulationMode
    val headlightMode = uiState.controls.headlightMode
    val indicatorMode = uiState.controls.indicatorMode
    val isBrakeLit = uiState.isBrakeLit

    // Smooth road scroll driven by real frame delta proportional to speed (km/h)
    var roadPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(speed > 0.5f) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val velocityNorm = (speed / 28f).coerceIn(0f, 6.2f)
                    roadPhase = (roadPhase + dtSec * velocityNorm) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    // Authentic automotive rhythmic 500ms turn signal pulse
    val blinkTransition = rememberInfiniteTransition(label = "signal_blink")
    val blinkPhase by blinkTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "blink_phase",
    )
    val signalOn = blinkPhase > 0.42f

    val swayOffset = if (speed > 4f) {
        (sin(roadPhase * Math.PI * 2.0) * (speed / 120f).coerceAtMost(1f) * 2.2f).toFloat()
    } else 0f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF090D14),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSim) extras.amberSignal.copy(alpha = 0.55f) else extras.cardStroke,
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Main animated live road & car canvas
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            ) {
                val carWidth = (maxWidth * 0.44f).coerceIn(112.dp, 210.dp)
                val carHeight = (maxHeight * 0.56f).coerceIn(170.dp, 330.dp)
                val hasCustomPhoto = uiState.profile.presetEnum == CarPreset.CUSTOM &&
                    !uiState.profile.customPhotoPath.isNullOrBlank() &&
                    File(uiState.profile.customPhotoPath).exists()

                // 1. Live perspective highway asphalt + lane markings + speed lines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawMovingHighway(
                        roadPhase = roadPhase,
                        speedKmh = speed,
                        headlightMode = headlightMode,
                        isBrakeLit = isBrakeLit,
                        amberColor = extras.amberSignal,
                        brakeColor = extras.brakeRed,
                        cyanColor = extras.cyanGlow,
                    )
                }

                // 2. Reactive headlight beams projecting ABOVE the front bumper
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f + swayOffset.dp.toPx()
                    val cy = size.height * 0.53f
                    val cw = carWidth.toPx()
                    val ch = carHeight.toPx()

                    drawCarLightingBeams(
                        cx = cx,
                        cy = cy,
                        cw = cw,
                        ch = ch,
                        headlightMode = headlightMode,
                        isBrakeLit = isBrakeLit,
                        indicatorMode = indicatorMode,
                        signalOn = signalOn,
                        brakeColor = extras.brakeRed,
                        amberColor = extras.amberSignal,
                        cyanGlow = extras.cyanGlow,
                    )
                }

                // 3. Center Car Visual (User photo OR studio transparent top-down Sedan/SUV)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(
                            if (uiState.profile.presetEnum == CarPreset.SUV) {
                                R.drawable.img_car_suv_top
                            } else {
                                R.drawable.img_car_sedan_top
                            }
                        )
                    } else null

                    if (hasCustomPhoto) {
                        // Sleek floating vehicle photo card for user's own uploaded car photo
                        Box(
                            modifier = Modifier
                                .size(width = carWidth * 0.94f, height = carHeight * 0.86f)
                                .clip(RoundedCornerShape(28.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = when {
                                        isBrakeLit -> extras.brakeRed
                                        (indicatorMode != IndicatorMode.OFF && signalOn) -> extras.amberSignal
                                        headlightMode != HeadlightMode.OFF -> extras.cyanGlow.copy(alpha = 0.7f)
                                        else -> Color.White.copy(alpha = 0.25f)
                                    },
                                    shape = RoundedCornerShape(28.dp),
                                )
                                .background(Color(0xFF0B111A)),
                        ) {
                            AsyncImage(
                                model = File(uiState.profile.customPhotoPath!!),
                                contentDescription = stringResource(R.string.cd_car_visualization),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        val drawableRes = if (uiState.profile.presetEnum == CarPreset.SUV) {
                            R.drawable.img_car_suv_top
                        } else {
                            R.drawable.img_car_sedan_top
                        }
                        AsyncImage(
                            model = drawableRes,
                            contentDescription = stringResource(R.string.cd_car_visualization),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(width = carWidth, height = carHeight),
                        )
                    }
                }

                // 4. Crisp top HUD: Speedometer, Gear Strip, GPS/SIM pill & Car Photo trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    // Speed + Unit + Gear Strip
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = speed.toInt().toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = TelemetryFontFamily,
                                    fontSize = 48.sp,
                                    lineHeight = 48.sp,
                                ),
                                color = Color(0xFFF8FAFC),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "km/h",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        // PRND Gear selector pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DriveGear.entries.forEach { gear ->
                                val active = uiState.effectiveGear == gear
                                Surface(
                                    onClick = { onSelectGear(gear) },
                                    color = if (active) Color(0xFF1E293B) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)) else null,
                                    modifier = Modifier.testTag("gear_${gear.code.lowercase()}_btn"),
                                ) {
                                    Text(
                                        text = gear.code,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = TelemetryFontFamily,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (active) MaterialTheme.colorScheme.primary else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Right status badges: GPS / SIM Demo toggle + Photo Picker quick chip
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Sim / Live GPS badge
                        Surface(
                            onClick = onToggleSimMode,
                            shape = RoundedCornerShape(50),
                            color = when {
                                isSim -> extras.amberSignal.copy(alpha = 0.18f)
                                uiState.gps.hasFix -> extras.emeraldReady.copy(alpha = 0.18f)
                                else -> Color(0xFF1A2332).copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isSim -> extras.amberSignal
                                    uiState.gps.hasFix -> extras.emeraldReady
                                    else -> extras.cardStrokeBright
                                },
                            ),
                            modifier = Modifier.testTag("sim_mode_toggle_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = when {
                                        isSim -> Icons.Rounded.PlayArrow
                                        uiState.gps.hasFix -> Icons.Rounded.GpsFixed
                                        else -> Icons.Rounded.GpsNotFixed
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isSim -> extras.amberSignal
                                        uiState.gps.hasFix -> extras.emeraldReady
                                        else -> Color(0xFF94A3B8)
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = when {
                                        isSim -> "SIM DRIVE"
                                        uiState.gps.hasFix -> "GPS LIVE"
                                        else -> "DEMO"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        isSim -> extras.amberSignal
                                        uiState.gps.hasFix -> extras.emeraldReady
                                        else -> Color(0xFFE2E8F0)
                                    },
                                )
                            }
                        }

                        // Quick Car Photo Picker chip
                        Surface(
                            onClick = onPickCarPhoto,
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF131A24).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, extras.cardStrokeBright),
                            modifier = Modifier.testTag("pick_car_photo_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = stringResource(R.string.cd_pick_photo),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Car Photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE2E8F0),
                                )
                            }
                        }
                    }
                }

                // 5. Bottom floating Odometer + Indicator telltale strip inside canvas
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left Blink Telltale
                    val leftOn = (indicatorMode == IndicatorMode.LEFT || indicatorMode == IndicatorMode.HAZARD) && signalOn
                    val rightOn = (indicatorMode == IndicatorMode.RIGHT || indicatorMode == IndicatorMode.HAZARD) && signalOn

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = if (leftOn) extras.amberSignal else Color(0xFF283548),
                        modifier = Modifier.size(22.dp),
                    )

                    // Odometer Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0C121B).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, extras.cardStroke),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ODO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                            )
                            Text(
                                text = String.format(Locale.US, "%,.1f km", uiState.profile.odometerKm),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                                color = Color(0xFFF1F5F9),
                            )
                            if (headlightMode != HeadlightMode.OFF) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (headlightMode == HeadlightMode.HIGH) Color(0xFF60A5FA) else extras.emeraldReady),
                                )
                            }
                            if (isBrakeLit) {
                                Text(
                                    text = "BRK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = extras.brakeRed,
                                )
                            }
                        }
                    }

                    // Right Blink Telltale
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (rightOn) extras.amberSignal else Color(0xFF283548),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // 6. Tactile Automotive Lighting & Signal Control Bar (48dp+ glove-friendly targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D131D))
                    .border(width = 0.5.dp, color = extras.cardStroke)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlButton(
                    label = when (headlightMode) {
                        HeadlightMode.OFF -> "Off"
                        HeadlightMode.LOW -> "Low"
                        HeadlightMode.HIGH -> "High"
                    },
                    icon = when (headlightMode) {
                        HeadlightMode.OFF -> Icons.Rounded.Highlight
                        HeadlightMode.LOW -> Icons.Rounded.Lightbulb
                        HeadlightMode.HIGH -> Icons.Rounded.BrightnessHigh
                    },
                    isActive = headlightMode != HeadlightMode.OFF,
                    activeColor = if (headlightMode == HeadlightMode.HIGH) Color(0xFF60A5FA) else extras.cyanGlow,
                    onClick = onCycleHeadlights,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lights_toggle_button"),
                )

                ControlButton(
                    label = "Left",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    isActive = indicatorMode == IndicatorMode.LEFT || indicatorMode == IndicatorMode.HAZARD,
                    activeColor = extras.amberSignal,
                    pulse = indicatorMode == IndicatorMode.LEFT || indicatorMode == IndicatorMode.HAZARD,
                    signalOn = signalOn,
                    onClick = onToggleLeft,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("left_indicator_button"),
                )

                // Brake hold/press button
                BrakeControlButton(
                    isBrakeLit = isBrakeLit,
                    activeColor = extras.brakeRed,
                    onClick = onToggleManualBrake,
                    onPressChanged = onSetManualBrake,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("brake_button"),
                )

                ControlButton(
                    label = "Right",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    isActive = indicatorMode == IndicatorMode.RIGHT || indicatorMode == IndicatorMode.HAZARD,
                    activeColor = extras.amberSignal,
                    pulse = indicatorMode == IndicatorMode.RIGHT || indicatorMode == IndicatorMode.HAZARD,
                    signalOn = signalOn,
                    onClick = onToggleRight,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("right_indicator_button"),
                )

                ControlButton(
                    label = "Hazard",
                    icon = Icons.Rounded.WarningAmber,
                    isActive = indicatorMode == IndicatorMode.HAZARD,
                    activeColor = extras.amberSignal,
                    pulse = indicatorMode == IndicatorMode.HAZARD,
                    signalOn = signalOn,
                    onClick = onToggleHazard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hazard_button"),
                )
            }
        }
    }
}

@Composable
private fun ControlButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    activeColor: Color,
    pulse: Boolean = false,
    signalOn: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualLit = if (pulse) (isActive && signalOn) else isActive
    val bg by animateColorAsState(
        targetValue = if (visualLit) activeColor.copy(alpha = 0.22f) else Color(0xFF151E2B),
        animationSpec = tween(140),
        label = "ctrl_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (visualLit) activeColor else Color(0xFF94A3B8),
        animationSpec = tween(140),
        label = "ctrl_fg",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (visualLit) activeColor.copy(alpha = 0.75f) else Color(0xFF223044),
        ),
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
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BrakeControlButton(
    isBrakeLit: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (isBrakeLit) activeColor.copy(alpha = 0.28f) else Color(0xFF151E2B),
        animationSpec = tween(90),
        label = "brake_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (isBrakeLit) activeColor else Color(0xFF94A3B8),
        animationSpec = tween(90),
        label = "brake_fg",
    )

    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(
            width = if (isBrakeLit) 1.5.dp else 1.dp,
            color = if (isBrakeLit) activeColor else Color(0xFF223044),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = stringResource(R.string.btn_brake),
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.btn_brake),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawMovingHighway(
    roadPhase: Float,
    speedKmh: Float,
    headlightMode: HeadlightMode,
    isBrakeLit: Boolean,
    amberColor: Color,
    brakeColor: Color,
    cyanColor: Color,
) {
    val w = size.width
    val h = size.height

    // Subtle deep asphalt gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF060A10),
                Color(0xFF0C121C),
                Color(0xFF090E16),
            )
        )
    )

    // Road lane width
    val laneHalf = w * 0.34f
    val cx = w / 2f

    // Asphalt surface fill
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF131B26).copy(alpha = 0.72f),
                Color(0xFF182230).copy(alpha = 0.85f),
                Color(0xFF131B26).copy(alpha = 0.72f),
                Color.Transparent,
            ),
            startX = cx - laneHalf * 1.4f,
            endX = cx + laneHalf * 1.4f,
        ),
        topLeft = Offset(cx - laneHalf * 1.4f, 0f),
        size = Size(laneHalf * 2.8f, h),
    )

    // Subtle glowing Tesla autopilot lane boundaries
    val railColor = when {
        isBrakeLit -> brakeColor.copy(alpha = 0.55f)
        headlightMode == HeadlightMode.HIGH -> Color(0xFF60A5FA).copy(alpha = 0.55f)
        else -> cyanColor.copy(alpha = 0.42f)
    }

    drawLine(
        color = railColor,
        start = Offset(cx - laneHalf, 0f),
        end = Offset(cx - laneHalf, h),
        strokeWidth = 3f,
    )
    drawLine(
        color = railColor,
        start = Offset(cx + laneHalf, 0f),
        end = Offset(cx + laneHalf, h),
        strokeWidth = 3f,
    )

    // Secondary outer shoulder lines (dashed)
    val dashSpacing = h / 6f
    val dashLength = dashSpacing * 0.46f
    val offsetPx = roadPhase * dashSpacing

    var y = -dashSpacing + offsetPx
    while (y < h + dashSpacing) {
        // Left & right dashed highway lane markers scrolling downward
        drawLine(
            color = Color(0xFF334155).copy(alpha = 0.65f),
            start = Offset(cx - laneHalf * 1.24f, y),
            end = Offset(cx - laneHalf * 1.24f, y + dashLength),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFF334155).copy(alpha = 0.65f),
            start = Offset(cx + laneHalf * 1.24f, y),
            end = Offset(cx + laneHalf * 1.24f, y + dashLength),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
        )

        // Subtle center lane guide ticks behind & ahead of the vehicle
        drawLine(
            color = Color(0xFF475569).copy(alpha = 0.25f),
            start = Offset(cx, y),
            end = Offset(cx, y + dashLength * 0.55f),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
        y += dashSpacing
    }

    // Dynamic speed streaks when moving quickly
    if (speedKmh > 18f) {
        val streakAlpha = ((speedKmh - 18f) / 110f).coerceIn(0f, 0.35f)
        val streakLen = 28f + speedKmh * 0.55f
        val leftX = cx - laneHalf * 0.85f
        val rightX = cx + laneHalf * 0.85f
        val s1 = ((roadPhase * 1.7f) % 1f) * (h + streakLen) - streakLen
        val s2 = (((roadPhase * 1.7f) + 0.5f) % 1f) * (h + streakLen) - streakLen

        drawLine(
            color = cyanColor.copy(alpha = streakAlpha),
            start = Offset(leftX, s1),
            end = Offset(leftX, s1 + streakLen),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = cyanColor.copy(alpha = streakAlpha * 0.8f),
            start = Offset(rightX, s2),
            end = Offset(rightX, s2 + streakLen),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
    }

    // Subtle ground ambient shadow under car
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
            center = Offset(cx, h * 0.53f),
            radius = w * 0.30f,
        ),
        topLeft = Offset(cx - w * 0.25f, h * 0.28f),
        size = Size(w * 0.50f, h * 0.50f),
    )

    // Subtle warm edge accent when idling in amber sim mode or brake tint
    if (isBrakeLit) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, brakeColor.copy(alpha = 0.14f)),
                startY = h * 0.58f,
                endY = h,
            )
        )
    }
    if (headlightMode != HeadlightMode.OFF) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (headlightMode == HeadlightMode.HIGH) Color(0xFF93C5FD) else cyanColor).copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = h * 0.42f,
            )
        )
    }
    // Suppress unused warning
    amberColor.alpha
}

private fun DrawScope.drawCarLightingBeams(
    cx: Float,
    cy: Float,
    cw: Float,
    ch: Float,
    headlightMode: HeadlightMode,
    isBrakeLit: Boolean,
    indicatorMode: IndicatorMode,
    signalOn: Boolean,
    brakeColor: Color,
    amberColor: Color,
    cyanGlow: Color,
) {
    val frontY = cy - ch * 0.41f
    val rearY = cy + ch * 0.43f
    val headlightOffsetX = cw * 0.27f
    val tailOffsetX = cw * 0.28f

    // 1. Volumetric Headlight Cones (LOW / HIGH)
    if (headlightMode != HeadlightMode.OFF) {
        val isHigh = headlightMode == HeadlightMode.HIGH
        val beamReach = if (isHigh) size.height * 0.62f else size.height * 0.34f
        val beamSpread = if (isHigh) cw * 0.72f else cw * 0.42f
        val coreAlpha = if (isHigh) 0.50f else 0.30f
        val beamTint = if (isHigh) Color(0xFFDCEEFF) else Color(0xFFBAE6FD)

        listOf(-headlightOffsetX, headlightOffsetX).forEach { dx ->
            val lampX = cx + dx
            val beamPath = Path().apply {
                moveTo(lampX - 10f, frontY)
                lineTo(lampX - beamSpread, (frontY - beamReach).coerceAtLeast(-20f))
                lineTo(lampX + beamSpread, (frontY - beamReach).coerceAtLeast(-20f))
                lineTo(lampX + 10f, frontY)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        beamTint.copy(alpha = 0f),
                        beamTint.copy(alpha = coreAlpha * 0.45f),
                        Color.White.copy(alpha = coreAlpha),
                    ),
                    startY = (frontY - beamReach).coerceAtLeast(0f),
                    endY = frontY,
                ),
            )
            // Bright headlamp LED emitter point
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, cyanGlow.copy(alpha = 0.6f), Color.Transparent),
                    center = Offset(lampX, frontY),
                    radius = if (isHigh) 28f else 20f,
                ),
                center = Offset(lampX, frontY),
                radius = if (isHigh) 28f else 20f,
            )
        }
    }

    // 2. Crimson Brake Lights & Asphalt Glow
    if (isBrakeLit) {
        val glowRadius = cw * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(brakeColor.copy(alpha = 0.55f), brakeColor.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(cx, rearY + 14f),
                radius = glowRadius,
            ),
            center = Offset(cx, rearY + 14f),
            radius = glowRadius,
        )
        // Left & Right intense brake bars
        listOf(-tailOffsetX, tailOffsetX).forEach { dx ->
            drawRoundRect(
                color = Color(0xFFFF6B6B),
                topLeft = Offset(cx + dx - 18f, rearY - 5f),
                size = Size(36f, 10f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB4B4), brakeColor.copy(alpha = 0.85f), Color.Transparent),
                    center = Offset(cx + dx, rearY),
                    radius = 34f,
                ),
                center = Offset(cx + dx, rearY),
                radius = 34f,
            )
        }
        // Center rear high-mount brake strip
        drawRoundRect(
            color = Color(0xFFFF5252).copy(alpha = 0.9f),
            topLeft = Offset(cx - cw * 0.16f, rearY - 3f),
            size = Size(cw * 0.32f, 6f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

    // 3. Amber Turn Signals / Hazards (Front, Mirror, Rear corners)
    val leftActive = (indicatorMode == IndicatorMode.LEFT || indicatorMode == IndicatorMode.HAZARD) && signalOn
    val rightActive = (indicatorMode == IndicatorMode.RIGHT || indicatorMode == IndicatorMode.HAZARD) && signalOn

    if (leftActive) {
        drawSignalSide(cx = cx, cy = cy, cw = cw, ch = ch, sideSign = -1f, amberColor = amberColor)
    }
    if (rightActive) {
        drawSignalSide(cx = cx, cy = cy, cw = cw, ch = ch, sideSign = 1f, amberColor = amberColor)
    }
}

private fun DrawScope.drawSignalSide(
    cx: Float,
    cy: Float,
    cw: Float,
    ch: Float,
    sideSign: Float,
    amberColor: Color,
) {
    val points = listOf(
        Offset(cx + sideSign * cw * 0.34f, cy - ch * 0.36f), // Front corner
        Offset(cx + sideSign * cw * 0.45f, cy - ch * 0.10f), // Side mirror
        Offset(cx + sideSign * cw * 0.36f, cy + ch * 0.41f), // Rear corner
    )
    points.forEach { p ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF3C4), amberColor.copy(alpha = 0.85f), amberColor.copy(alpha = 0.0f)),
                center = p,
                radius = 44f,
            ),
            center = p,
            radius = 44f,
        )
    }
    // Wide amber ground halo on active turn side
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(amberColor.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(cx + sideSign * cw * 0.56f, cy),
            radius = cw * 0.52f,
        ),
        center = Offset(cx + sideSign * cw * 0.56f, cy),
        radius = cw * 0.52f,
    )
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.platform.BtConnectionState
import com.example.ui.theme.LocalCockpitExtras
import com.example.ui.theme.TelemetryFontFamily
import kotlinx.coroutines.flow.SharedFlow
import kotlin.random.Random

private data class RoadObstacle(
    val id: Int,
    var lane: Int, // 0, 1, 2
    var yNorm: Float, // -0.15f to 1.2f
    val isEnergyOrb: Boolean,
)

@Composable
fun ArcadeScreen(
    gameInputEvents: SharedFlow<String>,
    btState: BtConnectionState,
    highScore: Int,
    onHighScoreBeat: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalCockpitExtras.current

    var isPlaying by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var playerLane by remember { mutableIntStateOf(1) } // 0 = left, 1 = center, 2 = right
    var smoothLane by remember { mutableFloatStateOf(1f) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember(highScore) { mutableIntStateOf(highScore) }
    var boostActive by remember { mutableStateOf(false) }
    var roadPhase by remember { mutableFloatStateOf(0f) }
    val obstacles = remember { mutableStateListOf<RoadObstacle>() }
    var spawnCounter by remember { mutableIntStateOf(0) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }
    var scoreAccum by remember { mutableFloatStateOf(0f) }

    fun resetAndStart() {
        obstacles.clear()
        playerLane = 1
        smoothLane = 1f
        score = 0
        boostActive = false
        spawnTimer = 0f
        scoreAccum = 0f
        isGameOver = false
        isPlaying = true
    }

    // Listen to live Bluetooth remote gamepad commands from paired phone
    LaunchedEffect(gameInputEvents) {
        gameInputEvents.collect { cmd ->
            when (cmd) {
                "GAME_LEFT" -> playerLane = (playerLane - 1).coerceAtLeast(0)
                "GAME_RIGHT" -> playerLane = (playerLane + 1).coerceAtMost(2)
                "GAME_BOOST" -> boostActive = !boostActive
                "GAME_RESTART" -> resetAndStart()
                "GAME_PAUSE" -> if (isPlaying) isPlaying = false else if (!isGameOver) isPlaying = true
            }
        }
    }

    // Smooth 60fps arcade loop
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val speedFactor = (0.58f + (score / 1200f).coerceAtMost(0.95f)) * (if (boostActive) 1.55f else 1f)

                    roadPhase = (roadPhase + dt * speedFactor * 3.8f) % 1f
                    smoothLane += (playerLane.toFloat() - smoothLane) * (dt * 14f).coerceAtMost(1f)

                    scoreAccum += dt * (if (boostActive) 28f else 14f)
                    if (scoreAccum >= 1f) {
                        score += scoreAccum.toInt()
                        scoreAccum -= scoreAccum.toInt()
                    }

                    // Spawn incoming cars & cyan energy orbs
                    spawnTimer += dt * speedFactor
                    if (spawnTimer > 0.72f) {
                        spawnTimer = 0f
                        val lane = Random.nextInt(0, 3)
                        val isOrb = Random.nextFloat() < 0.28f
                        spawnCounter++
                        obstacles.add(
                            RoadObstacle(
                                id = spawnCounter,
                                lane = lane,
                                yNorm = -0.14f,
                                isEnergyOrb = isOrb,
                            )
                        )
                    }

                    // Move obstacles & check collisions
                    val iter = obstacles.iterator()
                    while (iter.hasNext()) {
                        val obs = iter.next()
                        obs.yNorm += dt * speedFactor
                        val sameLane = kotlin.math.abs(obs.lane.toFloat() - smoothLane) < 0.48f
                        val hitY = obs.yNorm in 0.70f..0.88f
                        if (sameLane && hitY) {
                            if (obs.isEnergyOrb) {
                                score += 50
                                iter.remove()
                            } else {
                                isPlaying = false
                                isGameOver = true
                                if (score > best) {
                                    best = score
                                    onHighScoreBeat(best)
                                }
                                break
                            }
                        } else if (obs.yNorm > 1.2f) {
                            iter.remove()
                        }
                    }
                }
                lastNanos = nanos
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        val isWide = maxWidth >= 600.dp

        val gameCanvas: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                modifier = mod,
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF070B12),
                border = BorderStroke(1.dp, extras.cardStrokeBright),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isPlaying) {
                            detectTapGestures { offset ->
                                if (isPlaying) {
                                    if (offset.x < size.width / 2f) {
                                        playerLane = (playerLane - 1).coerceAtLeast(0)
                                    } else {
                                        playerLane = (playerLane + 1).coerceAtMost(2)
                                    }
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val roadLeft = w * 0.14f
                        val roadWidth = w * 0.72f
                        val laneWidth = roadWidth / 3f

                        // Road surface
                        drawRect(color = Color(0xFF0E1520), topLeft = Offset(roadLeft, 0f), size = Size(roadWidth, h))
                        drawLine(extras.cyanGlow.copy(alpha = 0.65f), Offset(roadLeft, 0f), Offset(roadLeft, h), strokeWidth = 4f)
                        drawLine(extras.cyanGlow.copy(alpha = 0.65f), Offset(roadLeft + roadWidth, 0f), Offset(roadLeft + roadWidth, h), strokeWidth = 4f)

                        // Scrolling dashed lane dividers
                        val dashSpacing = h / 6f
                        val offsetPx = roadPhase * dashSpacing
                        for (i in 1..2) {
                            val lx = roadLeft + laneWidth * i
                            var y = -dashSpacing + offsetPx
                            while (y < h + dashSpacing) {
                                drawLine(
                                    color = Color(0xFF3B4F6B),
                                    start = Offset(lx, y),
                                    end = Offset(lx, y + dashSpacing * 0.45f),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round,
                                )
                                y += dashSpacing
                            }
                        }

                        // Obstacles / Energy Orbs
                        obstacles.forEach { obs ->
                            val cx = roadLeft + laneWidth * (obs.lane + 0.5f)
                            val cy = obs.yNorm * h
                            if (obs.isEnergyOrb) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.White, extras.cyanGlow, Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = 28f,
                                    ),
                                    center = Offset(cx, cy),
                                    radius = 28f,
                                )
                            } else {
                                val cw = laneWidth * 0.54f
                                val ch = h * 0.13f
                                drawRoundRect(
                                    color = Color(0xFFEF4444),
                                    topLeft = Offset(cx - cw / 2f, cy - ch / 2f),
                                    size = Size(cw, ch),
                                    cornerRadius = CornerRadius(14f, 14f),
                                )
                                // Windshield
                                drawRoundRect(
                                    color = Color(0xFF1E293B),
                                    topLeft = Offset(cx - cw * 0.36f, cy - ch * 0.25f),
                                    size = Size(cw * 0.72f, ch * 0.42f),
                                    cornerRadius = CornerRadius(8f, 8f),
                                )
                            }
                        }

                        // Player car
                        val px = roadLeft + laneWidth * (smoothLane + 0.5f)
                        val py = h * 0.80f
                        val pcw = laneWidth * 0.56f
                        val pch = h * 0.14f

                        // Headlight glow ahead
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (boostActive) Color(0xFF60A5FA) else extras.cyanGlow).copy(alpha = 0.45f),
                                    Color.Transparent,
                                ),
                                center = Offset(px, py - pch * 0.75f),
                                radius = pcw * 1.15f,
                            ),
                            center = Offset(px, py - pch * 0.75f),
                            radius = pcw * 1.15f,
                        )

                        drawRoundRect(
                            color = Color(0xFFF8FAFC),
                            topLeft = Offset(px - pcw / 2f, py - pch / 2f),
                            size = Size(pcw, pch),
                            cornerRadius = CornerRadius(16f, 16f),
                        )
                        // Panoramic glass roof
                        drawRoundRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(px - pcw * 0.36f, py - pch * 0.24f),
                            size = Size(pcw * 0.72f, pch * 0.52f),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                        // Rear cyan/red tailbar
                        drawRoundRect(
                            color = if (boostActive) extras.cyanGlow else extras.brakeRed,
                            topLeft = Offset(px - pcw * 0.35f, py + pch * 0.38f),
                            size = Size(pcw * 0.70f, 7f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }

                    // Top Score HUD
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF0B111A).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, extras.cardStroke),
                        ) {
                            Text(
                                text = "SCORE $score  •  BEST $best",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryFontFamily),
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        if (btState == BtConnectionState.CONNECTED) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extras.emeraldReady.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, extras.emeraldReady),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, tint = extras.emeraldReady, modifier = Modifier.size(14.dp))
                                    Text("BT PAD", style = MaterialTheme.typography.labelSmall, color = extras.emeraldReady)
                                }
                            }
                        }
                    }

                    // Start / Game Over Overlay
                    if (!isPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.62f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = if (isGameOver) "Game Over • $score" else "Highway Dodge",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = extras.amberSignal.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, extras.amberSignal.copy(alpha = 0.7f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = extras.amberSignal, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "PLAY ONLY WHEN PARKED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = extras.amberSignal,
                                        )
                                    }
                                }
                                Button(
                                    onClick = { resetAndStart() },
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("game_start_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isGameOver) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isGameOver) "Play Again" else "Start Game")
                                }
                            }
                        }
                    }
                }
            }
        }

        val touchControls: @Composable (Modifier) -> Unit = { mod ->
            Row(
                modifier = mod,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { playerLane = (playerLane - 1).coerceAtLeast(0) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("game_left_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move left")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Left")
                }

                Button(
                    onClick = { boostActive = !boostActive },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (boostActive) extras.cyanGlow else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (boostActive) Color.Black else MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(56.dp)
                        .testTag("game_boost_button"),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = "Boost")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (boostActive) "BOOST ON" else "Boost")
                }

                Button(
                    onClick = { playerLane = (playerLane + 1).coerceAtMost(2) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("game_right_button"),
                ) {
                    Text("Right")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move right")
                }
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gameCanvas(
                    Modifier
                        .weight(0.68f)
                        .fillMaxHeight()
                )
                Column(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, extras.cardStroke),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Highway Dodge", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Dodge red traffic, collect cyan orbs. Connect your Android phone in the Remote tab to steer wirelessly over Bluetooth!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "BEST SCORE: $best",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = TelemetryFontFamily,
                                    color = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }

                    touchControls(Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                gameCanvas(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                touchControls(Modifier.fillMaxWidth())
            }
        }
    }
}

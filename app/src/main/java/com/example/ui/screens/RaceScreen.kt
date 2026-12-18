package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ControlMode
import com.example.game.FeedbackHelper
import com.example.game.RaceCanvas
import com.example.game.RaceInput
import com.example.game.RacePhase
import com.example.game.RaceState
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.HazardRose
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.PitSurface
import com.example.ui.theme.PitSurfaceElevated
import com.example.ui.theme.TrophyGold
import kotlin.math.abs

@Composable
fun RaceScreen(
    raceState: RaceState,
    controlMode: ControlMode,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    onStep: (RaceInput, Float) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToPit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val feedbackHelper = remember { FeedbackHelper(context) }
    DisposableEffect(Unit) {
        onDispose { feedbackHelper.release() }
    }

    // Play tactile / audio feedback for engine events
    LaunchedEffect(raceState.events, hapticsEnabled, soundEnabled) {
        for (event in raceState.events) {
            feedbackHelper.triggerEvent(
                event = event,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
            )
        }
    }

    // Multi-touch input states
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var nitroPressed by remember { mutableStateOf(false) }
    var dragSteer by remember { mutableFloatStateOf(0f) }
    var tiltSteer by remember { mutableFloatStateOf(0f) }

    // Accelerometer listener for Tilt Steering mode
    DisposableEffect(controlMode) {
        if (controlMode != ControlMode.TILT) {
            tiltSteer = 0f
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accel == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Negative x tilts device right on portrait screen
                val raw = (-event.values[0] / 4.2f).coerceIn(-1f, 1f)
                tiltSteer = if (abs(raw) < 0.08f) 0f else raw
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // 60 FPS frame loop while RUNNING
    LaunchedEffect(raceState.phase) {
        if (raceState.phase != RacePhase.RUNNING) return@LaunchedEffect
        var lastNanos = 0L
        while (raceState.phase == RacePhase.RUNNING) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    val buttonSteer = when {
                        leftPressed && !rightPressed -> -1f
                        rightPressed && !leftPressed -> 1f
                        else -> 0f
                    }
                    val combinedSteer = when {
                        buttonSteer != 0f -> buttonSteer
                        abs(dragSteer) > 0.05f -> dragSteer
                        controlMode == ControlMode.TILT -> tiltSteer
                        else -> 0f
                    }
                    onStep(
                        RaceInput(
                            steer = combinedSteer,
                            brake = brakePressed,
                            nitro = nitroPressed,
                        ),
                        dt,
                    )
                }
                lastNanos = now
            }
        }
    }

    BackHandler {
        when (raceState.phase) {
            RacePhase.RUNNING -> onPause()
            RacePhase.PAUSED -> onResume()
            RacePhase.FINISHED, RacePhase.READY -> onExitToPit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBlack),
    ) {
        // 1. Track & Cars Canvas with drag steering
        RaceCanvas(
            state = raceState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(raceState.phase) {
                    if (raceState.phase != RacePhase.RUNNING) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = { dragSteer = 0f },
                        onDragCancel = { dragSteer = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragSteer = (dragAmount / 24f).coerceIn(-1f, 1f)
                        },
                    )
                },
        )

        // 2. Top Cockpit HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Speedometer + Distance
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonBlack.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        if (raceState.isNitroActive) NitroCyan else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = raceState.currentSpeedKmh.toInt().toString(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (raceState.isNitroActive) NitroCyan else Color.White,
                        )
                        Column {
                            Text(
                                text = "KM/H",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${raceState.distanceMeters.toInt()}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = TrophyGold,
                            )
                        }
                    }
                }

                // Score & Coins
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = raceState.score.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = TrophyGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "+${raceState.coinsCollected}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TrophyGold,
                                )
                            }
                            if (raceState.shields > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = "Shields",
                                        tint = EmeraldGo,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "${raceState.shields}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldGo,
                                    )
                                }
                            }
                        }
                    }
                }

                // Pause Button (48.dp+ touch target)
                Surface(
                    shape = CircleShape,
                    color = CarbonBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("pause_race_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = stringResource(R.string.cd_pause_race),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Nitro Bar & Active Combo Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonBlack.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = NitroCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        LinearProgressIndicator(
                            progress = { raceState.nitroCharge.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (raceState.isNitroActive) ApexCrimson else NitroCyan,
                            trackColor = PitSurfaceElevated,
                        )
                    }
                }
                if (raceState.comboCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NitroCyan.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NitroCyan),
                    ) {
                        Text(
                            text = "COMBO x${raceState.comboCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NitroCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // 3. Bottom Control Deck (respecting navigation bar insets)
        if (raceState.phase == RacePhase.RUNNING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Steering pads (always shown in Touch mode; tilt mode shows subtle steer hint + optional nudge)
                if (controlMode == ControlMode.TOUCH) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HoldControlPad(
                            label = null,
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_steer_left),
                            active = leftPressed,
                            accent = Color.White,
                            onPressChanged = { leftPressed = it },
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("steer_left_button"),
                        )
                        HoldControlPad(
                            label = null,
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_steer_right),
                            active = rightPressed,
                            accent = Color.White,
                            onPressChanged = { rightPressed = it },
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("steer_right_button"),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "TILT TO STEER",
                            style = MaterialTheme.typography.labelMedium,
                            color = NitroCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                // Brake & Nitro Pedals
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HoldControlPad(
                        label = "BRAKE",
                        icon = Icons.Default.StopCircle,
                        contentDescription = stringResource(R.string.cd_brake),
                        active = brakePressed,
                        accent = HazardRose,
                        onPressChanged = { brakePressed = it },
                        modifier = Modifier
                            .size(width = 74.dp, height = 68.dp)
                            .testTag("brake_button"),
                    )
                    HoldControlPad(
                        label = "NITRO",
                        icon = Icons.Default.Bolt,
                        contentDescription = stringResource(R.string.cd_nitro_boost),
                        active = nitroPressed || raceState.isNitroActive,
                        accent = NitroCyan,
                        onPressChanged = { nitroPressed = it },
                        modifier = Modifier
                            .size(width = 86.dp, height = 68.dp)
                            .testTag("nitro_button"),
                    )
                }
            }
        }

        // 4. Pause Modal Overlay
        AnimatedVisibility(
            visible = raceState.phase == RacePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonBlack.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .padding(24.dp),
                    colors = CardDefaults.cardColors(containerColor = PitSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_paused),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${raceState.track.title} • ${raceState.score} PTS",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_race_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ApexCrimson),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_resume))
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_restart))
                        }
                        OutlinedButton(
                            onClick = onExitToPit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text(stringResource(R.string.action_exit_pit))
                        }
                    }
                }
            }
        }

        // 5. Post-Race Finish / Crash Summary Overlay
        AnimatedVisibility(
            visible = raceState.phase == RacePhase.FINISHED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonBlack.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 390.dp)
                        .fillMaxWidth()
                        .padding(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PitSurface),
                    border = BorderStroke(
                        1.5.dp,
                        if (raceState.isNewRecord) TrophyGold else ApexCrimson,
                    ),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (raceState.isNewRecord) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TrophyGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, TrophyGold),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = TrophyGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.label_new_record),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TrophyGold,
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.label_game_over),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Text(
                            text = raceState.score.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = TrophyGold,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummaryMetricBox(
                                label = "DIST",
                                value = "${raceState.distanceMeters.toInt()}m",
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            SummaryMetricBox(
                                label = "TOP SPD",
                                value = "${raceState.topSpeedReachedKmh}",
                                color = NitroCyan,
                                modifier = Modifier.weight(1f),
                            )
                            SummaryMetricBox(
                                label = "CREDITS",
                                value = "+${raceState.coinsCollected}",
                                color = TrophyGold,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("race_again_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexCrimson,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_restart),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedButton(
                            onClick = onExitToPit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exit_to_pit_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_exit_pit),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldControlPad(
    label: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        onPressChanged(false)
                    }
                }
            },
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.30f) else CarbonBlack.copy(alpha = 0.68f),
        border = BorderStroke(
            width = if (active) 2.dp else 1.2.dp,
            color = if (active) accent else accent.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) accent else Color.White,
                modifier = Modifier.size(28.dp),
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PitSurfaceElevated,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color,
            )
        }
    }
}

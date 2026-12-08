package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.WeatherMode
import com.example.renderer.DrivingViewport3D
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.BrushedSteel
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.InstrumentCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NavEmerald
import com.example.viewmodel.AppUiState
import com.example.viewmodel.DrivingViewModel

@Composable
fun DrivingCockpitScreen(
    uiState: AppUiState,
    viewModel: DrivingViewModel,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val hud = uiState.hud

    // Trigger subtle haptic feedback on impacts
    LaunchedEffect(hud.collisionFlash > 0.8f) {
        if (hud.collisionFlash > 0.8f && uiState.preferences.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(CarbonBlack)) {
        // Full-screen 3D OpenGL ES City & Hood Viewport
        DrivingViewport3D(
            onRendererReady = { renderer -> viewModel.attachRenderer(renderer) },
            modifier = Modifier.fillMaxSize()
        )

        // Impact vignette flash
        if (hud.collisionFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AlertRed.copy(alpha = (hud.collisionFlash * 0.36f).coerceIn(0f, 0.4f)))
            )
        }

        // Responsive Cockpit HUD & Dashboard Deck
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isLandscape = maxWidth > maxHeight

            // Top HUD bar + Rear-View GPS Mirror
            TopTelemetryBar(
                uiState = uiState,
                viewModel = viewModel,
                isLandscape = isLandscape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // Floating Event Bonus Banner (Near Miss / Fuel / GPS Bonus)
            AnimatedVisibility(
                visible = hud.eventBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isLandscape) 68.dp else 92.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CarbonBlack.copy(alpha = 0.85f))
                        .border(1.5.dp, NavEmerald, RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = hud.eventBanner ?: "",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = NavEmerald
                    )
                }
            }

            // Bottom Sculpted Cockpit Dashboard
            if (isLandscape) {
                LandscapeCockpitDeck(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            } else {
                PortraitCockpitDeck(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }
    }

    if (uiState.showGarageSheet) {
        GarageAndMissionsSheet(
            currentMission = uiState.activeMission,
            currentCar = uiState.selectedCar,
            currentWeather = uiState.weatherMode,
            onDismiss = { viewModel.openGarageSheet(false) },
            onStartMission = { mission, car, weather ->
                viewModel.startMission(mission, car, weather)
            }
        )
    }

    if (uiState.showSettingsSheet) {
        SettingsSheet(
            preferences = uiState.preferences,
            onDismiss = { viewModel.openSettingsSheet(false) },
            onSoundChange = viewModel::setSoundEnabled,
            onHapticsChange = viewModel::setHapticsEnabled,
            onUseMphChange = viewModel::setUseMph,
            onSensitivityChange = viewModel::setSteeringSensitivity
        )
    }

    PauseOrOutcomeDialog(
        isPaused = uiState.isPaused,
        hud = hud,
        useMph = uiState.preferences.useMph,
        onResume = { viewModel.togglePause() },
        onRestart = { viewModel.restartCurrentRun() },
        onOpenMissions = {
            if (uiState.isPaused) viewModel.togglePause()
            viewModel.openGarageSheet(true)
        }
    )
}

@Composable
private fun TopTelemetryBar(
    uiState: AppUiState,
    viewModel: DrivingViewModel,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val hud = uiState.hud
    val mins = (hud.remainingTimeSeconds / 60f).toInt()
    val secs = (hud.remainingTimeSeconds % 60f).toInt()
    val timeText = "%d:%02d".format(mins, secs)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Left: Time, Distance Progress & Integrity
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(CarbonBlack.copy(alpha = 0.72f))
                .border(1.dp, BrushedSteel.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "TIME",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MutedSteel
                    )
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (hud.remainingTimeSeconds < 15f) AlertRed else ChromeSilver
                    )
                }
                Column {
                    Text(
                        text = "SCORE",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MutedSteel
                    )
                    Text(
                        text = "${hud.score}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = ApexOrange
                    )
                }
                Column {
                    Text(
                        text = "DIST",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MutedSteel
                    )
                    Text(
                        text = "${hud.distanceMeters.toInt()}/${hud.targetDistanceMeters.toInt()}m",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = NavEmerald
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (hud.distanceMeters / hud.targetDistanceMeters).coerceIn(0f, 1f) },
                color = NavEmerald,
                trackColor = CockpitSlate,
                modifier = Modifier
                    .width(if (isLandscape) 186.dp else 164.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
            // Hull integrity slim bar
            LinearProgressIndicator(
                progress = { hud.integrityFraction.coerceIn(0f, 1f) },
                color = if (hud.integrityFraction < 0.35f) AlertRed else InstrumentCyan,
                trackColor = CockpitSlate,
                modifier = Modifier
                    .width(if (isLandscape) 186.dp else 164.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }

        // Center Interior Rear-View Mirror GPS Lane Guide (Landscape)
        if (isLandscape) {
            RearViewGpsMirror(
                targetLane = hud.targetNavLane,
                navDistMeters = hud.navLaneDistanceMeters
            )
        }

        // Right: Quick Action Controls (Weather Cycle, Camera, Missions, Settings, Pause)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(CarbonBlack.copy(alpha = 0.72f))
                .border(1.dp, BrushedSteel.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val weatherIcon = when (uiState.weatherMode) {
                WeatherMode.SUNNY_DAY -> Icons.Default.WbSunny
                WeatherMode.GOLDEN_SUNSET -> Icons.Default.WbTwilight
                WeatherMode.RAINY_NIGHT -> Icons.Default.NightsStay
            }
            IconButton(
                onClick = {
                    val entries = WeatherMode.entries
                    val next = entries[(uiState.weatherMode.ordinal + 1) % entries.size]
                    viewModel.selectWeatherLive(next)
                },
                modifier = Modifier.size(44.dp).testTag("weather_cycle_button")
            ) {
                Icon(weatherIcon, contentDescription = "Switch weather", tint = ApexOrange, modifier = Modifier.size(20.dp))
            }

            IconButton(
                onClick = { viewModel.toggleCameraMode() },
                modifier = Modifier.size(44.dp).testTag("camera_toggle_button")
            ) {
                Icon(
                    Icons.Default.Videocam,
                    contentDescription = stringResource(R.string.cd_camera_toggle),
                    tint = ChromeSilver,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { viewModel.openGarageSheet(true) },
                modifier = Modifier.size(44.dp).testTag("missions_button")
            ) {
                Icon(
                    Icons.Default.DirectionsCar,
                    contentDescription = stringResource(R.string.action_garage),
                    tint = ChromeSilver,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { viewModel.openSettingsSheet(true) },
                modifier = Modifier.size(44.dp).testTag("settings_button")
            ) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    tint = ChromeSilver,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = { viewModel.togglePause() },
                modifier = Modifier.size(44.dp).testTag("pause_button")
            ) {
                Icon(
                    Icons.Default.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = ChromeSilver,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RearViewGpsMirror(
    targetLane: Int,
    navDistMeters: Float
) {
    val laneName = when (targetLane) {
        2 -> "LEFT"
        3 -> "MID"
        else -> "RIGHT"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF202733), Color(0xFF0E1218))
                )
            )
            .border(1.5.dp, BrushedSteel, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(2, 3, 4).forEach { lane ->
                val isTarget = lane == targetLane
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isTarget) NavEmerald else CockpitSlate)
                )
            }
        }
        Column {
            Text(
                text = "GPS $laneName",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = NavEmerald
            )
            Text(
                text = "${navDistMeters.toInt()}m ahead",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = MutedSteel
            )
        }
    }
}

@Composable
private fun LandscapeCockpitDeck(
    uiState: AppUiState,
    viewModel: DrivingViewModel,
    modifier: Modifier = Modifier
) {
    val hud = uiState.hud
    Box(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xD80B0E13),
                        Color(0xF50B0E13)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Console: Brake + Gas Pedals + Gear Shifter
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PedalControl(
                    label = "BRK",
                    isGas = false,
                    pressed = uiState.brakePressed,
                    contentDescriptionText = stringResource(R.string.cd_brake_pedal),
                    testTagName = "brake_pedal",
                    onPressedChange = viewModel::setBrakePressed,
                    modifier = Modifier.size(width = 76.dp, height = 84.dp)
                )
                PedalControl(
                    label = "GAS",
                    isGas = true,
                    pressed = uiState.gasPressed,
                    contentDescriptionText = stringResource(R.string.cd_gas_pedal),
                    testTagName = "gas_pedal",
                    onPressedChange = viewModel::setGasPressed,
                    modifier = Modifier.size(width = 66.dp, height = 108.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    GearShifterBar(
                        selectedGear = hud.gear,
                        onSelectGear = viewModel::selectGear
                    )
                    CockpitAccessoryRow(uiState = uiState, viewModel = viewModel)
                }
            }

            // Center Cluster: Analog Speedometer + Signal Cluster + Tachometer/Fuel
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalogSpeedometerGauge(
                    speedKmh = hud.speedKmh,
                    useMph = uiState.preferences.useMph,
                    gear = hud.gear,
                    gearNumber = hud.currentGearNumber,
                    gaugeSize = 112.dp
                )
                SignalCluster(
                    leftActive = hud.leftSignalActive,
                    rightActive = hud.rightSignalActive,
                    hazardActive = uiState.hazardOn,
                    blinkPhase = hud.signalBlinkPhase,
                    onLeftClick = viewModel::toggleLeftSignal,
                    onRightClick = viewModel::toggleRightSignal,
                    onHazardClick = viewModel::toggleHazard
                )
                TachometerAndFuelGauge(
                    rpm = hud.rpm,
                    fuelFraction = hud.fuelFraction,
                    gaugeSize = 104.dp
                )
            }

            // Right Console: Multi-turn Interactive Leather Steering Wheel
            RealisticSteeringWheel(
                wheelAngleDeg = hud.steeringWheelDeg,
                onSteeringActiveChange = viewModel::setSteeringActive,
                onSteerDelta = viewModel::addSteeringDelta,
                onHornChange = viewModel::setHornPressed,
                wheelSize = 148.dp
            )
        }
    }
}

@Composable
private fun PortraitCockpitDeck(
    uiState: AppUiState,
    viewModel: DrivingViewModel,
    modifier: Modifier = Modifier
) {
    val hud = uiState.hud
    Column(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xE80B0E13),
                        Color(0xFF0A0D12)
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Instrument Cluster Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnalogSpeedometerGauge(
                speedKmh = hud.speedKmh,
                useMph = uiState.preferences.useMph,
                gear = hud.gear,
                gearNumber = hud.currentGearNumber,
                gaugeSize = 96.dp
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SignalCluster(
                    leftActive = hud.leftSignalActive,
                    rightActive = hud.rightSignalActive,
                    hazardActive = uiState.hazardOn,
                    blinkPhase = hud.signalBlinkPhase,
                    onLeftClick = viewModel::toggleLeftSignal,
                    onRightClick = viewModel::toggleRightSignal,
                    onHazardClick = viewModel::toggleHazard
                )
                GearShifterBar(
                    selectedGear = hud.gear,
                    onSelectGear = viewModel::selectGear
                )
            }
            TachometerAndFuelGauge(
                rpm = hud.rpm,
                fuelFraction = hud.fuelFraction,
                gaugeSize = 92.dp
            )
        }

        // Bottom Controls Row: Pedals + Accessories (Left) | Steering Wheel (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CockpitAccessoryRow(uiState = uiState, viewModel = viewModel)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PedalControl(
                        label = "BRK",
                        isGas = false,
                        pressed = uiState.brakePressed,
                        contentDescriptionText = stringResource(R.string.cd_brake_pedal),
                        testTagName = "brake_pedal",
                        onPressedChange = viewModel::setBrakePressed,
                        modifier = Modifier.size(width = 76.dp, height = 84.dp)
                    )
                    PedalControl(
                        label = "GAS",
                        isGas = true,
                        pressed = uiState.gasPressed,
                        contentDescriptionText = stringResource(R.string.cd_gas_pedal),
                        testTagName = "gas_pedal",
                        onPressedChange = viewModel::setGasPressed,
                        modifier = Modifier.size(width = 66.dp, height = 104.dp)
                    )
                }
            }

            RealisticSteeringWheel(
                wheelAngleDeg = hud.steeringWheelDeg,
                onSteeringActiveChange = viewModel::setSteeringActive,
                onSteerDelta = viewModel::addSteeringDelta,
                onHornChange = viewModel::setHornPressed,
                wheelSize = 144.dp
            )
        }
    }
}

@Composable
private fun CockpitAccessoryRow(
    uiState: AppUiState,
    viewModel: DrivingViewModel
) {
    val hud = uiState.hud
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("headlights_button")
                .clip(CircleShape)
                .background(if (hud.headlightsOn) AmberWarning.copy(alpha = 0.25f) else GunmetalDark)
                .border(1.dp, if (hud.headlightsOn) AmberWarning else BrushedSteel, CircleShape)
                .clickable { viewModel.toggleHeadlights() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lightbulb,
                contentDescription = stringResource(R.string.cd_headlights),
                tint = if (hud.headlightsOn) AmberWarning else MutedSteel,
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("wipers_button")
                .clip(CircleShape)
                .background(if (hud.wipersOn) InstrumentCyan.copy(alpha = 0.22f) else GunmetalDark)
                .border(1.dp, if (hud.wipersOn) InstrumentCyan else BrushedSteel, CircleShape)
                .clickable { viewModel.toggleWipers() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.WaterDrop,
                contentDescription = stringResource(R.string.cd_wipers),
                tint = if (hud.wipersOn) InstrumentCyan else MutedSteel,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

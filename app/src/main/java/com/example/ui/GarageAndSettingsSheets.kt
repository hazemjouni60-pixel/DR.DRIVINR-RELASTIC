package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.CarSpec
import com.example.model.DrivingHudState
import com.example.model.MissionType
import com.example.model.RunOutcome
import com.example.model.UserPreferences
import com.example.model.WeatherMode
import com.example.ui.theme.AlertRed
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageAndMissionsSheet(
    currentMission: MissionType,
    currentCar: CarSpec,
    currentWeather: WeatherMode,
    onDismiss: () -> Unit,
    onStartMission: (MissionType, CarSpec, WeatherMode) -> Unit
) {
    var chosenMission by remember(currentMission) { mutableStateOf(currentMission) }
    var chosenCar by remember(currentCar) { mutableStateOf(currentCar) }
    var chosenWeather by remember(currentWeather) { mutableStateOf(currentWeather) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalDark,
        contentColor = ChromeSilver
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = ApexOrange,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.title_garage_hub),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChromeSilver
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MutedSteel)
                }
            }

            // Missions
            Text(
                text = "SELECT MISSION",
                style = MaterialTheme.typography.labelLarge,
                color = ApexOrange
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MissionType.entries.forEach { mission ->
                    val selected = mission == chosenMission
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mission_${mission.name.lowercase()}")
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CockpitSlate else CarbonBlack.copy(alpha = 0.7f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ApexOrange else BrushedSteel,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                chosenMission = mission
                                chosenWeather = mission.defaultWeather
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChromeSilver
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mission.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSteel
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${(mission.targetDistanceMeters / 1000f)} km",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = NavEmerald
                            )
                            Text(
                                text = "${mission.timeLimitSeconds.toInt()}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = MutedSteel
                            )
                        }
                    }
                }
            }

            // Cars
            Text(
                text = "VEHICLE CHASSIS",
                style = MaterialTheme.typography.labelLarge,
                color = ApexOrange
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CarSpec.entries.forEach { car ->
                    val selected = car == chosenCar
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("car_${car.name.lowercase()}")
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CockpitSlate else CarbonBlack.copy(alpha = 0.7f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ApexOrange else BrushedSteel,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { chosenCar = car }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(car.hoodUiColor)
                                .border(1.dp, ChromeSilver.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = car.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 14.sp,
                            color = ChromeSilver
                        )
                        Text(
                            text = "${car.maxSpeedKmh.toInt()} km/h",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = InstrumentCyan
                        )
                    }
                }
            }

            // Weather / Atmosphere
            Text(
                text = "ATMOSPHERE & WEATHER",
                style = MaterialTheme.typography.labelLarge,
                color = ApexOrange
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherMode.entries.forEach { weather ->
                    val selected = weather == chosenWeather
                    val icon = when (weather) {
                        WeatherMode.SUNNY_DAY -> Icons.Default.WbSunny
                        WeatherMode.GOLDEN_SUNSET -> Icons.Default.WbTwilight
                        WeatherMode.RAINY_NIGHT -> Icons.Default.NightsStay
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weather_${weather.name.lowercase()}")
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CockpitSlate else CarbonBlack.copy(alpha = 0.7f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ApexOrange else BrushedSteel,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { chosenWeather = weather }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) ApexOrange else MutedSteel,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = weather.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = ChromeSilver
                        )
                    }
                }
            }

            Button(
                onClick = { onStartMission(chosenMission, chosenCar, chosenWeather) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApexOrange,
                    contentColor = CarbonBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_mission_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_drive_now),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onUseMphChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalDark,
        contentColor = ChromeSilver
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = ApexOrange)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Driving Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChromeSilver
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MutedSteel)
                }
            }

            SettingSwitchRow(
                title = "Engine & Traffic Audio",
                subtitle = "Real-time RPM engine note, turn clicks, horn & rain",
                checked = preferences.soundEnabled,
                onCheckedChange = onSoundChange
            )
            SettingSwitchRow(
                title = "Haptic Impact Feedback",
                subtitle = "Tactile pulse on gear shifts, curbs & collisions",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsChange
            )
            SettingSwitchRow(
                title = "Imperial Units (MPH)",
                subtitle = if (preferences.useMph) "Speedometer in MPH" else "Speedometer in KM/H",
                checked = preferences.useMph,
                onCheckedChange = onUseMphChange
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonBlack.copy(alpha = 0.65f))
                    .border(1.dp, BrushedSteel, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Steering Sensitivity", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${(preferences.steeringSensitivity * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = ApexOrange
                    )
                }
                Slider(
                    value = preferences.steeringSensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = ApexOrange,
                        activeTrackColor = ApexOrange,
                        inactiveTrackColor = BrushedSteel
                    )
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonBlack.copy(alpha = 0.65f))
            .border(1.dp, BrushedSteel, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CarbonBlack,
                checkedTrackColor = ApexOrange
            )
        )
    }
}

@Composable
fun PauseOrOutcomeDialog(
    isPaused: Boolean,
    hud: DrivingHudState,
    useMph: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenMissions: () -> Unit
) {
    val isFinished = hud.outcome != RunOutcome.ACTIVE
    if (!isPaused && !isFinished) return

    val (title, accentColor, subtitle) = when (hud.outcome) {
        RunOutcome.MISSION_COMPLETE -> Triple(
            "DESTINATION REACHED",
            NavEmerald,
            "Clean cockpit run completed!"
        )
        RunOutcome.TIME_UP -> Triple(
            "TIME EXPIRED",
            ApexOrange,
            "Traffic slowed your run before the checkpoint."
        )
        RunOutcome.OUT_OF_FUEL -> Triple(
            "OUT OF FUEL",
            AlertRed,
            "Smooth throttle & fuel cans keep you rolling."
        )
        RunOutcome.TOTALED -> Triple(
            "CHASSIS DAMAGED",
            AlertRed,
            "Too many heavy collisions in city traffic."
        )
        RunOutcome.ACTIVE -> Triple(
            "SIMULATION PAUSED",
            ApexOrange,
            "Take a breather or switch mission."
        )
    }

    Dialog(onDismissRequest = { if (!isFinished) onResume() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GunmetalDark)
                .border(1.5.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isFinished) Icons.Default.Flag else Icons.Default.Speed,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = accentColor
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonBlack.copy(alpha = 0.7f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatChip("SCORE", "${hud.score}")
                StatChip("DIST", "${hud.distanceMeters.toInt()}m")
                val topDisplay = if (useMph) (hud.topSpeedKmh * 0.621371f).toInt() else hud.topSpeedKmh.toInt()
                StatChip("TOP SPD", "$topDisplay ${if (useMph) "mph" else "km/h"}")
                StatChip("NEAR MISS", "${hud.nearMissCount}")
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isFinished) {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexOrange, contentColor = CarbonBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_resume), fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFinished) ApexOrange else CockpitSlate,
                        contentColor = if (isFinished) CarbonBlack else ChromeSilver
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restart), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenMissions,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.action_garage), color = ChromeSilver)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = MutedSteel
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = ChromeSilver
        )
    }
}

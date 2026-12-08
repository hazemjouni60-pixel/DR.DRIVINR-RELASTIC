package com.example.model

import androidx.compose.ui.graphics.Color

enum class Gear(val label: String) {
    PARK("P"),
    REVERSE("R"),
    NEUTRAL("N"),
    DRIVE("D")
}

enum class WeatherMode(
    val displayName: String,
    val description: String
) {
    SUNNY_DAY("Sunny Day", "Clear noon sky & crisp dry asphalt"),
    GOLDEN_SUNSET("Golden Sunset", "Warm low sun & long city shadows"),
    RAINY_NIGHT("Rainy Night", "Wet reflections, headlights & wipers")
}

enum class CameraMode(val displayName: String) {
    COCKPIT("Cockpit"),
    HOOD("Hood Cam")
}

enum class MissionType(
    val title: String,
    val subtitle: String,
    val targetDistanceMeters: Float,
    val timeLimitSeconds: Float,
    val startingFuel: Float,
    val trafficDensity: Int,
    val defaultWeather: WeatherMode
) {
    CITY_CRUISE(
        title = "City Cruise",
        subtitle = "Realistic urban drive with traffic & intersections",
        targetDistanceMeters = 1800f,
        timeLimitSeconds = 180f,
        startingFuel = 1.0f,
        trafficDensity = 12,
        defaultWeather = WeatherMode.SUNNY_DAY
    ),
    HIGHWAY_RUSH(
        title = "Highway Rush",
        subtitle = "Beat the clock through dense 3-lane boulevard traffic",
        targetDistanceMeters = 2400f,
        timeLimitSeconds = 95f,
        startingFuel = 1.0f,
        trafficDensity = 16,
        defaultWeather = WeatherMode.GOLDEN_SUNSET
    ),
    FUEL_SAVER(
        title = "Fuel Saver",
        subtitle = "Manage throttle & coasting to reach the station",
        targetDistanceMeters = 1500f,
        timeLimitSeconds = 150f,
        startingFuel = 0.42f,
        trafficDensity = 11,
        defaultWeather = WeatherMode.SUNNY_DAY
    ),
    NIGHT_RAIN(
        title = "Night Rain",
        subtitle = "Low-grip wet asphalt, headlights & rain wipers",
        targetDistanceMeters = 1600f,
        timeLimitSeconds = 135f,
        startingFuel = 0.85f,
        trafficDensity = 13,
        defaultWeather = WeatherMode.RAINY_NIGHT
    )
}

enum class CarSpec(
    val displayName: String,
    val tagline: String,
    val hoodColorHex: Long,
    val hoodUiColor: Color,
    val maxSpeedKmh: Float,
    val accelPower: Float,
    val gripLevel: Float,
    val fuelEfficiency: Float,
    val basePitchHz: Float
) {
    URBAN_SEDAN(
        displayName = "Apex Sedan",
        tagline = "Balanced urban chassis · Sunset Orange",
        hoodColorHex = 0xFFE85A19,
        hoodUiColor = Color(0xFFE85A19),
        maxSpeedKmh = 185f,
        accelPower = 1.0f,
        gripLevel = 1.0f,
        fuelEfficiency = 1.0f,
        basePitchHz = 56f
    ),
    SPORT_COUPE(
        displayName = "GT Coupe",
        tagline = "High-revving twin-scroll · Cobalt Blue",
        hoodColorHex = 0xFF1E56C5,
        hoodUiColor = Color(0xFF1E56C5),
        maxSpeedKmh = 225f,
        accelPower = 1.32f,
        gripLevel = 1.18f,
        fuelEfficiency = 0.82f,
        basePitchHz = 68f
    ),
    TOURING_SUV(
        displayName = "Touring SUV",
        tagline = "High-visibility stance · Alpine Silver",
        hoodColorHex = 0xFFC5CCD6,
        hoodUiColor = Color(0xFFC5CCD6),
        maxSpeedKmh = 170f,
        accelPower = 0.92f,
        gripLevel = 0.94f,
        fuelEfficiency = 1.18f,
        basePitchHz = 46f
    )
}

enum class TrafficVehicleType(
    val width: Float,
    val height: Float,
    val length: Float
) {
    SEDAN(1.85f, 1.46f, 4.4f),
    TAXI(1.85f, 1.48f, 4.45f),
    SUV(2.02f, 1.76f, 4.75f),
    VAN(2.06f, 2.08f, 5.15f),
    BUS(2.42f, 2.95f, 9.2f)
}

data class TrafficVehicle(
    val id: Int,
    val type: TrafficVehicleType,
    val lane: Int, // 0,1 = oncoming (left of median), 2,3,4 = same direction (right of median)
    val x: Float,
    val z: Float,
    val speedMps: Float,
    val desiredSpeedMps: Float,
    val targetLane: Int,
    val bodyColor: Int,
    val isBraking: Boolean = false,
    val leftSignal: Boolean = false,
    val rightSignal: Boolean = false,
    val nearMissAwarded: Boolean = false
)

enum class PickupType {
    FUEL_CAN
}

data class RoadPickup(
    val id: Int,
    val type: PickupType,
    val lane: Int,
    val x: Float,
    val z: Float,
    val collected: Boolean = false
)

data class DriverInput(
    val steeringWheelDeg: Float = 0f, // -450f..450f
    val throttle: Float = 0f,         // 0f..1f
    val brake: Float = 0f,            // 0f..1f
    val gear: Gear = Gear.DRIVE,
    val leftSignal: Boolean = false,
    val rightSignal: Boolean = false,
    val hazardLights: Boolean = false,
    val headlightsOn: Boolean = false,
    val wipersOn: Boolean = false,
    val hornPressed: Boolean = false
)

enum class RunOutcome {
    ACTIVE,
    MISSION_COMPLETE,
    TIME_UP,
    OUT_OF_FUEL,
    TOTALED
}

data class DrivingHudState(
    val speedKmh: Float = 0f,
    val rpm: Float = 850f,
    val currentGearNumber: Int = 1,
    val gear: Gear = Gear.DRIVE,
    val fuelFraction: Float = 1f,
    val integrityFraction: Float = 1f,
    val distanceMeters: Float = 0f,
    val targetDistanceMeters: Float = 1800f,
    val remainingTimeSeconds: Float = 180f,
    val score: Int = 0,
    val nearMissCount: Int = 0,
    val topSpeedKmh: Float = 0f,
    val steeringWheelDeg: Float = 0f,
    val targetNavLane: Int = 3,
    val navLaneDistanceMeters: Float = 120f,
    val leftSignalActive: Boolean = false,
    val rightSignalActive: Boolean = false,
    val signalBlinkPhase: Boolean = false,
    val headlightsOn: Boolean = false,
    val wipersOn: Boolean = false,
    val isSkidding: Boolean = false,
    val collisionFlash: Float = 0f,
    val eventBanner: String? = null,
    val outcome: RunOutcome = RunOutcome.ACTIVE
)

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val useMph: Boolean = false,
    val steeringSensitivity: Float = 1.0f,
    val preferredWeather: WeatherMode = WeatherMode.SUNNY_DAY,
    val preferredCar: CarSpec = CarSpec.URBAN_SEDAN,
    val preferredCamera: CameraMode = CameraMode.COCKPIT
)

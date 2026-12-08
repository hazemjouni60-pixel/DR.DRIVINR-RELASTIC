package com.example

import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.DriverInput
import com.example.model.Gear
import com.example.model.MissionType
import com.example.model.WeatherMode
import com.example.simulation.DrivingPhysicsEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `throttle in drive accelerates and shifts gears`() {
        val engine = DrivingPhysicsEngine()
        engine.reset(
            mission = MissionType.CITY_CRUISE,
            carSpec = CarSpec.URBAN_SEDAN,
            weather = WeatherMode.SUNNY_DAY,
            cameraMode = CameraMode.COCKPIT,
            steeringSensitivity = 1.0f
        )

        var lastSpeed = 0f
        var maxGear = 1
        repeat(180) {
            val (hud, _) = engine.step(0.016f, DriverInput(throttle = 1f, gear = Gear.DRIVE), isPaused = false)
            lastSpeed = hud.speedKmh
            if (hud.currentGearNumber > maxGear) maxGear = hud.currentGearNumber
        }
        assertTrue("Expected car to accelerate above 60 km/h, got $lastSpeed", lastSpeed > 60f)
        assertTrue("Expected transmission to upshift above 1st gear, got $maxGear", maxGear >= 2)
    }

    @Test
    fun `braking decelerates vehicle`() {
        val engine = DrivingPhysicsEngine()
        engine.reset(
            mission = MissionType.CITY_CRUISE,
            carSpec = CarSpec.SPORT_COUPE,
            weather = WeatherMode.SUNNY_DAY,
            cameraMode = CameraMode.COCKPIT,
            steeringSensitivity = 1.0f
        )

        repeat(120) {
            engine.step(0.016f, DriverInput(throttle = 1f, gear = Gear.DRIVE), isPaused = false)
        }
        val (beforeBrake, _) = engine.step(0.016f, DriverInput(gear = Gear.DRIVE), isPaused = false)
        var afterBrakeSpeed = beforeBrake.speedKmh
        repeat(60) {
            val (hud, _) = engine.step(0.016f, DriverInput(brake = 1f, gear = Gear.DRIVE), isPaused = false)
            afterBrakeSpeed = hud.speedKmh
        }
        assertTrue("Expected speed to drop significantly when braking", afterBrakeSpeed < beforeBrake.speedKmh * 0.5f)
    }

    @Test
    fun `steering right moves vehicle right within road bounds`() {
        val engine = DrivingPhysicsEngine()
        engine.reset(
            mission = MissionType.CITY_CRUISE,
            carSpec = CarSpec.URBAN_SEDAN,
            weather = WeatherMode.SUNNY_DAY,
            cameraMode = CameraMode.COCKPIT,
            steeringSensitivity = 1.0f
        )

        var snapX = 0f
        repeat(90) {
            val (_, snap) = engine.step(
                0.016f,
                DriverInput(throttle = 0.8f, steeringWheelDeg = 220f, gear = Gear.DRIVE),
                isPaused = false
            )
            snapX = snap.playerX
        }
        assertTrue("Expected positive X shift when steering right, got $snapX", snapX > 0.5f)
    }
}

package com.example.simulation

import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.DriverInput
import com.example.model.DrivingHudState
import com.example.model.Gear
import com.example.model.MissionType
import com.example.model.PickupType
import com.example.model.RoadPickup
import com.example.model.RunOutcome
import com.example.model.TrafficVehicle
import com.example.model.TrafficVehicleType
import com.example.model.WeatherMode
import com.example.renderer.RenderSnapshot
import com.example.renderer.RoadLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class DrivingPhysicsEngine {

    private val gearRatios = floatArrayOf(3.45f, 2.08f, 1.42f, 1.05f, 0.84f, 0.69f)
    private val trafficPalette = intArrayOf(
        0xFF2A6CC2.toInt(),
        0xFFDAE0E8.toInt(),
        0xFF303640.toInt(),
        0xFFAE302C.toInt(),
        0xFF428868.toInt(),
        0xFFC6A876.toInt(),
        0xFF586070.toInt()
    )

    private var mission = MissionType.CITY_CRUISE
    private var carSpec = CarSpec.URBAN_SEDAN
    private var weather = WeatherMode.SUNNY_DAY
    private var cameraMode = CameraMode.COCKPIT
    private var steeringSensitivity = 1.0f

    private var playerX = 0f
    private var playerZ = 0f
    private var speedMps = 0f
    private var lateralVel = 0f
    private var yawRad = 0f
    private var pitchDeg = 0f
    private var rollDeg = 0f
    private var rpm = 850f
    private var gearIndex = 0 // 0..5 for D1..D6

    private var fuel = 1f
    private var integrity = 1f
    private var remainingTime = 180f
    private var score = 0
    private var nearMissCount = 0
    private var topSpeedKmh = 0f
    private var outcome = RunOutcome.ACTIVE

    private var timeSec = 0f
    private var wiperAngleRad = 0f
    private var collisionShake = 0f
    private var collisionFlash = 0f
    private var collisionCooldown = 0f
    private var eventBanner: String? = null
    private var eventBannerTimer = 0f

    private var targetNavLane = 3
    private var nextNavGateZ = 160f

    private val traffic = mutableListOf<TrafficVehicle>()
    private val pickups = mutableListOf<RoadPickup>()
    private var nextEntityId = 1
    private val rnd = Random(1337)

    fun reset(
        mission: MissionType,
        carSpec: CarSpec,
        weather: WeatherMode,
        cameraMode: CameraMode,
        steeringSensitivity: Float
    ) {
        this.mission = mission
        this.carSpec = carSpec
        this.weather = weather
        this.cameraMode = cameraMode
        this.steeringSensitivity = steeringSensitivity

        playerX = 0f
        playerZ = 0f
        speedMps = 0f
        lateralVel = 0f
        yawRad = 0f
        pitchDeg = 0f
        rollDeg = 0f
        rpm = 850f
        gearIndex = 0

        fuel = mission.startingFuel
        integrity = 1f
        remainingTime = mission.timeLimitSeconds
        score = 0
        nearMissCount = 0
        topSpeedKmh = 0f
        outcome = RunOutcome.ACTIVE

        timeSec = 0f
        wiperAngleRad = 0f
        collisionShake = 0f
        collisionFlash = 0f
        collisionCooldown = 0f
        eventBanner = null
        eventBannerTimer = 0f

        targetNavLane = 3
        nextNavGateZ = 150f

        traffic.clear()
        pickups.clear()
        spawnInitialTraffic()
        spawnInitialPickups()
    }

    fun setWeather(weather: WeatherMode) {
        this.weather = weather
    }

    fun setCarSpec(carSpec: CarSpec) {
        this.carSpec = carSpec
    }

    fun setCameraMode(cameraMode: CameraMode) {
        this.cameraMode = cameraMode
    }

    fun setSteeringSensitivity(value: Float) {
        this.steeringSensitivity = value
    }

    private fun spawnInitialTraffic() {
        val count = mission.trafficDensity
        for (i in 0 until count) {
            val isOncoming = i % 4 == 0
            val lane = if (isOncoming) rnd.nextInt(0, 2) else rnd.nextInt(2, 5)
            val z = 32f + i * (210f / count) + rnd.nextFloat() * 14f
            traffic.add(createVehicle(lane, z))
        }
    }

    private fun spawnInitialPickups() {
        if (mission == MissionType.FUEL_SAVER || mission == MissionType.CITY_CRUISE) {
            for (i in 1..6) {
                val lane = rnd.nextInt(2, 5)
                pickups.add(
                    RoadPickup(
                        id = nextEntityId++,
                        type = PickupType.FUEL_CAN,
                        lane = lane,
                        x = RoadLayout.laneCenterX(lane),
                        z = i * 240f + rnd.nextFloat() * 40f
                    )
                )
            }
        }
    }

    private fun createVehicle(lane: Int, z: Float): TrafficVehicle {
        val roll = rnd.nextFloat()
        val type = when {
            lane <= 1 && roll < 0.22f -> TrafficVehicleType.VAN
            lane == 4 && roll < 0.16f -> TrafficVehicleType.BUS
            roll < 0.34f -> TrafficVehicleType.SEDAN
            roll < 0.54f -> TrafficVehicleType.TAXI
            roll < 0.78f -> TrafficVehicleType.SUV
            else -> TrafficVehicleType.VAN
        }
        val bodyColor = when (type) {
            TrafficVehicleType.TAXI -> 0xFFE8B822.toInt()
            TrafficVehicleType.BUS -> 0xFF2C806C.toInt()
            else -> trafficPalette[rnd.nextInt(trafficPalette.size)]
        }
        val desiredSpeed = when {
            lane <= 1 -> 13.5f + rnd.nextFloat() * 5.5f // oncoming m/s
            lane == 2 -> 16.5f + rnd.nextFloat() * 5.5f // fast lane
            lane == 3 -> 13.0f + rnd.nextFloat() * 4.5f // mid lane
            else -> 9.5f + rnd.nextFloat() * 3.8f       // slow lane
        }
        return TrafficVehicle(
            id = nextEntityId++,
            type = type,
            lane = lane,
            x = RoadLayout.laneCenterX(lane),
            z = z,
            speedMps = desiredSpeed,
            desiredSpeedMps = desiredSpeed,
            targetLane = lane,
            bodyColor = bodyColor
        )
    }

    fun step(dtRaw: Float, input: DriverInput, isPaused: Boolean): Pair<DrivingHudState, RenderSnapshot> {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (!isPaused && outcome == RunOutcome.ACTIVE) {
            stepSimulation(dt, input)
        } else if (!isPaused) {
            // Even when stopped on result or menu, keep subtle time/blink alive
            timeSec += dt
        }

        val blinkPhase = ((timeSec * 2.2f).toInt() % 2) == 0
        val speedKmh = abs(speedMps) * 3.6f
        val isSkidding = abs(lateralVel) > 3.1f || (input.brake > 0.75f && speedKmh > 65f && weather == WeatherMode.RAINY_NIGHT)

        val hud = DrivingHudState(
            speedKmh = speedKmh,
            rpm = rpm,
            currentGearNumber = gearIndex + 1,
            gear = input.gear,
            fuelFraction = fuel,
            integrityFraction = integrity,
            distanceMeters = playerZ.coerceAtLeast(0f),
            targetDistanceMeters = mission.targetDistanceMeters,
            remainingTimeSeconds = remainingTime.coerceAtLeast(0f),
            score = score,
            nearMissCount = nearMissCount,
            topSpeedKmh = topSpeedKmh,
            steeringWheelDeg = input.steeringWheelDeg,
            targetNavLane = targetNavLane,
            navLaneDistanceMeters = (nextNavGateZ - playerZ).coerceAtLeast(0f),
            leftSignalActive = input.leftSignal || input.hazardLights,
            rightSignalActive = input.rightSignal || input.hazardLights,
            signalBlinkPhase = blinkPhase,
            headlightsOn = input.headlightsOn || weather == WeatherMode.RAINY_NIGHT,
            wipersOn = input.wipersOn || weather == WeatherMode.RAINY_NIGHT,
            isSkidding = isSkidding,
            collisionFlash = collisionFlash,
            eventBanner = if (eventBannerTimer > 0f) eventBanner else null,
            outcome = outcome
        )

        val bounce = if (speedKmh > 5f) {
            val roadRipple = sin(playerZ * 0.65f) * 0.008f + sin(playerZ * 1.9f) * 0.004f
            val curbBump = if (abs(playerX) > 3.9f) sin(playerZ * 6.5f) * 0.035f else 0f
            (roadRipple + curbBump) * (speedKmh / 90f).coerceIn(0.15f, 1.3f)
        } else 0f

        val snap = RenderSnapshot(
            playerX = playerX,
            playerZ = playerZ,
            speedMps = speedMps,
            yawRad = yawRad,
            pitchDeg = pitchDeg,
            rollDeg = rollDeg,
            bounceY = bounce,
            carSpec = carSpec,
            weatherMode = weather,
            cameraMode = cameraMode,
            headlightsOn = hud.headlightsOn,
            wipersOn = hud.wipersOn,
            wiperAngleRad = wiperAngleRad,
            collisionShake = collisionShake,
            targetNavLane = targetNavLane,
            navArrowZ = nextNavGateZ,
            blinkPhase = blinkPhase,
            traffic = traffic.toList(),
            pickups = pickups.toList(),
            timeSec = timeSec
        )

        return hud to snap
    }

    private fun stepSimulation(dt: Float, input: DriverInput) {
        timeSec += dt
        remainingTime -= dt
        collisionShake = (collisionShake - dt * 2.6f).coerceAtLeast(0f)
        collisionFlash = (collisionFlash - dt * 2.4f).coerceAtLeast(0f)
        collisionCooldown = (collisionCooldown - dt).coerceAtLeast(0f)
        eventBannerTimer = (eventBannerTimer - dt).coerceAtLeast(0f)

        if (input.wipersOn || weather == WeatherMode.RAINY_NIGHT) {
            wiperAngleRad += dt * 4.4f
        }

        // 1. Longitudinal drivetrain physics
        val maxSpeedMps = carSpec.maxSpeedKmh / 3.6f
        val wheelNorm = (input.steeringWheelDeg / 450f).coerceIn(-1f, 1f)
        val gripFactor = carSpec.gripLevel * (if (weather == WeatherMode.RAINY_NIGHT) 0.78f else 1.0f)

        var accel = 0f
        when (input.gear) {
            Gear.PARK -> {
                accel = if (speedMps > 0.2f) -18f else if (speedMps < -0.2f) 18f else 0f
                if (abs(speedMps) <= 0.25f) speedMps = 0f
                rpm += (850f - rpm) * (dt * 6f).coerceAtMost(1f)
            }
            Gear.NEUTRAL -> {
                val targetRev = 850f + input.throttle * 5800f
                rpm += (targetRev - rpm) * (dt * 7f).coerceAtMost(1f)
                accel = -0.35f * speedMps
            }
            Gear.REVERSE -> {
                val revPower = 6.2f * carSpec.accelPower * input.throttle
                accel = -revPower
                if (input.brake > 0.02f && speedMps < 0f) {
                    accel += 16f * input.brake
                }
                val drag = -0.02f * speedMps - 0.002f * speedMps * abs(speedMps)
                speedMps = (speedMps + (accel + drag) * dt).coerceIn(-10.5f, 0f)
                val targetRpm = 900f + abs(speedMps) * 320f + input.throttle * 1200f
                rpm += (targetRpm.coerceIn(850f, 6500f) - rpm) * (dt * 8f).coerceAtMost(1f)
            }
            Gear.DRIVE -> {
                // Automatic 6-speed shifting
                val speedRatio = (speedMps / maxSpeedMps).coerceIn(0f, 1.1f)
                val currentRatio = gearRatios[gearIndex]
                val wheelRpm = 850f + speedRatio * 5600f * (currentRatio / 1.4f)
                if (wheelRpm > 6150f && gearIndex < gearRatios.lastIndex && input.throttle > 0.1f) {
                    gearIndex++
                } else if (wheelRpm < 2200f && gearIndex > 0) {
                    gearIndex--
                }

                val torqueFactor = (0.72f + 0.35f * (gearRatios[gearIndex] / 2.2f)).coerceIn(0.65f, 1.45f)
                val driveForce = if (fuel > 0f) {
                    input.throttle * 9.8f * carSpec.accelPower * torqueFactor
                } else 0f

                val brakeForce = if (speedMps > 0.05f) {
                    input.brake * 21.5f * gripFactor
                } else 0f

                val aeroDrag = 0.00145f * speedMps * speedMps
                val rollingDrag = 0.18f + (if (abs(playerX) > 4.05f) 2.6f else 0f)
                val engineBrake = if (input.throttle < 0.05f && speedMps > 0.5f) 1.35f else 0f

                accel = driveForce - brakeForce - aeroDrag - rollingDrag - engineBrake
                speedMps = (speedMps + accel * dt).coerceIn(0f, maxSpeedMps)

                val targetRpm = (850f + (abs(speedMps) / maxSpeedMps) * 4800f * (gearRatios[gearIndex] / 1.25f) + input.throttle * 950f)
                    .coerceIn(850f, 7100f)
                rpm += (targetRpm - rpm) * (dt * 8f).coerceAtMost(1f)
            }
        }

        // Fuel consumption
        if (fuel > 0f && input.gear != Gear.PARK) {
            val baseBurn = 0.0011f
            val loadBurn = input.throttle * (rpm / 5000f) * 0.0085f
            fuel = (fuel - (baseBurn + loadBurn) * dt / carSpec.fuelEfficiency).coerceAtLeast(0f)
        }

        // 2. Steering & lateral dynamics
        val speedNorm = (abs(speedMps) / 28f).coerceIn(0f, 1.2f)
        val steerRate = wheelNorm * steeringSensitivity * 2.15f * (if (speedMps >= 0f) 1f else -1f)
        val targetYaw = if (abs(speedMps) > 0.4f) {
            steerRate * (0.35f + 0.65f * speedNorm.coerceAtMost(1f)) * 0.24f
        } else 0f
        yawRad += (targetYaw - yawRad) * (dt * 7.5f).coerceAtMost(1f)

        val desiredLatVel = sin(yawRad) * speedMps * 1.45f
        lateralVel += (desiredLatVel - lateralVel) * (dt * 8.5f * gripFactor).coerceAtMost(1f)

        playerX += lateralVel * dt
        playerZ += cos(yawRad) * speedMps * dt

        // Curb / median containment
        if (playerX < RoadLayout.PLAYER_MIN_X) {
            playerX = RoadLayout.PLAYER_MIN_X
            lateralVel = 0f
            if (abs(speedMps) > 8f) {
                speedMps *= 0.94f
                collisionShake = maxOf(collisionShake, 0.25f)
            }
        } else if (playerX > RoadLayout.PLAYER_MAX_X) {
            playerX = RoadLayout.PLAYER_MAX_X
            lateralVel = 0f
            if (abs(speedMps) > 8f) {
                speedMps *= 0.94f
                collisionShake = maxOf(collisionShake, 0.25f)
            }
        }

        // Pitch (squat/dive) & body roll
        val targetPitch = (-accel * 0.24f).coerceIn(-3.2f, 3.8f)
        pitchDeg += (targetPitch - pitchDeg) * (dt * 8f).coerceAtMost(1f)
        val targetRoll = (-lateralVel * 0.65f).coerceIn(-3.5f, 3.5f)
        rollDeg += (targetRoll - rollDeg) * (dt * 7f).coerceAtMost(1f)

        val kmh = abs(speedMps) * 3.6f
        if (kmh > topSpeedKmh) topSpeedKmh = kmh

        // Distance clean-driving score tick
        if (speedMps > 8f) {
            score += (speedMps * dt * 0.6f).toInt()
        }

        // 3. Overhead GPS Nav Gate check
        if (playerZ >= nextNavGateZ) {
            val playerLane = RoadLayout.nearestPlayerLane(playerX)
            if (playerLane == targetNavLane) {
                score += 250
                showBanner("GPS LANE BONUS +250")
            }
            targetNavLane = rnd.nextInt(2, 5)
            nextNavGateZ = playerZ + 170f + rnd.nextFloat() * 50f
        }

        // 4. Update Traffic AI & check collisions / near-misses
        updateTraffic(dt, input)

        // 5. Fuel Pickups
        for (i in pickups.indices) {
            val p = pickups[i]
            if (!p.collected && abs(p.z - playerZ) < 3.0f && abs(p.x - playerX) < 1.7f) {
                pickups[i] = p.copy(collected = true)
                fuel = (fuel + 0.35f).coerceAtMost(1f)
                score += 120
                showBanner("FUEL +35%")
            } else if (p.z < playerZ - 20f) {
                val lane = rnd.nextInt(2, 5)
                pickups[i] = p.copy(
                    lane = lane,
                    x = RoadLayout.laneCenterX(lane),
                    z = playerZ + 210f + rnd.nextFloat() * 80f,
                    collected = false
                )
            }
        }

        // 6. Outcome checks
        outcome = when {
            integrity <= 0f -> RunOutcome.TOTALED
            playerZ >= mission.targetDistanceMeters -> RunOutcome.MISSION_COMPLETE
            remainingTime <= 0f -> RunOutcome.TIME_UP
            fuel <= 0f && abs(speedMps) < 0.6f -> RunOutcome.OUT_OF_FUEL
            else -> RunOutcome.ACTIVE
        }
    }

    private fun updateTraffic(dt: Float, input: DriverInput) {
        val playerHalfW = 0.92f
        val playerHalfL = 2.2f

        for (i in traffic.indices) {
            var v = traffic[i]
            val isOncoming = v.lane <= 1

            if (isOncoming) {
                // Oncoming moves toward smaller Z (toward player)
                val newZ = v.z - v.speedMps * dt
                v = v.copy(z = newZ)
            } else {
                // Find closest vehicle ahead in the same lane
                var minGap = 999f
                var aheadSpeed = v.desiredSpeedMps
                for (j in traffic.indices) {
                    if (i == j) continue
                    val other = traffic[j]
                    if (other.lane == v.lane && other.z > v.z) {
                        val gap = (other.z - other.type.length * 0.5f) - (v.z + v.type.length * 0.5f)
                        if (gap < minGap) {
                            minGap = gap
                            aheadSpeed = other.speedMps
                        }
                    }
                }

                // Smooth car-following & brake lights
                var targetSpd = v.desiredSpeedMps
                var braking = false
                if (minGap < 22f) {
                    targetSpd = aheadSpeed.coerceAtMost(v.desiredSpeedMps)
                    if (minGap < 11f) {
                        targetSpd = (aheadSpeed * 0.72f).coerceAtLeast(3f)
                        braking = true
                    }
                }

                // Occasional safe lane change if blocked
                var newTargetLane = v.targetLane
                if (minGap < 16f && v.lane == v.targetLane && rnd.nextFloat() < 0.015f) {
                    val candidate = when (v.lane) {
                        2 -> 3
                        3 -> if (rnd.nextBoolean()) 2 else 4
                        else -> 3
                    }
                    if (isLaneClearForTraffic(candidate, v.z, v.type.length)) {
                        newTargetLane = candidate
                    }
                }

                val newSpeed = v.speedMps + (targetSpd - v.speedMps) * (dt * 2.6f).coerceAtMost(1f)
                val targetX = RoadLayout.laneCenterX(newTargetLane)
                val dx = targetX - v.x
                val newX = if (abs(dx) < 0.05f) targetX else v.x + dx * (dt * 3.0f).coerceAtMost(1f)
                val finalLane = if (abs(dx) < 0.25f) newTargetLane else v.lane

                // Yield slightly if player honks right behind them
                val playerBehind = (v.z - playerZ) in 4f..22f && abs(v.x - playerX) < 1.5f
                val leftSig = newTargetLane < v.lane || (dx < -0.15f)
                val rightSig = newTargetLane > v.lane || (dx > 0.15f) || (input.hornPressed && playerBehind)

                v = v.copy(
                    lane = finalLane,
                    targetLane = newTargetLane,
                    x = newX,
                    z = v.z + newSpeed * dt,
                    speedMps = newSpeed,
                    isBraking = braking || (newSpeed < v.speedMps - 0.35f),
                    leftSignal = leftSig,
                    rightSignal = rightSig
                )
            }

            // Recycle traffic vehicles that fall far behind or far ahead
            if (v.z < playerZ - 26f || v.z > playerZ + 260f) {
                val respawnLane = if (rnd.nextInt(4) == 0) rnd.nextInt(0, 2) else rnd.nextInt(2, 5)
                val spawnZ = playerZ + 150f + rnd.nextFloat() * 95f
                if (isLaneClearForTraffic(respawnLane, spawnZ, 8f)) {
                    v = createVehicle(respawnLane, spawnZ)
                }
            }

            // Collision & Near-Miss detection with player
            val dz = abs(v.z - playerZ)
            val dx = abs(v.x - playerX)
            val hitZ = playerHalfL + v.type.length * 0.46f
            val hitX = playerHalfW + v.type.width * 0.45f

            if (dz < hitZ && dx < hitX && collisionCooldown <= 0f) {
                val relSpeed = if (isOncoming) abs(speedMps) + v.speedMps else abs(speedMps - v.speedMps)
                val damage = (relSpeed / 42f).coerceIn(0.10f, 0.42f)
                integrity = (integrity - damage).coerceAtLeast(0f)
                speedMps *= 0.35f
                collisionShake = 1.0f
                collisionFlash = 1.0f
                collisionCooldown = 0.85f
                // Nudge player clear laterally
                playerX += if (playerX >= v.x) 0.85f else -0.85f
                playerX = playerX.coerceIn(RoadLayout.PLAYER_MIN_X, RoadLayout.PLAYER_MAX_X)
                showBanner("IMPACT -${(damage * 100).toInt()}%")
                v = v.copy(nearMissAwarded = true)
            } else if (!v.nearMissAwarded && dz < hitZ + 1.5f && dx < hitX + 1.15f && abs(speedMps) > 15.5f) {
                nearMissCount++
                score += 150
                showBanner("NEAR MISS +150")
                v = v.copy(nearMissAwarded = true)
            }

            traffic[i] = v
        }
    }

    private fun isLaneClearForTraffic(lane: Int, z: Float, minSpacing: Float): Boolean {
        for (other in traffic) {
            if (other.lane == lane || other.targetLane == lane) {
                if (abs(other.z - z) < minSpacing + other.type.length + 12f) {
                    return false
                }
            }
        }
        return true
    }

    private fun showBanner(text: String) {
        eventBanner = text
        eventBannerTimer = 1.6f
    }
}

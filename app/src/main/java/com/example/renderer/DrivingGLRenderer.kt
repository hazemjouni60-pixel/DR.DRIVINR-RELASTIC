package com.example.renderer

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.RoadPickup
import com.example.model.TrafficVehicle
import com.example.model.TrafficVehicleType
import com.example.model.WeatherMode
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class RenderSnapshot(
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val speedMps: Float = 0f,
    val yawRad: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val bounceY: Float = 0f,
    val carSpec: CarSpec = CarSpec.URBAN_SEDAN,
    val weatherMode: WeatherMode = WeatherMode.SUNNY_DAY,
    val cameraMode: CameraMode = CameraMode.COCKPIT,
    val headlightsOn: Boolean = false,
    val wipersOn: Boolean = false,
    val wiperAngleRad: Float = 0f,
    val collisionShake: Float = 0f,
    val targetNavLane: Int = 3,
    val navArrowZ: Float = 60f,
    val blinkPhase: Boolean = false,
    val traffic: List<TrafficVehicle> = emptyList(),
    val pickups: List<RoadPickup> = emptyList(),
    val timeSec: Float = 0f
)

class DrivingGLRenderer : GLSurfaceView.Renderer {

    @Volatile
    var snapshot: RenderSnapshot = RenderSnapshot()

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var aTex = 0

    private var uMvp = 0
    private var uModel = 0
    private var uTex = 0
    private var uUseTex = 0
    private var uTint = 0
    private var uLightDir = 0
    private var uLightColor = 0
    private var uAmbient = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uEmissive = 0
    private var uCameraPos = 0
    private var uHeadlights = 0
    private var uHeadlightOrigin = 0
    private var uWetness = 0

    private lateinit var textures: ProceduralTextures.TextureSet
    private lateinit var roadQuad: Mesh
    private lateinit var oncomingQuad: Mesh
    private lateinit var sidewalkQuad: Mesh
    private lateinit var fenceQuad: Mesh
    private lateinit var boxMesh: Mesh
    private lateinit var buildingBoxMesh: Mesh
    private lateinit var cabinMesh: Mesh
    private lateinit var navArrowMesh: Mesh
    private lateinit var haloQuad: Mesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Pre-allocated raindrop seeds
    private val rainSeeds = FloatArray(90) { idx -> ((idx * 73 + 19) % 100) / 100f }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPos = GLES20.glGetAttribLocation(program, "a_Position")
        aNormal = GLES20.glGetAttribLocation(program, "a_Normal")
        aTex = GLES20.glGetAttribLocation(program, "a_TexCoord")

        uMvp = GLES20.glGetUniformLocation(program, "u_MVPMatrix")
        uModel = GLES20.glGetUniformLocation(program, "u_ModelMatrix")
        uTex = GLES20.glGetUniformLocation(program, "u_Texture")
        uUseTex = GLES20.glGetUniformLocation(program, "u_UseTexture")
        uTint = GLES20.glGetUniformLocation(program, "u_TintColor")
        uLightDir = GLES20.glGetUniformLocation(program, "u_LightDir")
        uLightColor = GLES20.glGetUniformLocation(program, "u_LightColor")
        uAmbient = GLES20.glGetUniformLocation(program, "u_AmbientColor")
        uFogColor = GLES20.glGetUniformLocation(program, "u_FogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "u_FogDensity")
        uEmissive = GLES20.glGetUniformLocation(program, "u_Emissive")
        uCameraPos = GLES20.glGetUniformLocation(program, "u_CameraPos")
        uHeadlights = GLES20.glGetUniformLocation(program, "u_HeadlightsOn")
        uHeadlightOrigin = GLES20.glGetUniformLocation(program, "u_HeadlightOrigin")
        uWetness = GLES20.glGetUniformLocation(program, "u_Wetness")

        textures = ProceduralTextures.createAll()
        roadQuad = CityMeshes.createGroundQuad(uRepeat = 1f, vRepeat = 4f)
        oncomingQuad = CityMeshes.createGroundQuad(uRepeat = 1f, vRepeat = 4f)
        sidewalkQuad = CityMeshes.createGroundQuad(uRepeat = 1f, vRepeat = 8f)
        fenceQuad = CityMeshes.createVerticalQuad(uRepeat = 14f, vRepeat = 1f)
        boxMesh = CityMeshes.createBox(uSide = 1f, vSide = 1f)
        buildingBoxMesh = CityMeshes.createBox(uSide = 1.6f, vSide = 2.2f)
        cabinMesh = CityMeshes.createSlopedCabin(topWidthRatio = 0.78f, frontSlope = 0.25f, rearSlope = 0.16f)
        navArrowMesh = CityMeshes.createNavArrowMesh()
        haloQuad = CityMeshes.createVerticalQuad(1f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        // Realistic cockpit FOV (~62 deg vertical)
        Matrix.perspectiveM(projMatrix, 0, 60f, aspect, 0.2f, 320f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val snap = snapshot
        val weather = snap.weatherMode

        val (skyR, skyG, skyB) = when (weather) {
            WeatherMode.SUNNY_DAY -> Triple(0.58f, 0.76f, 0.92f)
            WeatherMode.GOLDEN_SUNSET -> Triple(0.84f, 0.50f, 0.34f)
            WeatherMode.RAINY_NIGHT -> Triple(0.06f, 0.09f, 0.15f)
        }
        val (fogR, fogG, fogB, fogDensity) = when (weather) {
            WeatherMode.SUNNY_DAY -> floatArrayOf(0.72f, 0.83f, 0.92f, 0.0042f)
            WeatherMode.GOLDEN_SUNSET -> floatArrayOf(0.82f, 0.52f, 0.36f, 0.0056f)
            WeatherMode.RAINY_NIGHT -> floatArrayOf(0.07f, 0.10f, 0.16f, 0.0095f)
        }

        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)

        // Setup global lighting
        when (weather) {
            WeatherMode.SUNNY_DAY -> {
                GLES20.glUniform3f(uLightDir, 0.45f, 0.82f, 0.35f)
                GLES20.glUniform3f(uLightColor, 1.0f, 0.97f, 0.90f)
                GLES20.glUniform3f(uAmbient, 0.44f, 0.47f, 0.52f)
                GLES20.glUniform1f(uWetness, 0.08f)
            }
            WeatherMode.GOLDEN_SUNSET -> {
                GLES20.glUniform3f(uLightDir, -0.55f, 0.32f, -0.77f)
                GLES20.glUniform3f(uLightColor, 1.0f, 0.68f, 0.38f)
                GLES20.glUniform3f(uAmbient, 0.34f, 0.27f, 0.30f)
                GLES20.glUniform1f(uWetness, 0.16f)
            }
            WeatherMode.RAINY_NIGHT -> {
                GLES20.glUniform3f(uLightDir, 0.2f, 0.85f, 0.48f)
                GLES20.glUniform3f(uLightColor, 0.34f, 0.42f, 0.58f)
                GLES20.glUniform3f(uAmbient, 0.14f, 0.17f, 0.24f)
                GLES20.glUniform1f(uWetness, 0.90f)
            }
        }
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, fogDensity)

        val headlightsActive = if (snap.headlightsOn || weather == WeatherMode.RAINY_NIGHT) 1f else 0f
        GLES20.glUniform1f(uHeadlights, headlightsActive)
        GLES20.glUniform3f(uHeadlightOrigin, snap.playerX, 0.65f, -1.8f)

        // Camera setup (relative Z: player is at GL Z = 0)
        val isCockpit = snap.cameraMode == CameraMode.COCKPIT
        val shakeX = if (snap.collisionShake > 0.001f) sin(snap.timeSec * 58f) * snap.collisionShake * 0.18f else 0f
        val shakeY = if (snap.collisionShake > 0.001f) cos(snap.timeSec * 47f) * snap.collisionShake * 0.14f else 0f

        val baseEyeY = when {
            !isCockpit -> 1.18f
            snap.carSpec == CarSpec.TOURING_SUV -> 1.44f
            snap.carSpec == CarSpec.SPORT_COUPE -> 1.16f
            else -> 1.26f
        }
        val eyeX = snap.playerX + (if (isCockpit) 0.26f else 0f) + shakeX
        val eyeY = baseEyeY + snap.bounceY + shakeY
        val eyeZ = if (isCockpit) 0.15f else -1.55f

        val pitchRad = Math.toRadians(snap.pitchDeg.toDouble()).toFloat()
        val rollRad = Math.toRadians(snap.rollDeg.toDouble()).toFloat()
        val lookDist = 50f
        val lookX = eyeX + sin(snap.yawRad) * lookDist
        val lookY = eyeY - 1.2f + sin(pitchRad) * lookDist
        val lookZ = eyeZ - cos(snap.yawRad) * lookDist

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            lookX, lookY, lookZ,
            sin(rollRad), cos(rollRad), 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniform3f(uCameraPos, eyeX, eyeY, eyeZ)

        // 1. Sky upper gradient backdrop & horizon sun/moon glow
        drawSkyBackdrop(weather, eyeX, eyeY)

        // 2. Repeating 40m urban boulevard chunks
        val chunkLen = 40f
        val baseChunk = floor(snap.playerZ / chunkLen).toInt()
        for (chunkIdx in (baseChunk - 1)..(baseChunk + 6)) {
            val chunkCenterWorldZ = (chunkIdx + 0.5f) * chunkLen
            val glZ = -(chunkCenterWorldZ - snap.playerZ)
            drawRoadChunk(chunkIdx, glZ, chunkLen, weather)
        }

        // 3. Pickups (Fuel Cans)
        for (pickup in snap.pickups) {
            if (!pickup.collected) {
                val glZ = -(pickup.z - snap.playerZ)
                if (glZ in -200f..15f) {
                    drawFuelCan(pickup.x, glZ, snap.timeSec)
                }
            }
        }

        // 4. Traffic vehicles
        for (vehicle in snap.traffic) {
            val glZ = -(vehicle.z - snap.playerZ)
            if (glZ in -220f..28f) {
                drawTrafficVehicle(vehicle, glZ, weather, snap.blinkPhase)
            }
        }

        // 5. Overhead Green GPS Guidance Arrow
        val navGlZ = -(snap.navArrowZ - snap.playerZ)
        if (navGlZ in -160f..-10f) {
            drawNavArrow(RoadLayout.laneCenterX(snap.targetNavLane), navGlZ, snap.timeSec)
        }

        // 6. Rain streaks if Rainy Night
        if (weather == WeatherMode.RAINY_NIGHT) {
            drawRainStreaks(eyeX, eyeY, snap.timeSec, snap.speedMps)
        }

        // 7. Player's sculpted 3D car hood + wipers (Cockpit view)
        if (isCockpit) {
            drawPlayerHoodAndWipers(snap, eyeY)
        }
    }

    private fun drawSkyBackdrop(weather: WeatherMode, eyeX: Float, eyeY: Float) {
        GLES20.glDepthMask(false)
        val (topR, topG, topB) = when (weather) {
            WeatherMode.SUNNY_DAY -> Triple(0.24f, 0.52f, 0.86f)
            WeatherMode.GOLDEN_SUNSET -> Triple(0.19f, 0.22f, 0.42f)
            WeatherMode.RAINY_NIGHT -> Triple(0.03f, 0.05f, 0.10f)
        }
        // High sky band
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, eyeX, eyeY + 55f, -260f)
        Matrix.scaleM(modelMatrix, 0, 520f, 130f, 1f)
        drawMesh(boxMesh, textures.whiteTex, false, topR, topG, topB, 1f, 1f)

        // Sun / moon atmospheric halo on horizon
        if (weather != WeatherMode.RAINY_NIGHT) {
            val (hr, hg, hb) = if (weather == WeatherMode.GOLDEN_SUNSET) {
                Triple(1.0f, 0.62f, 0.25f)
            } else {
                Triple(1.0f, 0.96f, 0.85f)
            }
            val sunX = if (weather == WeatherMode.GOLDEN_SUNSET) eyeX - 38f else eyeX + 52f
            val sunY = if (weather == WeatherMode.GOLDEN_SUNSET) 18f else 64f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sunX, sunY, -250f)
            Matrix.scaleM(modelMatrix, 0, 68f, 68f, 1f)
            drawMesh(haloQuad, textures.haloTex, true, hr, hg, hb, 0.85f, 1f)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawRoadChunk(chunkIdx: Int, glZ: Float, chunkLen: Float, weather: WeatherMode) {
        // Main 3-lane carriageway
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, glZ)
        Matrix.scaleM(modelMatrix, 0, RoadLayout.MAIN_ROAD_WIDTH, 1f, chunkLen)
        drawMesh(roadQuad, textures.mainRoadTex, true, 1f, 1f, 1f, 1f, 0f)

        // Oncoming 2-lane carriageway
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, (RoadLayout.ONCOMING_LEFT + RoadLayout.ONCOMING_RIGHT) * 0.5f, 0f, glZ)
        Matrix.scaleM(modelMatrix, 0, RoadLayout.ONCOMING_WIDTH, 1f, chunkLen)
        drawMesh(oncomingQuad, textures.oncomingRoadTex, true, 1f, 1f, 1f, 1f, 0f)

        // Raised Median
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, (RoadLayout.MEDIAN_LEFT + RoadLayout.MEDIAN_RIGHT) * 0.5f, 0.12f, glZ)
        Matrix.scaleM(modelMatrix, 0, RoadLayout.MEDIAN_WIDTH, 0.24f, chunkLen)
        drawMesh(boxMesh, textures.medianTex, true, 1f, 1f, 1f, 1f, 0f)

        // Right Sidewalk
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, (RoadLayout.RIGHT_SIDEWALK_LEFT + RoadLayout.RIGHT_SIDEWALK_RIGHT) * 0.5f, 0.09f, glZ)
        Matrix.scaleM(modelMatrix, 0, RoadLayout.RIGHT_SIDEWALK_RIGHT - RoadLayout.RIGHT_SIDEWALK_LEFT, 0.18f, chunkLen)
        drawMesh(boxMesh, textures.sidewalkTex, true, 1f, 1f, 1f, 1f, 0f)

        // Left Sidewalk
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, (RoadLayout.LEFT_SIDEWALK_LEFT + RoadLayout.LEFT_SIDEWALK_RIGHT) * 0.5f, 0.09f, glZ)
        Matrix.scaleM(modelMatrix, 0, RoadLayout.LEFT_SIDEWALK_RIGHT - RoadLayout.LEFT_SIDEWALK_LEFT, 0.18f, chunkLen)
        drawMesh(boxMesh, textures.sidewalkTex, true, 1f, 1f, 1f, 1f, 0f)

        // Right Sidewalk Iron Pedestrian Fence (rotated 90 deg along Z)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, RoadLayout.RIGHT_SIDEWALK_LEFT + 0.14f, 0.65f, glZ)
        Matrix.rotateM(modelMatrix, 0, 90f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, chunkLen, 0.95f, 1f)
        drawMesh(fenceQuad, textures.fenceTex, true, 0.9f, 0.9f, 0.92f, 1f, 0f)

        // Streetlights on median and right sidewalk
        drawStreetlight(RoadLayout.MEDIAN_LEFT + 0.9f, glZ, faceRight = true, weather = weather)
        drawStreetlight(RoadLayout.RIGHT_SIDEWALK_LEFT + 0.45f, glZ - 18f, faceRight = false, weather = weather)

        // Two multi-story city buildings per side per 40m chunk
        val nightBoost = if (weather == WeatherMode.RAINY_NIGHT) 0.25f else 0f
        for (sub in 0..1) {
            val bZ = glZ - 10f + sub * 20f
            val seedR = abs((chunkIdx * 31 + sub * 17 + 7))
            val seedL = abs((chunkIdx * 43 + sub * 23 + 13))

            val heightR = 16f + (seedR % 5) * 4.5f
            val depthR = 12f + (seedR % 3) * 2.5f
            val texR = textures.buildings[seedR % textures.buildings.size]
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, RoadLayout.RIGHT_BUILDING_X + depthR * 0.5f, heightR * 0.5f, bZ)
            Matrix.scaleM(modelMatrix, 0, depthR, heightR, 19.2f)
            drawMesh(buildingBoxMesh, texR, true, 1f, 1f, 1f, 1f, nightBoost)

            val heightL = 15f + (seedL % 5) * 4.2f
            val depthL = 12f + (seedL % 3) * 2.5f
            val texL = textures.buildings[seedL % textures.buildings.size]
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, RoadLayout.LEFT_BUILDING_X - depthL * 0.5f, heightL * 0.5f, bZ)
            Matrix.scaleM(modelMatrix, 0, depthL, heightL, 19.2f)
            drawMesh(buildingBoxMesh, texL, true, 1f, 1f, 1f, 1f, nightBoost)
        }
    }

    private fun drawStreetlight(x: Float, glZ: Float, faceRight: Boolean, weather: WeatherMode) {
        // Pole
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 3.3f, glZ)
        Matrix.scaleM(modelMatrix, 0, 0.14f, 6.4f, 0.14f)
        drawMesh(boxMesh, textures.whiteTex, false, 0.28f, 0.31f, 0.36f, 1f, 0f)

        // Arm
        val armDir = if (faceRight) 1f else -1f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x + armDir * 0.7f, 6.45f, glZ)
        Matrix.scaleM(modelMatrix, 0, 1.45f, 0.11f, 0.12f)
        drawMesh(boxMesh, textures.whiteTex, false, 0.28f, 0.31f, 0.36f, 1f, 0f)

        // Lamp luminaire
        val lampX = x + armDir * 1.32f
        val lampEmissive = if (weather == WeatherMode.SUNNY_DAY) 0.2f else 1.0f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, lampX, 6.38f, glZ)
        Matrix.scaleM(modelMatrix, 0, 0.42f, 0.12f, 0.22f)
        drawMesh(boxMesh, textures.whiteTex, false, 1f, 0.90f, 0.68f, 1f, lampEmissive)

        if (weather != WeatherMode.SUNNY_DAY) {
            GLES20.glDepthMask(false)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, lampX, 6.30f, glZ)
            Matrix.scaleM(modelMatrix, 0, 2.8f, 2.8f, 1f)
            drawMesh(haloQuad, textures.haloTex, true, 1f, 0.84f, 0.54f, 0.65f, 1f)
            GLES20.glDepthMask(true)
        }
    }

    private fun drawTrafficVehicle(
        v: TrafficVehicle,
        glZ: Float,
        weather: WeatherMode,
        blinkPhase: Boolean
    ) {
        val isOncoming = v.lane <= 1
        val yawDeg = if (isOncoming) 180f else {
            val dx = RoadLayout.laneCenterX(v.targetLane) - v.x
            (dx * 5.5f).coerceIn(-12f, 12f)
        }

        val r = Color.red(v.bodyColor) / 255f
        val g = Color.green(v.bodyColor) / 255f
        val b = Color.blue(v.bodyColor) / 255f

        val bodyH = when (v.type) {
            TrafficVehicleType.BUS -> 2.45f
            TrafficVehicleType.VAN -> 1.45f
            TrafficVehicleType.SUV -> 0.88f
            else -> 0.72f
        }
        val bodyY = 0.26f + bodyH * 0.5f

        // Helper for local vehicle transform
        fun setLocal(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, 0f, glZ)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        }

        // Main lower body
        setLocal(0f, bodyY, 0f, v.type.width, bodyH, v.type.length)
        drawMesh(boxMesh, textures.whiteTex, false, r, g, b, 1f, 0f)

        // Upper cabin (dark glass + painted pillars)
        if (v.type == TrafficVehicleType.BUS) {
            // Bus window band
            setLocal(0f, bodyY + 0.42f, 0f, v.type.width + 0.02f, 0.95f, v.type.length * 0.90f)
            drawMesh(boxMesh, textures.whiteTex, false, 0.12f, 0.16f, 0.22f, 1f, 0.12f)
        } else {
            val cabinH = v.type.height - bodyH - 0.24f
            val cabinLen = if (v.type == TrafficVehicleType.VAN) v.type.length * 0.74f else v.type.length * 0.52f
            val cabinZ = if (v.type == TrafficVehicleType.VAN) 0.18f else 0.14f
            setLocal(0f, 0.26f + bodyH, cabinZ, v.type.width * 0.88f, cabinH.coerceAtLeast(0.42f), cabinLen)
            drawMesh(cabinMesh, textures.whiteTex, false, 0.11f, 0.15f, 0.20f, 1f, 0.05f)

            // Painted roof cap
            setLocal(0f, 0.26f + bodyH + cabinH * 0.95f, cabinZ, v.type.width * 0.68f, 0.07f, cabinLen * 0.56f)
            drawMesh(boxMesh, textures.whiteTex, false, r * 0.95f, g * 0.95f, b * 0.95f, 1f, 0f)
        }

        // Taxi roof sign
        if (v.type == TrafficVehicleType.TAXI) {
            setLocal(0f, v.type.height + 0.08f, -0.1f, 0.54f, 0.18f, 0.24f)
            drawMesh(boxMesh, textures.whiteTex, false, 1.0f, 0.85f, 0.2f, 1f, 0.85f)
        }

        // 4 Wheels
        val wheelZ = v.type.length * 0.32f
        val wheelX = v.type.width * 0.48f
        for (wx in floatArrayOf(-wheelX, wheelX)) {
            for (wz in floatArrayOf(-wheelZ, wheelZ)) {
                setLocal(wx, 0.34f, wz, 0.22f, 0.62f, 0.62f)
                drawMesh(boxMesh, textures.whiteTex, false, 0.09f, 0.09f, 0.10f, 1f, 0f)
            }
        }

        // Rear taillights & brake lights (at +Z in vehicle local coords because -Z is forward)
        val tailZ = v.type.length * 0.50f + 0.02f
        val tailY = 0.26f + bodyH * 0.56f
        val lightX = v.type.width * 0.34f
        val brakeGlow = if (v.isBraking) 1.0f else if (weather == WeatherMode.RAINY_NIGHT) 0.75f else 0.35f
        val tailR = if (v.isBraking) 1.0f else 0.78f
        val tailG = if (v.isBraking) 0.14f else 0.05f

        for (lx in floatArrayOf(-lightX, lightX)) {
            setLocal(lx, tailY, tailZ, 0.34f, 0.15f, 0.04f)
            drawMesh(boxMesh, textures.whiteTex, false, tailR, tailG, 0.05f, 1f, brakeGlow)
        }

        // Amber turn signals
        if (blinkPhase && (v.leftSignal || v.rightSignal)) {
            val sigX = if (v.leftSignal) -lightX - 0.14f else lightX + 0.14f
            setLocal(sigX, tailY - 0.12f, tailZ, 0.18f, 0.11f, 0.05f)
            drawMesh(boxMesh, textures.whiteTex, false, 1.0f, 0.62f, 0.06f, 1f, 1.0f)
        }

        // Front headlights (facing -Z in local coords, so oncoming cars have bright headlights facing player!)
        val headZ = -v.type.length * 0.50f - 0.02f
        val headGlow = if (weather == WeatherMode.SUNNY_DAY) 0.35f else 1.0f
        for (lx in floatArrayOf(-lightX, lightX)) {
            setLocal(lx, tailY - 0.08f, headZ, 0.32f, 0.15f, 0.04f)
            drawMesh(boxMesh, textures.whiteTex, false, 1.0f, 0.96f, 0.84f, 1f, headGlow)
        }
    }

    private fun drawFuelCan(x: Float, glZ: Float, timeSec: Float) {
        val bob = sin(timeSec * 3.5f) * 0.14f
        val rot = (timeSec * 85f) % 360f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 0.75f + bob, glZ)
        Matrix.rotateM(modelMatrix, 0, rot, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.65f, 0.85f, 0.42f)
        drawMesh(boxMesh, textures.whiteTex, false, 0.96f, 0.35f, 0.12f, 1f, 0.75f)

        // Glowing green cap/handle
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 1.24f + bob, glZ)
        Matrix.rotateM(modelMatrix, 0, rot, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.28f, 0.18f, 0.22f)
        drawMesh(boxMesh, textures.whiteTex, false, 0.22f, 0.92f, 0.46f, 1f, 0.95f)
    }

    private fun drawNavArrow(x: Float, glZ: Float, timeSec: Float) {
        val bob = sin(timeSec * 4.2f) * 0.16f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 4.4f + bob, glZ)
        Matrix.scaleM(modelMatrix, 0, 1.4f, 1.4f, 1.4f)
        drawMesh(navArrowMesh, textures.whiteTex, false, 0.22f, 0.94f, 0.42f, 0.92f, 0.92f)
    }

    private fun drawRainStreaks(eyeX: Float, eyeY: Float, timeSec: Float, speedMps: Float) {
        GLES20.glDepthMask(false)
        val dropSpeed = 14f + speedMps * 0.45f
        for (i in 0 until rainSeeds.size step 3) {
            val sx = (rainSeeds[i] - 0.5f) * 14f + eyeX
            val sz = -2.2f - rainSeeds[i + 1] * 18f
            val sy = ((rainSeeds[i + 2] * 9f - timeSec * dropSpeed) % 9f + 9f) % 9f - 0.5f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sx, sy + (eyeY - 1.2f), sz)
            Matrix.rotateM(modelMatrix, 0, -10f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.025f, 0.55f, 0.025f)
            drawMesh(boxMesh, textures.whiteTex, false, 0.65f, 0.78f, 0.95f, 0.42f, 0.6f)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawPlayerHoodAndWipers(snap: RenderSnapshot, eyeY: Float) {
        val hoodHex = snap.carSpec.hoodColorHex
        val r = ((hoodHex shr 16) and 0xFF) / 255f
        val g = ((hoodHex shr 8) and 0xFF) / 255f
        val b = (hoodHex and 0xFF) / 255f

        val hoodBaseY = eyeY - 0.62f
        val rollRad = snap.rollDeg * 0.45f
        val pitchRad = snap.pitchDeg * 0.45f

        // Sculpted main car hood extending forward from beneath the windshield
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, snap.playerX, hoodBaseY, -1.25f)
        Matrix.rotateM(modelMatrix, 0, -snap.yawRad * 24f, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchRad, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rollRad, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 1.88f, 0.16f, 1.65f)
        drawMesh(cabinMesh, textures.whiteTex, false, r, g, b, 1f, 0.04f)

        // Subtle dark cowl / wiper deck at base of windshield
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, snap.playerX, hoodBaseY - 0.02f, -0.50f)
        Matrix.scaleM(modelMatrix, 0, 2.05f, 0.12f, 0.25f)
        drawMesh(boxMesh, textures.whiteTex, false, 0.07f, 0.08f, 0.10f, 1f, 0f)

        // Animated 3D windshield wipers when wipersOn
        if (snap.wipersOn || snap.weatherMode == WeatherMode.RAINY_NIGHT) {
            val sweepDeg = sin(snap.wiperAngleRad) * 42f + 44f
            for (pivotOffset in floatArrayOf(-0.38f, 0.32f)) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, snap.playerX + pivotOffset, hoodBaseY + 0.05f, -0.46f)
                Matrix.rotateM(modelMatrix, 0, sweepDeg, 0f, 0f, 1f)
                Matrix.translateM(modelMatrix, 0, 0.34f, 0.02f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.68f, 0.024f, 0.024f)
                drawMesh(boxMesh, textures.whiteTex, false, 0.05f, 0.05f, 0.06f, 1f, 0f)
            }
        }
    }

    private fun drawMesh(
        mesh: Mesh,
        texId: Int,
        useTex: Boolean,
        r: Float,
        g: Float,
        b: Float,
        a: Float,
        emissive: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform1i(uUseTex, if (useTex) 1 else 0)
        GLES20.glUniform4f(uTint, r, g, b, a)
        GLES20.glUniform1f(uEmissive, emissive)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTex, 0)

        mesh.bindAndDraw(aPos, aNormal, aTex)
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 u_MVPMatrix;
            uniform mat4 u_ModelMatrix;
            attribute vec3 a_Position;
            attribute vec3 a_Normal;
            attribute vec2 a_TexCoord;

            varying vec3 v_WorldPos;
            varying vec3 v_Normal;
            varying vec2 v_TexCoord;

            void main() {
                vec4 worldPos = u_ModelMatrix * vec4(a_Position, 1.0);
                v_WorldPos = worldPos.xyz;
                v_Normal = normalize(mat3(u_ModelMatrix) * a_Normal);
                v_TexCoord = a_TexCoord;
                gl_Position = u_MVPMatrix * vec4(a_Position, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D u_Texture;
            uniform int u_UseTexture;
            uniform vec4 u_TintColor;
            uniform vec3 u_LightDir;
            uniform vec3 u_LightColor;
            uniform vec3 u_AmbientColor;
            uniform vec3 u_FogColor;
            uniform float u_FogDensity;
            uniform float u_Emissive;
            uniform vec3 u_CameraPos;
            uniform float u_HeadlightsOn;
            uniform vec3 u_HeadlightOrigin;
            uniform float u_Wetness;

            varying vec3 v_WorldPos;
            varying vec3 v_Normal;
            varying vec2 v_TexCoord;

            void main() {
                vec4 texColor = (u_UseTexture == 1) ? texture2D(u_Texture, v_TexCoord) : vec4(1.0);
                vec4 baseColor = texColor * u_TintColor;
                if (baseColor.a < 0.05) discard;

                vec3 N = normalize(v_Normal);
                vec3 L = normalize(u_LightDir);
                vec3 V = normalize(u_CameraPos - v_WorldPos);

                float diff = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float shininess = mix(18.0, 64.0, u_Wetness);
                float spec = pow(max(dot(N, H), 0.0), shininess) * mix(0.18, 0.55, u_Wetness);

                vec3 lit = baseColor.rgb * (u_AmbientColor + u_LightColor * diff) + u_LightColor * spec * 0.45;

                // Dual player headlight beams projecting forward (-Z)
                if (u_HeadlightsOn > 0.5) {
                    vec3 toFrag = v_WorldPos - u_HeadlightOrigin;
                    float forwardDist = -toFrag.z;
                    if (forwardDist > 0.5 && forwardDist < 85.0) {
                        float coneWidth = 1.6 + forwardDist * 0.14;
                        float lat = abs(toFrag.x) / coneWidth;
                        float radial = clamp(1.0 - lat, 0.0, 1.0);
                        float atten = clamp(1.0 - forwardDist / 85.0, 0.0, 1.0);
                        float beam = radial * radial * atten * atten;
                        lit += baseColor.rgb * vec3(1.0, 0.94, 0.80) * beam * 1.45;
                    }
                }

                // Emissive override for brake lights, headlights, lamps, nav arrow
                vec3 finalRgb = mix(lit, baseColor.rgb * 1.15, clamp(u_Emissive, 0.0, 1.0));

                // Exponential squared atmospheric distance fog
                float dist = length(u_CameraPos - v_WorldPos);
                float fogFactor = exp(-pow(dist * u_FogDensity, 2.0));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                finalRgb = mix(u_FogColor, finalRgb, fogFactor);

                gl_FragColor = vec4(finalRgb, baseColor.a);
            }
        """
    }
}

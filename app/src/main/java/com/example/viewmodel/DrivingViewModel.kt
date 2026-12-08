package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.EngineAudioSynthesizer
import com.example.data.PreferencesRepository
import com.example.model.CameraMode
import com.example.model.CarSpec
import com.example.model.DriverInput
import com.example.model.DrivingHudState
import com.example.model.Gear
import com.example.model.MissionType
import com.example.model.RunOutcome
import com.example.model.UserPreferences
import com.example.model.WeatherMode
import com.example.renderer.DrivingGLRenderer
import com.example.simulation.DrivingPhysicsEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class AppUiState(
    val activeMission: MissionType = MissionType.CITY_CRUISE,
    val selectedCar: CarSpec = CarSpec.URBAN_SEDAN,
    val weatherMode: WeatherMode = WeatherMode.SUNNY_DAY,
    val cameraMode: CameraMode = CameraMode.COCKPIT,
    val isPaused: Boolean = false,
    val showGarageSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val hud: DrivingHudState = DrivingHudState(),
    val gasPressed: Boolean = false,
    val brakePressed: Boolean = false,
    val hazardOn: Boolean = false,
    val hornPressed: Boolean = false
)

class DrivingViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val physics = DrivingPhysicsEngine()
    private val audio = EngineAudioSynthesizer()

    @Volatile
    private var glRenderer: DrivingGLRenderer? = null

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    @Volatile
    private var driverInput = DriverInput()

    @Volatile
    private var isSteeringActive = false

    @Volatile
    private var gasHeld = false

    @Volatile
    private var brakeHeld = false

    @Volatile
    private var isPausedInternal = false

    private var loopJob: Job? = null

    init {
        viewModelScope.launch {
            val initialPrefs = prefsRepo.preferencesFlow.first()
            _uiState.value = _uiState.value.copy(
                preferences = initialPrefs,
                selectedCar = initialPrefs.preferredCar,
                weatherMode = initialPrefs.preferredWeather,
                cameraMode = initialPrefs.preferredCamera
            )
            audio.setEnabled(initialPrefs.soundEnabled)
            physics.reset(
                mission = MissionType.CITY_CRUISE,
                carSpec = initialPrefs.preferredCar,
                weather = initialPrefs.preferredWeather,
                cameraMode = initialPrefs.preferredCamera,
                steeringSensitivity = initialPrefs.steeringSensitivity
            )
            startSimulationLoop()
        }

        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.value = _uiState.value.copy(preferences = prefs)
                audio.setEnabled(prefs.soundEnabled)
                physics.setSteeringSensitivity(prefs.steeringSensitivity)
            }
        }
    }

    fun attachRenderer(renderer: DrivingGLRenderer) {
        glRenderer = renderer
    }

    fun onLifecycleResume() {
        audio.start()
        audio.setPaused(isPausedInternal)
    }

    fun onLifecyclePause() {
        audio.setPaused(true)
    }

    override fun onCleared() {
        loopJob?.cancel()
        audio.stop()
        super.onCleared()
    }

    private fun startSimulationLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.004f, 0.04f)
                lastNs = nowNs

                // Smooth progressive pedal travel
                val targetGas = if (gasHeld) 1f else 0f
                val targetBrake = if (brakeHeld) 1f else 0f
                val curThrottle = driverInput.throttle + (targetGas - driverInput.throttle) * (dt * 11f).coerceAtMost(1f)
                val curBrake = driverInput.brake + (targetBrake - driverInput.brake) * (dt * 14f).coerceAtMost(1f)

                // Realistic caster self-centering torque when steering wheel is released
                var curSteer = driverInput.steeringWheelDeg
                if (!isSteeringActive && abs(curSteer) > 0.4f) {
                    val speedFactor = (_uiState.value.hud.speedKmh / 45f).coerceIn(0.45f, 1.5f)
                    curSteer -= curSteer * (dt * 4.8f * speedFactor).coerceAtMost(0.85f)
                    if (abs(curSteer) < 0.8f) curSteer = 0f
                }

                driverInput = driverInput.copy(
                    throttle = curThrottle,
                    brake = curBrake,
                    steeringWheelDeg = curSteer
                )

                val paused = isPausedInternal || _uiState.value.showGarageSheet || _uiState.value.showSettingsSheet
                val (hud, renderSnap) = physics.step(dt, driverInput, paused)

                // Push 60fps snapshot straight to OpenGL renderer
                glRenderer?.snapshot = renderSnap

                // Feed real-time telemetry to audio synthesizer
                audio.setPaused(paused || hud.outcome != RunOutcome.ACTIVE)
                audio.updateTelemetry(
                    rpm = hud.rpm,
                    basePitchHz = _uiState.value.selectedCar.basePitchHz,
                    throttle = curThrottle,
                    isSkidding = hud.isSkidding,
                    hornActive = driverInput.hornPressed,
                    rainActive = _uiState.value.weatherMode == WeatherMode.RAINY_NIGHT,
                    signalActive = hud.leftSignalActive || hud.rightSignalActive,
                    signalPhase = hud.signalBlinkPhase
                )

                _uiState.value = _uiState.value.copy(hud = hud)
                delay(16L)
            }
        }
    }

    fun setSteeringActive(active: Boolean) {
        isSteeringActive = active
    }

    fun addSteeringDelta(deltaDeg: Float) {
        val next = (driverInput.steeringWheelDeg + deltaDeg).coerceIn(-450f, 450f)
        driverInput = driverInput.copy(steeringWheelDeg = next)
    }

    fun setGasPressed(pressed: Boolean) {
        gasHeld = pressed
        _uiState.value = _uiState.value.copy(gasPressed = pressed)
    }

    fun setBrakePressed(pressed: Boolean) {
        brakeHeld = pressed
        _uiState.value = _uiState.value.copy(brakePressed = pressed)
    }

    fun selectGear(gear: Gear) {
        driverInput = driverInput.copy(gear = gear)
    }

    fun toggleLeftSignal() {
        driverInput = driverInput.copy(
            leftSignal = !driverInput.leftSignal,
            rightSignal = false,
            hazardLights = false
        )
        _uiState.value = _uiState.value.copy(hazardOn = false)
    }

    fun toggleRightSignal() {
        driverInput = driverInput.copy(
            rightSignal = !driverInput.rightSignal,
            leftSignal = false,
            hazardLights = false
        )
        _uiState.value = _uiState.value.copy(hazardOn = false)
    }

    fun toggleHazard() {
        val next = !driverInput.hazardLights
        driverInput = driverInput.copy(
            hazardLights = next,
            leftSignal = false,
            rightSignal = false
        )
        _uiState.value = _uiState.value.copy(hazardOn = next)
    }

    fun toggleHeadlights() {
        driverInput = driverInput.copy(headlightsOn = !driverInput.headlightsOn)
    }

    fun toggleWipers() {
        driverInput = driverInput.copy(wipersOn = !driverInput.wipersOn)
    }

    fun setHornPressed(pressed: Boolean) {
        driverInput = driverInput.copy(hornPressed = pressed)
        _uiState.value = _uiState.value.copy(hornPressed = pressed)
    }

    fun toggleCameraMode() {
        val next = if (_uiState.value.cameraMode == CameraMode.COCKPIT) CameraMode.HOOD else CameraMode.COCKPIT
        physics.setCameraMode(next)
        _uiState.value = _uiState.value.copy(cameraMode = next)
        viewModelScope.launch { prefsRepo.setPreferredCamera(next) }
    }

    fun togglePause() {
        isPausedInternal = !isPausedInternal
        _uiState.value = _uiState.value.copy(isPaused = isPausedInternal)
    }

    fun openGarageSheet(open: Boolean) {
        _uiState.value = _uiState.value.copy(showGarageSheet = open)
    }

    fun openSettingsSheet(open: Boolean) {
        _uiState.value = _uiState.value.copy(showSettingsSheet = open)
    }

    fun startMission(mission: MissionType, car: CarSpec = _uiState.value.selectedCar, weather: WeatherMode = mission.defaultWeather) {
        isPausedInternal = false
        gasHeld = false
        brakeHeld = false
        driverInput = DriverInput(
            gear = Gear.DRIVE,
            headlightsOn = weather == WeatherMode.RAINY_NIGHT,
            wipersOn = weather == WeatherMode.RAINY_NIGHT
        )
        physics.reset(
            mission = mission,
            carSpec = car,
            weather = weather,
            cameraMode = _uiState.value.cameraMode,
            steeringSensitivity = _uiState.value.preferences.steeringSensitivity
        )
        _uiState.value = _uiState.value.copy(
            activeMission = mission,
            selectedCar = car,
            weatherMode = weather,
            isPaused = false,
            showGarageSheet = false,
            gasPressed = false,
            brakePressed = false,
            hazardOn = false
        )
        viewModelScope.launch {
            prefsRepo.setPreferredCar(car)
            prefsRepo.setPreferredWeather(weather)
        }
    }

    fun restartCurrentRun() {
        startMission(_uiState.value.activeMission, _uiState.value.selectedCar, _uiState.value.weatherMode)
    }

    fun selectWeatherLive(weather: WeatherMode) {
        physics.setWeather(weather)
        if (weather == WeatherMode.RAINY_NIGHT) {
            driverInput = driverInput.copy(headlightsOn = true, wipersOn = true)
        }
        _uiState.value = _uiState.value.copy(weatherMode = weather)
        viewModelScope.launch { prefsRepo.setPreferredWeather(weather) }
    }

    fun selectCarLive(car: CarSpec) {
        physics.setCarSpec(car)
        _uiState.value = _uiState.value.copy(selectedCar = car)
        viewModelScope.launch { prefsRepo.setPreferredCar(car) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setUseMph(useMph: Boolean) {
        viewModelScope.launch { prefsRepo.setUseMph(useMph) }
    }

    fun setSteeringSensitivity(value: Float) {
        viewModelScope.launch { prefsRepo.setSteeringSensitivity(value) }
    }
}

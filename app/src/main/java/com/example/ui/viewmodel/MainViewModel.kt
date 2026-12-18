package com.example.ui.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.GarageCarEntity
import com.example.data.local.PlayerWalletEntity
import com.example.data.local.RaceScoreEntity
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.UserSettings
import com.example.data.repository.GameRepository
import com.example.data.repository.UpgradeType
import com.example.game.CarSpecs
import com.example.game.ControlMode
import com.example.game.RaceEngine
import com.example.game.RaceInput
import com.example.game.RacePhase
import com.example.game.RaceState
import com.example.game.TrackId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val wallet: PlayerWalletEntity = PlayerWalletEntity(credits = 120),
    val garageCars: List<GarageCarEntity> = emptyList(),
    val topScores: List<RaceScoreEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isReady: Boolean = false,
) {
    val equippedCar: GarageCarEntity?
        get() = garageCars.firstOrNull { it.id == settings.selectedCarId && it.isUnlocked }
            ?: garageCars.firstOrNull { it.isUnlocked }

    val selectedTrack: TrackId
        get() = TrackId.fromId(settings.selectedTrackId)
}

class MainViewModel(
    private val gameRepository: GameRepository,
    private val settingsRepository: SettingsRepository,
    private val raceEngine: RaceEngine = RaceEngine(),
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = combine(
        gameRepository.wallet,
        gameRepository.garageCars,
        gameRepository.topScores,
        settingsRepository.settings,
    ) { wallet, cars, scores, settings ->
        AppUiState(
            wallet = wallet,
            garageCars = cars,
            topScores = scores,
            settings = settings,
            isReady = cars.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(),
    )

    private val _raceState = MutableStateFlow(RaceState())
    val raceState: StateFlow<RaceState> = _raceState.asStateFlow()

    private var raceResultRecorded = false

    init {
        viewModelScope.launch {
            gameRepository.ensureSeeded()
        }
    }

    fun selectTrack(track: TrackId) {
        viewModelScope.launch {
            settingsRepository.setSelectedTrackId(track.id)
        }
    }

    fun selectCar(carId: String) {
        viewModelScope.launch {
            val car = uiState.value.garageCars.firstOrNull { it.id == carId && it.isUnlocked }
            if (car != null) {
                settingsRepository.setSelectedCarId(car.id)
            }
        }
    }

    fun unlockCar(carId: String) {
        viewModelScope.launch {
            if (gameRepository.unlockCar(carId)) {
                settingsRepository.setSelectedCarId(carId)
            }
        }
    }

    fun upgradeCar(carId: String, type: UpgradeType) {
        viewModelScope.launch {
            gameRepository.upgradeCar(carId, type)
        }
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch {
            settingsRepository.setControlMode(mode)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHapticsEnabled(enabled)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(enabled)
        }
    }

    fun startNewRace() {
        val current = uiState.value
        val car = current.equippedCar
        val specs = if (car != null) {
            CarSpecs(
                id = car.id,
                name = car.name,
                primaryColor = Color(car.primaryColorHex),
                accentColor = Color(car.accentColorHex),
                topSpeedKmh = car.effectiveTopSpeedKmh,
                handling = car.effectiveHandling,
                nitroDurationSeconds = car.effectiveNitroSeconds,
                startingShields = car.startingShields,
            )
        } else {
            CarSpecs()
        }
        raceResultRecorded = false
        _raceState.value = raceEngine.newRace(current.selectedTrack, specs)
    }

    fun stepRace(input: RaceInput, dtSeconds: Float) {
        val current = _raceState.value
        if (current.phase != RacePhase.RUNNING) return
        val next = raceEngine.step(current, input, dtSeconds)
        _raceState.value = next

        if (next.phase == RacePhase.FINISHED && !raceResultRecorded) {
            raceResultRecorded = true
            recordFinishedRace(next)
        }
    }

    fun pauseRace() {
        val current = _raceState.value
        if (current.phase == RacePhase.RUNNING) {
            _raceState.value = current.copy(phase = RacePhase.PAUSED, events = emptyList())
        }
    }

    fun resumeRace() {
        val current = _raceState.value
        if (current.phase == RacePhase.PAUSED) {
            _raceState.value = current.copy(phase = RacePhase.RUNNING, events = emptyList())
        }
    }

    fun exitRace() {
        val current = _raceState.value
        if (current.phase == RacePhase.RUNNING || current.phase == RacePhase.PAUSED) {
            if (!raceResultRecorded && current.distanceMeters >= 30f) {
                raceResultRecorded = true
                recordFinishedRace(current)
            }
        }
        _raceState.value = RaceState(phase = RacePhase.READY)
    }

    private fun recordFinishedRace(finished: RaceState) {
        viewModelScope.launch {
            val isNewRecord = gameRepository.recordRaceResult(
                trackId = finished.track.id,
                carId = finished.carSpecs.id,
                carName = finished.carSpecs.name,
                score = finished.score,
                distanceMeters = finished.distanceMeters.toInt(),
                topSpeedKmh = finished.topSpeedReachedKmh,
                nearMisses = finished.nearMisses,
                coinsEarned = finished.coinsCollected,
            )
            if (isNewRecord && _raceState.value.phase == RacePhase.FINISHED) {
                _raceState.value = _raceState.value.copy(isNewRecord = true)
            }
        }
    }

    class Factory(
        private val gameRepository: GameRepository,
        private val settingsRepository: SettingsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(gameRepository, settingsRepository) as T
        }
    }
}

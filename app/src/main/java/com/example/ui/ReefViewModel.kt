package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DifficultyTier
import com.example.data.PlayerProfile
import com.example.data.ReefMapId
import com.example.data.ReefRepository
import com.example.data.ReefUpgradeType
import com.example.data.RunRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class ReefViewModel(
    private val repository: ReefRepository,
    private val currentUserId: String,
    private val displayName: String?
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить профиль"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val runsState: StateFlow<List<RunRecord>> = repository.observeRuns(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing run records", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    init {
        ensureProfile()
    }

    fun ensureProfile() {
        viewModelScope.launch {
            val result = repository.ensureProfileInitialized(currentUserId, displayName)
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Ошибка синхронизации профиля"
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun purchaseUpgrade(upgrade: ReefUpgradeType) {
        val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
        if (_isBusy.value) return
        val level = currentProfile.levelOf(upgrade)
        if (level >= upgrade.maxLevel) {
            _actionMessage.value = "Достигнут максимальный уровень"
            return
        }
        val cost = upgrade.costForNextLevel(level)
        if (currentProfile.pearls < cost) {
            _actionMessage.value = "Недостаточно Жемчуга (нужно $cost 🦪)"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.purchaseUpgrade(currentProfile, upgrade)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "${upgrade.title}: Ур. ${level + 1}!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Не удалось улучшить технологию"
            }
        }
    }

    fun unlockMap(map: ReefMapId) {
        val currentProfile = (profileState.value as? UiState.Success)?.data ?: return
        if (_isBusy.value) return
        if (currentProfile.isMapUnlocked(map)) return
        if (currentProfile.pearls < map.unlockCost) {
            _actionMessage.value = "Нужно ${map.unlockCost} 🦪 для открытия «${map.title}»"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.unlockMap(currentProfile, map)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Открыта новая локация: ${map.title}!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Ошибка открытия карты"
            }
        }
    }

    suspend fun saveRunResult(
        map: ReefMapId,
        difficulty: DifficultyTier,
        waveReached: Int,
        victory: Boolean,
        pearlsEarned: Int,
        monstersKilled: Int,
        score: Int,
        relicCount: Int
    ): Result<Unit> {
        val currentProfile = (profileState.value as? UiState.Success)?.data
            ?: return Result.failure(IllegalStateException("Профиль ещё не загружен"))
        return repository.recordRunResult(
            profile = currentProfile,
            map = map,
            difficulty = difficulty,
            waveReached = waveReached,
            victory = victory,
            pearlsEarned = pearlsEarned,
            monstersKilled = monstersKilled,
            score = score,
            relicCount = relicCount
        )
    }

    private companion object {
        const val TAG = "ReefVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

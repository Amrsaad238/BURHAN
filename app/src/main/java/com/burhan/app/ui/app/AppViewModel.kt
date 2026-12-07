package com.burhan.app.ui.app

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.burhan.app.data.auth.AuthError
import com.burhan.app.data.auth.AuthRepository
import com.burhan.app.data.auth.AuthResult
import com.burhan.app.data.auth.GoogleResult
import com.burhan.app.data.auth.GoogleSignInHelper
import com.burhan.app.data.db.UserEntity
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.di.AppContainer
import com.burhan.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: UserEntity) : SessionState
}

class AppViewModel(private val container: AppContainer) : ViewModel() {
    val sessionState: StateFlow<SessionState> = container.authRepository.currentUser
        .map<UserEntity?, SessionState> { user ->
            if (user == null) SessionState.LoggedOut else SessionState.LoggedIn(user)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    val themeMode: StateFlow<ThemeMode> = container.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    fun settingsFor(userId: String): UserSettingsRepository = container.settingsFor(userId)

    fun logout() {
        viewModelScope.launch { container.authRepository.logout() }
    }
}

data class AuthUiState(val busy: Boolean = false, val error: AuthError? = null)

class AuthViewModel(
    private val repo: AuthRepository,
    private val google: GoogleSignInHelper,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    val googleAvailable: Boolean get() = google.isConfigured

    fun clearError() {
        if (_state.value.error != null) _state.value = AuthUiState(busy = _state.value.busy)
    }

    fun login(email: String, password: String) {
        if (_state.value.busy) return
        _state.value = AuthUiState(busy = true)
        viewModelScope.launch {
            _state.value = when (val result = repo.login(email, password)) {
                is AuthResult.Success -> AuthUiState()
                is AuthResult.Failure -> AuthUiState(error = result.error)
            }
        }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        if (_state.value.busy) return
        _state.value = AuthUiState(busy = true)
        viewModelScope.launch {
            _state.value = when (val result = repo.register(name, email, password, confirm)) {
                is AuthResult.Success -> AuthUiState()
                is AuthResult.Failure -> AuthUiState(error = result.error)
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_state.value.busy) return
        _state.value = AuthUiState(busy = true)
        viewModelScope.launch {
            _state.value = when (val outcome = google.signIn(activity)) {
                is GoogleResult.Success -> when (val result = repo.signInWithGoogle(outcome.info)) {
                    is AuthResult.Success -> AuthUiState()
                    is AuthResult.Failure -> AuthUiState(error = result.error)
                }
                GoogleResult.Cancelled -> AuthUiState()
                GoogleResult.NoAccount -> AuthUiState(error = AuthError.GoogleNoAccount)
                GoogleResult.Failed -> AuthUiState(error = AuthError.GoogleFailed)
            }
        }
    }
}

class BurhanViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AppViewModel::class.java) -> AppViewModel(container) as T
        modelClass.isAssignableFrom(AuthViewModel::class.java) ->
            AuthViewModel(container.authRepository, container.googleSignIn) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}

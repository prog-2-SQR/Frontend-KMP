package ar.edu.um.prog2.quiroga.turnosapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.AuthRepository
import ar.edu.um.prog2.quiroga.turnosapp.domain.model.AuthSession
import kotlinx.coroutines.launch

/** Todo lo que muestra la pantalla de login. La pantalla solo lo dibuja. */
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val session: AuthSession? = null,
) {
    val canSubmit: Boolean get() = username.isNotBlank() && password.isNotEmpty() && !isLoading
}

/**
 * El estado es estado de Compose (mutableStateOf), como en clase: cada vez que se le asigna una copia nueva, la
 * pantalla se vuelve a dibujar. Afuera se puede leer pero no cambiar (private set): la pantalla avisa y el ViewModel
 * decide.
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf(LoginUiState())
        private set

    fun onUsernameChange(value: String) {
        uiState = uiState.copy(username = value, errorMessage = null)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value, errorMessage = null)
    }

    fun onRememberMeChange(value: Boolean) {
        uiState = uiState.copy(rememberMe = value)
    }

    fun login() {
        val state = uiState
        if (!state.canSubmit) return
        uiState = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            authRepository.login(state.username.trim(), state.password, state.rememberMe)
                .onSuccess { session -> uiState = uiState.copy(isLoading = false, session = session) }
                .onFailure { error -> uiState = uiState.copy(isLoading = false, errorMessage = ErrorMessages.of(error)) }
        }
    }
}

/** Mensaje para mostrar cuando algo falla. */
internal object ErrorMessages {

    const val GENERIC = "Ocurrió un error, probá de nuevo"

    fun of(error: Throwable): String = error.message ?: GENERIC
}

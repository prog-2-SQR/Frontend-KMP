package ar.edu.um.prog2.quiroga.turnosapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.AuthRepository
import ar.edu.um.prog2.quiroga.turnosapp.domain.model.Registration
import ar.edu.um.prog2.quiroga.turnosapp.domain.validation.AccountRules
import kotlinx.coroutines.launch

/** Errores por campo del formulario de registro: null = el campo está bien. */
data class RegisterFieldErrors(
    val login: String? = null,
    val password: String? = null,
    val confirmation: String? = null,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
) {
    val hasErrors: Boolean get() = listOfNotNull(login, password, confirmation, email, firstName, lastName).isNotEmpty()
}

data class RegisterUiState(
    val login: String = "",
    val password: String = "",
    val confirmation: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val fieldErrors: RegisterFieldErrors = RegisterFieldErrors(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val registered: Boolean = false,
)

class RegisterViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf(RegisterUiState())
        private set

    // Al escribir en un campo se borra su error: el usuario ve que lo está corrigiendo.
    fun onLoginChange(value: String) {
        uiState = uiState.copy(login = value, fieldErrors = uiState.fieldErrors.copy(login = null), errorMessage = null)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value, fieldErrors = uiState.fieldErrors.copy(password = null), errorMessage = null)
    }

    fun onConfirmationChange(value: String) {
        uiState = uiState.copy(confirmation = value, fieldErrors = uiState.fieldErrors.copy(confirmation = null), errorMessage = null)
    }

    fun onFirstNameChange(value: String) {
        uiState = uiState.copy(firstName = value, fieldErrors = uiState.fieldErrors.copy(firstName = null), errorMessage = null)
    }

    fun onLastNameChange(value: String) {
        uiState = uiState.copy(lastName = value, fieldErrors = uiState.fieldErrors.copy(lastName = null), errorMessage = null)
    }

    fun onEmailChange(value: String) {
        uiState = uiState.copy(email = value, fieldErrors = uiState.fieldErrors.copy(email = null), errorMessage = null)
    }

    fun register() {
        val state = uiState
        if (state.isLoading) return
        val errors = validate(state)
        if (errors.hasErrors) {
            uiState = state.copy(fieldErrors = errors)
            return
        }
        uiState = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            authRepository.register(toRegistration(state))
                .onSuccess { uiState = uiState.copy(isLoading = false, registered = true) }
                .onFailure { error -> uiState = uiState.copy(isLoading = false, errorMessage = ErrorMessages.of(error)) }
        }
    }

    private fun validate(state: RegisterUiState) = RegisterFieldErrors(
        login = AccountRules.loginError(state.login.trim()),
        password = AccountRules.passwordError(state.password),
        confirmation = AccountRules.confirmationError(state.password, state.confirmation),
        email = AccountRules.emailError(state.email.trim()),
        firstName = AccountRules.nameError(state.firstName.trim()),
        lastName = AccountRules.nameError(state.lastName.trim()),
    )

    // Los campos opcionales vacíos no se mandan (null), como espera el backend.
    private fun toRegistration(state: RegisterUiState) = Registration(
        login = state.login.trim(),
        password = state.password,
        firstName = state.firstName.trim().ifEmpty { null },
        lastName = state.lastName.trim().ifEmpty { null },
        email = state.email.trim().ifEmpty { null },
    )
}

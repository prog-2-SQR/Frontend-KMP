package ar.edu.um.prog2.quiroga.turnosapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.AppointmentRepository
import ar.edu.um.prog2.quiroga.turnosapp.domain.model.Reservation
import ar.edu.um.prog2.quiroga.turnosapp.domain.validation.PhoneRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Todo lo que muestra el detalle de una reserva. La pantalla solo lo dibuja. */
data class ReservationDetailUiState(
    val professionalName: String,
    val reservation: Reservation? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val phone: String = "",
    val phoneError: String? = null,
    val isSubmittingPhone: Boolean = false,
    /** El usuario tocó "Cancelar turno": la pantalla pide que lo confirme. */
    val isConfirmingCancel: Boolean = false,
    val isCancelling: Boolean = false,
    val cancelError: String? = null,
) {
    /** La cátedra pidió el teléfono: la pantalla muestra el campo para escribirlo. */
    val asksForPhone: Boolean get() = reservation?.phoneRequested == true
    val canSubmitPhone: Boolean get() = asksForPhone && !isSubmittingPhone && phone.isNotBlank()
    val canCancel: Boolean get() = reservation?.isCancellable == true && !isCancelling
}

/**
 * El estado de una reserva. Mientras está en curso se vuelve a consultar cada pollInterval (Turnos todavía no tiene
 * SSE: recorte aceptado en el plan); cuando termina, deja de consultar. Cuando la cátedra pide el teléfono, lo valida
 * con la misma regla que Turnos y lo manda. Un turno confirmado se puede cancelar, después de confirmarlo.
 */
class ReservationDetailViewModel(
    private val reservationId: String,
    professionalName: String,
    private val repository: AppointmentRepository,
    private val pollIntervalMillis: Long = POLL_INTERVAL_MILLIS,
) : ViewModel() {

    var uiState by mutableStateOf(ReservationDetailUiState(professionalName))
        private set

    // Una sola consulta periódica a la vez: se corta mientras se manda el teléfono y se reinicia después.
    private var followJob: Job? = null

    init {
        follow()
    }

    fun onPhoneChange(value: String) {
        uiState = uiState.copy(phone = value, phoneError = null)
    }

    fun submitPhone() {
        val state = uiState
        if (!state.canSubmitPhone) return
        val error = PhoneRules.phoneError(state.phone)
        if (error != null) {
            uiState = state.copy(phoneError = error)
            return
        }
        followJob?.cancel()
        uiState = state.copy(isSubmittingPhone = true, phoneError = null)
        viewModelScope.launch {
            repository.submitPhone(reservationId, state.phone)
                .onSuccess { reservation -> uiState = uiState.copy(isSubmittingPhone = false, reservation = reservation, phone = "") }
                .onFailure { error -> uiState = uiState.copy(isSubmittingPhone = false, phoneError = ErrorMessages.of(error)) }
            // Después de mandarlo, se sigue consultando hasta el resultado.
            follow()
        }
    }

    fun onCancelRequested() {
        if (uiState.canCancel) uiState = uiState.copy(isConfirmingCancel = true, cancelError = null)
    }

    fun onCancelDismissed() {
        if (!uiState.isCancelling) uiState = uiState.copy(isConfirmingCancel = false)
    }

    // Turnos la cancela primero en la cátedra: si la cátedra no responde, el turno sigue confirmado y se muestra el error.
    fun confirmCancel() {
        val state = uiState
        if (!state.isConfirmingCancel || !state.canCancel) return
        uiState = state.copy(isCancelling = true, cancelError = null)
        viewModelScope.launch {
            repository.cancel(reservationId)
                .onSuccess { reservation ->
                    uiState = uiState.copy(isCancelling = false, isConfirmingCancel = false, reservation = reservation)
                }
                .onFailure { error -> uiState = uiState.copy(isCancelling = false, cancelError = ErrorMessages.of(error)) }
        }
    }

    // Una consulta y, mientras la reserva siga en curso (o no se pudo leer), otra cada pollInterval. Termina sola cuando
    // la reserva llega a un estado final, y se cancela cuando se cierra la pantalla (viewModelScope).
    private fun follow() {
        followJob?.cancel()
        followJob = viewModelScope.launch {
            while (true) {
                refresh()
                if (uiState.reservation?.isPending == false) return@launch
                delay(pollIntervalMillis)
            }
        }
    }

    private suspend fun refresh() {
        repository.reservation(reservationId)
            .onSuccess { reservation -> uiState = uiState.copy(isLoading = false, errorMessage = null, reservation = reservation) }
            .onFailure { error -> uiState = uiState.copy(isLoading = false, errorMessage = ErrorMessages.of(error)) }
    }

    companion object {
        const val POLL_INTERVAL_MILLIS = 3_000L
    }
}

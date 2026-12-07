package ar.edu.um.prog2.quiroga.turnosapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.AuthRepository
import ar.edu.um.prog2.quiroga.turnosapp.domain.model.AuthSession

/**
 * La sesión de toda la app: sin sesión se ve el login; con sesión, las pestañas. Arranca con la que quedó guardada con
 * "Recordarme", si sigue vigente. Como ViewModel, sobrevive a la rotación de pantalla.
 *
 * La sesión es estado de Compose (mutableStateOf): cuando cambia, App se vuelve a dibujar sola. Solo este ViewModel la
 * cambia (private set); App la lee.
 */
class SessionViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var session by mutableStateOf(authRepository.savedSession())
        private set

    fun onLoggedIn(session: AuthSession) {
        this.session = session
    }

    fun logout() {
        authRepository.logout()
        session = null
    }
}

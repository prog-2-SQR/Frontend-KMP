package ar.edu.um.prog2.quiroga.turnosapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import ar.edu.um.prog2.quiroga.turnosapp.data.local.SettingsSessionStore
import ar.edu.um.prog2.quiroga.turnosapp.data.remote.ApiConfig
import ar.edu.um.prog2.quiroga.turnosapp.data.remote.AppointmentApi
import ar.edu.um.prog2.quiroga.turnosapp.data.remote.AuthApi
import ar.edu.um.prog2.quiroga.turnosapp.data.remote.CatalogApi
import ar.edu.um.prog2.quiroga.turnosapp.data.remote.HttpClientFactory
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.KtorAppointmentRepository
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.KtorAuthRepository
import ar.edu.um.prog2.quiroga.turnosapp.data.repository.KtorProfessionalRepository
import ar.edu.um.prog2.quiroga.turnosapp.ui.screens.AuthScreen
import ar.edu.um.prog2.quiroga.turnosapp.ui.screens.MainScreen
import ar.edu.um.prog2.quiroga.turnosapp.ui.theme.AppTheme
import ar.edu.um.prog2.quiroga.turnosapp.viewmodel.SessionViewModel

/** Raíz de la app, compartida por todas las plataformas: MainActivity llama a App().Content(). */
class App {

    @Composable
    fun Content() {
        // rememberSaveable: el modo oscuro sobrevive a la rotación (remember solo, se perdía). Arranca como el del sistema.
        val systemDarkTheme = isSystemInDarkTheme()
        var darkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
        // Sin sesión se ven login y registro; con sesión, la app. La sesión la maneja SessionViewModel, arriba de todas
        // las pantallas: arranca con la guardada por "Recordarme" y vuelve a null al cerrar sesión.
        val authRepository = remember { KtorAuthRepository(AuthApi(HttpClientFactory.create()), SettingsSessionStore()) }
        val sessionViewModel = viewModel { SessionViewModel(authRepository) }
        val appTheme = remember { AppTheme() }
        val authScreen = remember { AuthScreen() }
        val mainScreen = remember { MainScreen() }

        appTheme.Content(darkTheme = darkTheme) {
            Surface(modifier = Modifier.fillMaxSize()) {
                val session = sessionViewModel.session
                if (session == null) {
                    authScreen.Content(authRepository = authRepository, onLoggedIn = sessionViewModel::onLoggedIn)
                } else {
                    // El catálogo y Turnos reciben el token de esta sesión; si la sesión cambia, se arman otros repositorios.
                    val professionalRepository = remember(session) {
                        KtorProfessionalRepository(CatalogApi(HttpClientFactory.create(ApiConfig.CATALOGO_BASE_URL)), session.token)
                    }
                    val appointmentRepository = remember(session) {
                        KtorAppointmentRepository(AppointmentApi(HttpClientFactory.create(ApiConfig.TURNOS_BASE_URL)), session.token)
                    }
                    mainScreen.Content(
                        darkTheme = darkTheme,
                        onDarkThemeChange = { darkTheme = it },
                        login = session.login,
                        onLogout = sessionViewModel::logout,
                        professionalRepository = professionalRepository,
                        appointmentRepository = appointmentRepository,
                    )
                }
            }
        }
    }
}

/** Vista previa para el panel Preview de Android Studio. No forma parte de la app. */
@Preview
@Composable
fun AppPreview() {
    App().Content()
}

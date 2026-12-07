package ar.edu.um.prog2.quiroga.turnosapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Tema de la app: aplica la paleta clara u oscura a todo lo que se dibuje dentro de content. */
class AppTheme {

    @Composable
    fun Content(
        darkTheme: Boolean = isSystemInDarkTheme(),
        content: @Composable () -> Unit,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) AppColors.Dark else AppColors.Light,
            content = content,
        )
    }
}

package com.example.controlaforo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaClaro = lightColorScheme(
    primary = Tinta,
    onPrimary = Color.White,
    secondary = GrisTexto,
    tertiary = GrisTexto,
    background = Color.White,
    onBackground = Tinta,
    surface = Color.White,
    onSurface = Tinta,
    surfaceVariant = GrisTarjeta,
    onSurfaceVariant = GrisTexto,
    outline = GrisBorde,
    outlineVariant = GrisBorde,
    error = SemaforoRojo
)

private val EsquemaOscuro = darkColorScheme(
    primary = TintaClara,
    onPrimary = Tinta,
    secondary = TextoOscuro,
    tertiary = TextoOscuro,
    background = FondoOscuro,
    onBackground = TintaClara,
    surface = FondoOscuro,
    onSurface = TintaClara,
    surfaceVariant = TarjetaOscura,
    onSurfaceVariant = TextoOscuro,
    outline = BordeOscuro,
    outlineVariant = BordeOscuro,
    error = SemaforoRojo
)

@Composable
fun ControlAforoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Perfil de color elegido en la pantalla Apariencia
    perfil: PerfilTema = PerfilTema.SISTEMA,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        EsquemaOscuro.copy(
            primary = perfil.primarioOscuro,
            secondary = perfil.secundarioOscuro,
            tertiary = perfil.terciarioOscuro
        )
    } else {
        EsquemaClaro.copy(
            primary = perfil.primarioClaro,
            secondary = perfil.secundarioClaro,
            tertiary = perfil.terciarioClaro
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

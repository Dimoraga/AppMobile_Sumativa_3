package com.example.pizzeriailnono.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Un único esquema claro: el fondo es azul claro aunque el teléfono use modo oscuro.
// No se usa el color dinámico de Android 12+, porque reemplazaría esta paleta por la del fondo de pantalla.
internal val EsquemaPizzeria = lightColorScheme(
    primary = NaranjaPizza,
    onPrimary = Blanco,
    primaryContainer = NaranjaSuave,
    onPrimaryContainer = NaranjaOscuro,
    secondary = AzulIntenso,
    onSecondary = Blanco,
    secondaryContainer = AzulTrazo,
    onSecondaryContainer = AzulNoche,
    tertiary = Morado,
    onTertiary = Blanco,
    tertiaryContainer = MoradoSuave,
    onTertiaryContainer = MoradoOscuro,
    error = RojoError,
    onError = Blanco,
    errorContainer = RojoSuave,
    onErrorContainer = RojoOscuro,
    background = AzulClaro,
    onBackground = AzulNoche,
    surface = AzulClaro,
    onSurface = AzulNoche,
    surfaceVariant = AzulSuave,
    onSurfaceVariant = AzulGrisOscuro,
    surfaceContainerLowest = Blanco,
    surfaceContainerLow = Blanco,
    surfaceContainer = Blanco,
    surfaceContainerHigh = Blanco,
    surfaceContainerHighest = Blanco,
    outline = AzulBorde,
    outlineVariant = AzulBordeSuave
)

@Composable
fun PizzeriaIlNonoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaPizzeria,
        typography = Typography,
        content = content
    )
}

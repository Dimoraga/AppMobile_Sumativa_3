package com.example.pizzeriailnono

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.pizzeriailnono.ui.theme.EsquemaPizzeria
import org.junit.Assert.assertTrue
import org.junit.Test

// Comprueba que la paleta sea legible según las pautas de accesibilidad WCAG
class ContrasteTest {
    private val c = EsquemaPizzeria

    private fun contraste(a: Color, b: Color): Float {
        val (claro, oscuro) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (claro + 0.05f) / (oscuro + 0.05f)
    }

    private fun exigir(minimo: Float, nombre: String, frente: Color, fondo: Color) {
        val valor = contraste(frente, fondo)
        assertTrue("$nombre: contraste $valor, se requiere $minimo", valor >= minimo)
    }

    @Test fun textoLegible() {
        // Sobre el fondo azul claro y sobre las tarjetas blancas
        for ((nombreFondo, fondo) in listOf("fondo" to c.background, "tarjeta" to c.surfaceContainerHighest)) {
            exigir(4.5f, "texto en $nombreFondo", c.onBackground, fondo)
            exigir(4.5f, "texto secundario en $nombreFondo", c.onSurfaceVariant, fondo)
            exigir(4.5f, "naranjo en $nombreFondo", c.primary, fondo)
            exigir(4.5f, "azul en $nombreFondo", c.secondary, fondo)
            exigir(4.5f, "morado en $nombreFondo", c.tertiary, fondo)
            exigir(4.5f, "error en $nombreFondo", c.error, fondo)
        }
        exigir(4.5f, "texto de botones", c.onPrimary, c.primary)
        exigir(4.5f, "texto de la barra superior", c.onSecondary, c.secondary)
    }

    @Test fun bordesVisibles() {
        exigir(3f, "borde de campos de texto", c.outline, c.background)
        exigir(3f, "borde de botones secundarios", c.outlineVariant, c.background)
    }
}

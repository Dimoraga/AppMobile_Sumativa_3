package com.example.pizzeriailnono

import android.graphics.Bitmap
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

class TmpCapturasTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private fun foto(nombre: String, texto: String) {
        rule.onNodeWithText(texto).assertIsDisplayed()
        rule.waitForIdle()
        val vista = (rule.onNodeWithText(texto).fetchSemanticsNode().root as ViewRootForTest).view
        val imagen = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { vista.draw(android.graphics.Canvas(imagen)) }
        val dir = File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")!!)
        File(dir, "$nombre.png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun esperar(texto: String) {
        rule.waitUntil(20_000) { rule.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    @Test
    fun capturar() {
        PizzeriaViewModel.duracionCargaMs = 8_000
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                foto("1_inicio", "Cargando datos…")
                esperar("Ver menú")
                val casos = listOf(
                    "Productos" to "Cargando productos…",
                    "Clientes" to "Generando resumen de clientes…",
                    "Pedidos" to "Generando resumen de pedidos…"
                )
                casos.forEachIndexed { i, (opcion, mensaje) ->
                    rule.onNodeWithContentDescription("Abrir menú").performClick()
                    rule.onNodeWithText(opcion).performClick()
                    foto("${i + 2}_$opcion", mensaje)
                    rule.onNodeWithContentDescription("Volver atrás").performClick()
                    esperar("Ver menú")
                }
            }
        } finally {
            PizzeriaViewModel.duracionCargaMs = DURACION_CARGA_MS
        }
    }
}

package com.example.pizzeriailnono

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Lógica pura de los Intents implícitos y del detector de Wi-Fi (sin Android)
class IntentsExternosTest {
    private val pizza = Pizza("Margarita", 10000, mapOf("Masa" to 1))
    private val repartidor = Repartidor("Pablo Soto", listOf("Macul"))
    private val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (912) 345-678", "camila@correo.cl")

    private fun pedido() = Pedido(cliente, listOf(ItemPedido(pizza, 2)), repartidor, fecha = LocalDate.of(2026, 12, 15))

    @Test fun numeroMarcableDejaSoloDigitosYMas() {
        assertEquals("+56912345678", IntentsExternos.numeroMarcable("+56 (912) 345-678"))
    }

    @Test fun consultaMapaCodificaEspaciosYTildes() {
        assertEquals("Av.%20Providencia%201234", IntentsExternos.consultaMapa(" Av. Providencia 1234 "))
        assertEquals("Mar%C3%ADa%20%23%205", IntentsExternos.consultaMapa("María # 5"))
    }

    @Test fun exportacionListaCadaPedido() {
        val p = pedido()
        val texto = IntentsExternos.textoExportacion(listOf(p))
        val lineas = texto.lines()
        assertEquals("Pedidos del día - Pizzería Il Nono (1)", lineas[0])
        assertTrue(lineas[1].startsWith("#${p.numero} · Camila Rojas · 2 x Margarita · Total ${p.total.comoMonto()}"))
        assertTrue(lineas[1].endsWith("En preparación · Repartidor: Pablo Soto"))
    }

    @Test fun exportacionSinPedidos() {
        assertEquals("Pedidos del día - Pizzería Il Nono (0)", IntentsExternos.textoExportacion(emptyList()))
    }

    @Test fun detectorAvisaSoloAlConectarseAWifi() {
        val detector = DetectorTransicionWifi()
        assertFalse(detector.alCambiar(false))
        assertTrue(detector.alCambiar(true))     // sin Wi-Fi -> con Wi-Fi
        assertFalse(detector.alCambiar(true))    // sigue conectado: no repite el aviso
        assertFalse(detector.alCambiar(false))
        assertTrue(detector.alCambiar(true))     // se reconectó
    }

    @Test fun detectorNoAvisaSiYaHabiaWifiAlRegistrarse() {
        assertFalse(DetectorTransicionWifi(conectado = true).alCambiar(true))
    }
}

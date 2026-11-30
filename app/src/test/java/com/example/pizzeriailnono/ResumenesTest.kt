package com.example.pizzeriailnono

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ResumenesTest {
    private val pizza = Pizza("Margarita", 10000, mapOf("Masa" to 1))
    private val repartidor = Repartidor("Pablo", listOf("Macul"))
    private val camila = Cliente("Camila Rojas", "Av. 1", "912345678", "camila@correo.cl")
    private val luis = Cliente("Luis", "Av. 2", "987654321", "luis@correo.cl")
    private val sinPedidos = Cliente("Ana", "Av. 3", "911111111", "ana@correo.cl")

    private fun pedido(cliente: Cliente, cantidad: Int) =
        Pedido(cliente, listOf(ItemPedido(pizza, cantidad)), repartidor, fecha = LocalDate.of(2026, 12, 15))

    @Test fun totalesDelDia() {
        val enCamino = pedido(camila, 5).apply { avanzarEstado(); avanzarEstado() }
        val totales = calcularTotales(listOf(enCamino, pedido(luis, 1)))
        assertEquals(60000, totales.subtotal)
        assertEquals(5000, totales.descuentos)
        assertEquals(55000, totales.neto)
        assertEquals(10450, totales.iva)
        assertEquals(65450, totales.total)
        assertEquals(1, totales.completados)
        assertEquals(1, totales.pendientes)
    }

    @Test fun totalesSinPedidos() {
        assertEquals(TotalesDelDia(0, 0, 0, 0, 0, 0, 0), calcularTotales(emptyList()))
    }

    @Test fun resumenPorCliente() {
        val resumen = resumirClientes(
            listOf(camila, luis, sinPedidos),
            listOf(pedido(camila, 1), pedido(luis, 2), pedido(camila, 1))
        )
        assertEquals(listOf(camila, luis, sinPedidos), resumen.map { it.cliente })
        assertEquals(listOf(2, 1, 0), resumen.map { it.pedidos })
        assertEquals(listOf(23800, 23800, 0), resumen.map { it.total })
    }

    // Las listas usan estos valores como claves: si se repitieran, la app se cerraría
    @Test fun clavesDeLasListas() {
        assertNotEquals(pedido(camila, 1).numero, pedido(camila, 1).numero)
        assertEquals(camila.identificador, Cliente(" camila ROJAS ", "x", "x", "CAMILA@correo.cl").identificador)
        assertNotEquals(camila.identificador, luis.identificador)
    }
}

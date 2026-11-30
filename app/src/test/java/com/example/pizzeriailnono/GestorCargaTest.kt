package com.example.pizzeriailnono

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Estados del progreso. Cada carga termina cuando la prueba lo indica, sin depender del reloj
class GestorCargaTest {
    private val cargas = mutableListOf<CompletableDeferred<Unit>>()
    private val gestor = GestorCarga(CoroutineScope(Dispatchers.Unconfined)) {
        CompletableDeferred<Unit>().also { cargas += it }.await()
    }

    private fun terminar(numero: Int) {
        cargas[numero].complete(Unit)
    }

    @Test fun sinCargaAlComenzar() {
        assertNull(gestor.actual)
    }

    @Test fun muestraLaCargaHastaQueTermina() {
        gestor.iniciar(Carga.RESUMEN_CLIENTES)
        assertEquals(Carga.RESUMEN_CLIENTES, gestor.actual)
        terminar(0)
        assertNull(gestor.actual)
    }

    @Test fun cancelarOcultaDeInmediato() {
        gestor.iniciar(Carga.PRODUCTOS)
        gestor.cancelar()
        assertNull(gestor.actual)
        terminar(0)
        assertNull(gestor.actual)
    }

    // La carga descartada no puede ocultar a la que la reemplazó
    @Test fun unaCargaAnteriorNoOcultaLaNueva() {
        gestor.iniciar(Carga.RESUMEN_CLIENTES)
        gestor.iniciar(Carga.RESUMEN_PEDIDOS)
        terminar(0)
        assertEquals(Carga.RESUMEN_PEDIDOS, gestor.actual)
        terminar(1)
        assertNull(gestor.actual)
    }

    @Test fun cancelarYVolverAEntrarEmpiezaDeNuevo() {
        gestor.iniciar(Carga.PRODUCTOS)
        gestor.cancelar()
        gestor.iniciar(Carga.PRODUCTOS)
        terminar(0)
        assertEquals(Carga.PRODUCTOS, gestor.actual)
        terminar(1)
        assertNull(gestor.actual)
    }
}

package com.example.pizzeriailnono

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Procesos que muestran el notificador de progreso: qué se está haciendo, con su detalle e ícono.
// 'esResumen' decide el indicador: lineal para generar resúmenes y circular para cargar datos.
enum class Carga(
    @StringRes val mensaje: Int,
    @StringRes val detalle: Int,
    @DrawableRes val icono: Int,
    val seccion: Pantalla,
    val esResumen: Boolean
) {
    INICIO(R.string.carga_inicio, R.string.carga_inicio_detalle, R.drawable.ic_productos, Pantalla.BIENVENIDA, false),
    PRODUCTOS(R.string.carga_productos, R.string.carga_productos_detalle, R.drawable.ic_productos, Pantalla.PRODUCTOS, false),
    RESUMEN_CLIENTES(R.string.carga_clientes, R.string.carga_clientes_detalle, R.drawable.ic_clientes, Pantalla.CLIENTES, true),
    RESUMEN_PEDIDOS(R.string.carga_pedidos, R.string.carga_pedidos_detalle, R.drawable.ic_pedidos, Pantalla.PEDIDOS, true)
}

// Única fuente de verdad del progreso. Solo puede haber una carga a la vez y solo ella puede ocultar el notificador.
// 'esperar' es el trabajo de la carga; se recibe desde fuera para poder probar esta clase sin tiempos reales.
class GestorCarga(
    private val alcance: CoroutineScope,
    private val esperar: suspend (Carga) -> Unit
) {
    // null cuando no hay nada cargando
    var actual by mutableStateOf<Carga?>(null)
        private set

    private var tarea: Job? = null

    // Inicia una carga y descarta la anterior, para que no oculte antes de tiempo a la nueva
    fun iniciar(carga: Carga) {
        tarea?.cancel()
        actual = carga
        tarea = alcance.launch {
            esperar(carga)
            actual = null
        }
    }

    fun cancelar() {
        tarea?.cancel()
        actual = null
    }
}

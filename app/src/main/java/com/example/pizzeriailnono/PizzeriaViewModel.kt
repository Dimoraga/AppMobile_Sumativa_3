package com.example.pizzeriailnono

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import kotlinx.coroutines.delay

enum class Pantalla { BIENVENIDA, DATOS, MENU, RESUMEN, CONFIRMADO, PEDIDOS, CLIENTES, PRODUCTOS }

// Los datos están en memoria y cargan al instante: esta espera simulada permite ver el indicador.
// Dura lo justo para que se vea el indicador sin hacer esperar al usuario.
// Al conectar una base de datos o un servicio web, se reemplaza por la carga real.
const val DURACION_CARGA_MS = 1000L

// Estado y reglas de la app. Reutiliza el mismo dominio que la versión de consola (Pizzeria).
class PizzeriaViewModel : ViewModel() {

    companion object {
        // Las pruebas la alargan para alcanzar a ver el indicador en emuladores lentos
        @VisibleForTesting
        var duracionCargaMs = DURACION_CARGA_MS
    }

    private val productos = DatosPizzeria.crearProductos()
    val menu: List<Pizza> = productos.todos.filterIsInstance<Pizza>()
    private val repartidores = DatosPizzeria.crearRepartidores()
    val inventario = DatosPizzeria.crearInventario()
    private val clientes = Registro<Cliente>(actualizarDuplicados = true)

    val comunas: List<String> = repartidores.flatMap { it.comunas }.sorted()
    // Compartidos con la otra actividad, el servicio y el Content Provider
    val pedidosDelDia: MutableList<Pedido> = AlmacenPedidos.pedidos

    var pantalla by mutableStateOf(Pantalla.BIENVENIDA)
        private set

    // Sube cada vez que cambia algo que Compose no observa solo (estado de un pedido, inventario)
    private var cambiosLocales by mutableIntStateOf(0)
    val cambios: Int get() = cambiosLocales + AlmacenPedidos.version   // también cambia al avanzar un pedido desde otra actividad

    // --- Formulario del cliente ---
    var nombre by mutableStateOf("")
    var direccion by mutableStateOf("")
    var telefono by mutableStateOf("")
    var correo by mutableStateOf("")
    var comuna by mutableStateOf<String?>(null)
    var notas by mutableStateOf("")
    var quiereNotificaciones by mutableStateOf(false)
    var errorDatos by mutableStateOf<String?>(null)
        private set

    // --- Pedido en armado ---
    private val cantidades = mutableStateMapOf<Pizza, Int>()
    var errorMenu by mutableStateOf<String?>(null)
        private set
    private var cliente: Cliente? = null
    private var repartidor: Repartidor? = null

    var ultimoPedido by mutableStateOf<Pedido?>(null)
        private set
    var mensajeNotificacion by mutableStateOf<String?>(null)
        private set

    val hayStock: Boolean get() = cambios >= 0 && inventario.hayStockParaAlguna(menu)

    // --- Progreso: null cuando no hay nada cargando ---
    private val progreso = GestorCarga(viewModelScope) { delay(duracionCargaMs) }
    val carga: Carga? get() = progreso.actual

    // El inicio aparece escalonado solo la primera vez (tampoco se repite al rotar).
    // No es un estado observable a propósito: cambiarlo no debe redibujar nada
    var inicioPresentado = false
        private set

    fun marcarInicioPresentado() {
        inicioPresentado = true
    }

    init {
        progreso.iniciar(Carga.INICIO)   // carga inicial; al estar en el ViewModel no se repite al rotar
    }

    // ---------- Navegación ----------
    // Todo cambio de pantalla pasa por aquí, así la pantalla y el progreso nunca quedan desincronizados
    fun irA(destino: Pantalla) {
        pantalla = destino
        when (destino) {
            Pantalla.CLIENTES -> progreso.iniciar(Carga.RESUMEN_CLIENTES)
            Pantalla.PRODUCTOS -> progreso.iniciar(Carga.PRODUCTOS)
            Pantalla.PEDIDOS -> progreso.iniciar(Carga.RESUMEN_PEDIDOS)
            else -> progreso.cancelar()
        }
    }

    fun iniciarPedido() {
        errorDatos = null
        irA(Pantalla.DATOS)
    }

    fun volver() {
        irA(
            when (pantalla) {
                Pantalla.MENU -> Pantalla.DATOS
                Pantalla.RESUMEN -> Pantalla.MENU
                else -> Pantalla.BIENVENIDA
            }
        )
    }

    // ---------- Paso 1: datos del cliente ----------
    fun continuarDatos() {
        val telefonoValido = Cliente.validarTelefono(telefono)
        val correoValido = Cliente.validarCorreo(correo)
        val comunaElegida = comuna
        errorDatos = when {
            nombre.isBlank() -> "Ingresa tu nombre."
            direccion.isBlank() -> "Ingresa tu dirección."
            telefonoValido == null -> "Teléfono inválido. Debe tener 9 dígitos, por ejemplo: 912345678."
            correoValido == null -> "Correo inválido. Ejemplo: nombre@dominio.com."
            comunaElegida == null -> "Elige tu comuna de reparto."
            else -> null
        }
        if (errorDatos != null) return

        cliente = Cliente(nombre.trim(), direccion.trim(), telefonoValido!!, correoValido!!)
        repartidor = repartidores.first { it.atiende(comunaElegida!!) }
        errorMenu = null
        irA(Pantalla.MENU)
    }

    val nombreRepartidor: String? get() = repartidor?.nombre

    // ---------- Paso 2: elegir pizzas ----------
    fun cantidadDe(pizza: Pizza): Int = cantidades[pizza] ?: 0

    private fun items(): List<ItemPedido> =
        cantidades.filterValues { it > 0 }.map { (pizza, cantidad) -> ItemPedido(pizza, cantidad) }

    val totalPizzas: Int get() = cantidades.values.sum()

    // Cuántas unidades más de esta pizza permite el stock, considerando lo ya elegido
    fun disponibles(pizza: Pizza): Int = cambios.let { inventario.unidadesPosibles(pizza, items()) }

    fun puedeAgregar(pizza: Pizza): Boolean =
        cantidadDe(pizza) < Pedido.RANGO_CANTIDAD.last && disponibles(pizza) > 0

    fun agregar(pizza: Pizza) {
        if (!puedeAgregar(pizza)) return
        cantidades[pizza] = cantidadDe(pizza) + 1
        errorMenu = null
    }

    fun quitar(pizza: Pizza) {
        val nueva = cantidadDe(pizza) - 1
        if (nueva <= 0) cantidades.remove(pizza) else cantidades[pizza] = nueva
    }

    fun mensajeDescuento(): String {
        val minimo = Pedido.MAX_PIZZAS_SIN_DESCUENTO + 1
        val total = totalPizzas
        return when {
            total == 0 -> "Promoción: lleva $minimo o más pizzas y obtén ${Pedido.PORCENTAJE_DESCUENTO}% de descuento."
            total < minimo -> "Llevas $total pizza(s). Agrega ${minimo - total} más y obtienes ${Pedido.PORCENTAJE_DESCUENTO}% de descuento."
            else -> "¡Ya tienes el ${Pedido.PORCENTAJE_DESCUENTO}% de descuento por llevar $total pizzas!"
        }
    }

    fun irAResumen() {
        if (items().isEmpty()) {
            errorMenu = "Elige al menos una pizza para continuar."
            return
        }
        errorMenu = null
        irA(Pantalla.RESUMEN)
    }

    // ---------- Paso 3: revisar y confirmar ----------
    // Pedido aún no confirmado: no toca el inventario
    fun pedidoBorrador(): Pedido? {
        val datos = cliente ?: return null
        val entrega = repartidor ?: return null
        val itemsActuales = items()
        if (itemsActuales.isEmpty()) return null
        return Pedido(
            datos, itemsActuales, entrega,
            notas.trim().ifEmpty { null },
            if (quiereNotificaciones) datos.correo else null
        )
    }

    fun confirmar() {
        val pedido = pedidoBorrador() ?: return
        try {
            inventario.descontar(pedido.items)
        } catch (e: IllegalStateException) {
            errorMenu = "No se pudo reservar el pedido: ${e.message}"
            irA(Pantalla.MENU)
            return
        } catch (e: IllegalArgumentException) {
            errorMenu = "No se pudo reservar el pedido: ${e.message}"
            irA(Pantalla.MENU)
            return
        }
        clientes.registrar(pedido.cliente)
        pedidosDelDia.add(pedido)
        ultimoPedido = pedido
        mensajeNotificacion = pedido.correoNotificaciones?.let {
            "[Notificación enviada a $it] Recibimos tu pedido de ${pedido.detallePizzas}. Total: ${pedido.total.comoMonto()}."
        }
        limpiarBorrador()
        cambiosLocales++
        irA(Pantalla.CONFIRMADO)
    }

    fun cancelarPedido() {
        limpiarBorrador()
        irA(Pantalla.BIENVENIDA)
    }

    private fun limpiarBorrador() {
        cantidades.clear()
        nombre = ""; direccion = ""; telefono = ""; correo = ""; notas = ""
        comuna = null
        quiereNotificaciones = false
        cliente = null
        repartidor = null
        errorDatos = null
        errorMenu = null
    }

    // ---------- Clientes y productos ----------
    // derivedStateOf: se recalcula solo cuando cambian los pedidos o 'cambios', no en cada redibujado
    val resumenClientes: List<ResumenCliente> by derivedStateOf {
        cambios.let { resumirClientes(clientes.todos, pedidosDelDia) }   // 'clientes' no es observable
    }

    // Unidades que permite el stock actual, sin contar un pedido aún no confirmado
    fun unidadesEnStock(pizza: Pizza): Int = cambios.let { inventario.unidadesPosibles(pizza) }

    // ---------- Pedidos del día ----------
    val totalesDelDia: TotalesDelDia by derivedStateOf { cambios.let { calcularTotales(pedidosDelDia) } }

    // Leer 'cambios' hace que la tarjeta se vuelva a dibujar cuando el estado del pedido avanza
    fun estadoDe(pedido: Pedido): EstadoPedido = cambios.let { pedido.estado }

    fun avanzarEstado(pedido: Pedido, contexto: Context) {
        if (pedido.estado.siguiente() == null) return
        AlmacenPedidos.avanzar(contexto, pedido)   // cambia el estado y avisa al cliente con el servicio
        mensajeNotificacion = pedido.correoNotificaciones?.let {
            "[Notificación enviada a $it] Tu pedido ahora está: ${pedido.estado.texto}."
        }
    }
}

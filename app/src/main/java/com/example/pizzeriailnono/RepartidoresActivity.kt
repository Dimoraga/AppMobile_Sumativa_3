package com.example.pizzeriailnono

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriailnono.ui.theme.PizzeriaIlNonoTheme

// Segunda actividad: seguimiento de los repartidores y de los pedidos que lleva cada uno.
// Se abre con un Intent explícito desde el menú de MainActivity, o desde el aviso de "pedido en camino",
// que además indica (extra EXTRA_PEDIDO) qué pedido destacar.
class RepartidoresActivity : ComponentActivity() {

    // Número del pedido a destacar; SIN_PEDIDO si se abrió desde el menú
    private var pedidoDestacado by mutableIntStateOf(SIN_PEDIDO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pedidoDestacado = intent.getIntExtra(EXTRA_PEDIDO, SIN_PEDIDO)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            PizzeriaIlNonoTheme {
                RepartidoresScreen(pedidoDestacado, onVolver = ::finish)
            }
        }
    }

    // launchMode singleTop: si ya está abierta, un nuevo aviso llega aquí en vez de crear otra pantalla
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pedidoDestacado = intent.getIntExtra(EXTRA_PEDIDO, SIN_PEDIDO)
    }

    companion object {
        const val EXTRA_PEDIDO = "com.example.pizzeriailnono.extra.PEDIDO"
        const val SIN_PEDIDO = -1

        // Intent explícito: nombra la clase de destino, por eso solo lo atiende esta actividad
        fun intent(contexto: Context, numeroPedido: Int? = null): Intent =
            Intent(contexto, RepartidoresActivity::class.java).apply {
                numeroPedido?.let { putExtra(EXTRA_PEDIDO, it) }
            }
    }
}

// Devuelve la acción de avanzar un pedido. La primera vez pide el permiso de notificaciones (Android 13+),
// para que el aviso al cliente pueda mostrarse; el pedido avanza igual si el permiso se rechaza.
@Composable
fun rememberAvanzador(avanzar: (Pedido, Context) -> Unit): (Pedido) -> Unit {
    val contexto = LocalContext.current
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return { pedido ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notificaciones.permisoConcedido(contexto)) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        avanzar(pedido, contexto)
    }
}

// Las tarjetas se acomodan solas: una columna en un teléfono vertical y varias en horizontal o en tablet
private val ANCHO_MINIMO_TARJETA = 280.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepartidoresScreen(pedidoDestacado: Int, onVolver: () -> Unit) {
    val contexto = LocalContext.current
    val repartidores = remember { DatosPizzeria.crearRepartidores() }
    val avanzar = rememberAvanzador { pedido, ctx -> AlmacenPedidos.avanzar(ctx, pedido) }
    val estadoGrilla = rememberLazyGridState()

    // Al llegar desde un aviso, baja hasta el repartidor que lleva ese pedido
    LaunchedEffect(pedidoDestacado) {
        val indice = repartidores.indexOfFirst { r ->
            AlmacenPedidos.pedidos.any { it.numero == pedidoDestacado && it.repartidor == r }
        }
        if (indice >= 0) estadoGrilla.animateScrollToItem(indice)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.repartidores_titulo), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    titleContentColor = MaterialTheme.colorScheme.onSecondary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSecondary,
                    actionIconContentColor = MaterialTheme.colorScheme.onSecondary
                ),
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.volver_atras))
                    }
                },
                actions = {
                    // Intent implícito (ACTION_SEND): comparte la lista con la app que elija el usuario
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.5f)
                        ),
                        enabled = AlmacenPedidos.pedidos.isNotEmpty(),
                        onClick = { IntentsExternos.iniciar(contexto, IntentsExternos.exportar(AlmacenPedidos.pedidos.toList())) }
                    ) { Text(stringResource(R.string.accion_exportar)) }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(ANCHO_MINIMO_TARJETA),
            state = estadoGrilla,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (AlmacenPedidos.pedidos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.repartidores_sin_pedidos)) }
            }
            items(repartidores, key = { it.nombre }) { repartidor ->
                val pedidos = AlmacenPedidos.pedidos.filter { it.repartidor == repartidor }
                val destacada = pedidos.any { it.numero == pedidoDestacado }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (destacada) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(repartidor.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Comunas: ${repartidor.comunas.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Pedidos asignados: ${pedidos.size}", fontWeight = FontWeight.Bold)
                        pedidos.forEach { pedido ->
                            val estado = AlmacenPedidos.estadoDe(pedido)
                            Text(
                                "#${pedido.numero} · ${pedido.cliente.nombre} · ${pedido.cliente.direccion}",
                                fontWeight = if (pedido.numero == pedidoDestacado) FontWeight.Bold else null
                            )
                            Text("Estado: ${estado.texto}", style = MaterialTheme.typography.bodySmall)
                            estado.siguiente()?.let { siguiente ->
                                Button(onClick = { avanzar(pedido) }) { Text("Avanzar a '${siguiente.texto}'") }
                            }
                            AccionesContacto(pedido)
                        }
                    }
                }
            }
        }
    }
}

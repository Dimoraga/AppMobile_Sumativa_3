package com.example.pizzeriailnono

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------- Clientes + resumen
@Composable
fun ClientesScreen(vm: PizzeriaViewModel, modifier: Modifier = Modifier) {
    val clientes = vm.resumenClientes

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Titulo("Clientes") }

        if (clientes.isEmpty()) {
            item { Text("Aún no hay clientes registrados. Se agregan al confirmar un pedido.") }
        } else {
            item { Text("Clientes registrados: ${clientes.size}", style = MaterialTheme.typography.labelLarge) }
        }
        items(clientes, key = { it.cliente.identificador }) { resumen ->
            val cliente = resumen.cliente
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(cliente.nombre, style = MaterialTheme.typography.titleMedium)
                    Text("Teléfono: ${cliente.telefono}", style = MaterialTheme.typography.bodySmall)
                    Text("Correo: ${cliente.correo}", style = MaterialTheme.typography.bodySmall)
                    Text("Dirección: ${cliente.direccion}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Pedidos hoy: ${resumen.pedidos} · Total: ${resumen.total.comoMonto()}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item { OutlinedButton(onClick = vm::volver) { Text("Inicio") } }
    }
}

// ---------------------------------------------------------------- Productos + stock
@Composable
fun ProductosScreen(vm: PizzeriaViewModel, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Titulo("Productos") }

        items(vm.menu, key = { it.nombre }) { pizza ->
            val unidades = vm.unidadesEnStock(pizza)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${pizza.nombre} · ${pizza.precio.comoMonto()}", style = MaterialTheme.typography.titleMedium)
                    Text("Ingredientes: ${pizza.receta.keys.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        if (unidades == 0) "AGOTADA" else "Disponibles: hasta $unidades",
                        color = if (unidades == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item { TarjetaStock(vm) }
        item { OutlinedButton(onClick = vm::volver) { Text("Inicio") } }
    }
}

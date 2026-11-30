package com.example.pizzeriailnono

// Cifras de los resúmenes de pedidos y clientes

data class TotalesDelDia(
    val subtotal: Int,
    val descuentos: Int,
    val neto: Int,
    val iva: Int,
    val total: Int,
    val completados: Int,
    val pendientes: Int
)

fun calcularTotales(pedidos: List<Pedido>): TotalesDelDia {
    val completados = pedidos.count { it.estado.esCompletado }
    return TotalesDelDia(
        subtotal = pedidos.sumOf { it.subtotal },
        descuentos = pedidos.sumOf { it.montoDescuento },
        neto = pedidos.sumOf { it.totalNeto },
        iva = pedidos.sumOf { it.iva },
        total = pedidos.sumOf { it.total },
        completados = completados,
        pendientes = pedidos.size - completados
    )
}

class ResumenCliente(val cliente: Cliente, val pedidos: Int, val total: Int)

// Agrupa los pedidos una sola vez, en lugar de recorrerlos de nuevo por cada cliente
fun resumirClientes(clientes: List<Cliente>, pedidos: List<Pedido>): List<ResumenCliente> {
    val porCliente = pedidos.groupBy { it.cliente }
    return clientes.map { cliente ->
        val suyos = porCliente[cliente].orEmpty()
        ResumenCliente(cliente, suyos.size, suyos.sumOf { it.total })
    }
}

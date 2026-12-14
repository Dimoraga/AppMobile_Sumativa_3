package com.example.pizzeriailnono

// Pedido de ejemplo para las pruebas: por defecto lo lleva el repartidor de Macul
fun pedidoDePrueba(nombre: String = "Camila Rojas", direccion: String = "Av. Providencia 1234", comuna: String = "Macul"): Pedido {
    val cliente = Cliente(nombre, direccion, Cliente.validarTelefono("912345678")!!, "camila@correo.cl")
    val repartidor = DatosPizzeria.crearRepartidores().first { it.atiende(comuna) }
    return Pedido(cliente, listOf(ItemPedido(Pizza("Margarita", 10000, mapOf("Masa" to 1)), 2)), repartidor)
}

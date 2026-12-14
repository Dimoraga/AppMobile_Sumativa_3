package com.example.pizzeriailnono

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

// Intents implícitos: la app no sabe qué aplicación los atenderá, Android ofrece la que corresponda
// (marcador del teléfono, mapas, correo o mensajería). Los textos se arman en funciones puras para poder probarlas.
object IntentsExternos {

    // "+56 (912) 345-678" -> "+56912345678"
    fun numeroMarcable(telefono: String): String = telefono.filter { it.isDigit() || it == '+' }

    // Texto de búsqueda para la app de mapas; los espacios van como %20, como espera el esquema geo:
    fun consultaMapa(direccion: String): String =
        URLEncoder.encode(direccion.trim(), "UTF-8").replace("+", "%20")

    // Abre el marcador con el número ya escrito; no llama solo, así no necesita el permiso CALL_PHONE
    fun llamar(pedido: Pedido): Intent =
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${numeroMarcable(pedido.cliente.telefono)}"))

    fun verEnMapa(pedido: Pedido): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${consultaMapa(pedido.cliente.direccion)}"))

    // Lista de pedidos en texto plano, lista para enviar por correo, mensajería o guardar en una nota
    fun textoExportacion(pedidos: List<Pedido>): String = buildString {
        appendLine("Pedidos del día - Pizzería Il Nono (${pedidos.size})")
        pedidos.forEach { p ->
            appendLine(
                "#${p.numero} · ${p.cliente.nombre} · ${p.detallePizzas} · " +
                    "Total ${p.total.comoMonto()} · ${p.estado.texto} · Repartidor: ${p.repartidor.nombre}"
            )
        }
    }.trimEnd()

    // ACTION_SEND con selector: el usuario elige con qué app compartir la lista
    fun exportar(pedidos: List<Pedido>, titulo: String = "Exportar pedidos"): Intent =
        Intent.createChooser(
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Pedidos del día - Pizzería Il Nono")
                .putExtra(Intent.EXTRA_TEXT, textoExportacion(pedidos)),
            titulo
        )

    // Si el teléfono no tiene ninguna app que atienda el Intent, avisa en vez de cerrarse
    fun iniciar(contexto: Context, intent: Intent) {
        if (contexto !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            contexto.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(contexto, "No hay una aplicación para realizar esta acción.", Toast.LENGTH_SHORT).show()
        }
    }
}

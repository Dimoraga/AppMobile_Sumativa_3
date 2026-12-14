package com.example.pizzeriailnono

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

// Comparte los pedidos del día con otras apps (solo lectura). Para consultarlo, la otra app debe
// declarar y recibir el permiso LEER_PEDIDOS:
//   content://com.example.pizzeriailnono.provider/pedidos        -> todos los pedidos
//   content://com.example.pizzeriailnono.provider/pedidos/<n>    -> el pedido número n
class PedidosProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor {
        val pedidos = when (coincidencias.match(uri)) {
            PEDIDOS -> AlmacenPedidos.pedidos.toList()
            PEDIDO -> ContentUris.parseId(uri).let { numero -> AlmacenPedidos.pedidos.filter { it.numero.toLong() == numero } }
            else -> throw IllegalArgumentException("URI desconocida: $uri")
        }
        val columnas = projection ?: COLUMNAS
        require(columnas.all { it in COLUMNAS }) { "Columna desconocida en la proyección." }

        return MatrixCursor(columnas).also { cursor ->
            for (pedido in pedidos) {
                cursor.addRow(columnas.map { valorDe(pedido, it) })
            }
        }
    }

    private fun valorDe(pedido: Pedido, columna: String): Any = when (columna) {
        COL_ID -> pedido.numero
        COL_CLIENTE -> pedido.cliente.nombre
        COL_TELEFONO -> pedido.cliente.telefono
        COL_DIRECCION -> pedido.cliente.direccion
        COL_DETALLE -> pedido.detallePizzas
        COL_REPARTIDOR -> pedido.repartidor.nombre
        COL_TOTAL -> pedido.total
        COL_ESTADO -> pedido.estado.texto
        else -> pedido.fecha.toString()
    }

    override fun getType(uri: Uri): String? = when (coincidencias.match(uri)) {
        PEDIDOS -> "vnd.android.cursor.dir/vnd.$AUTORIDAD.pedido"
        PEDIDO -> "vnd.android.cursor.item/vnd.$AUTORIDAD.pedido"
        else -> null
    }

    // Solo lectura: los pedidos se crean y se modifican desde la app
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("Solo lectura")
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("Solo lectura")
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("Solo lectura")

    companion object {
        const val AUTORIDAD = "com.example.pizzeriailnono.provider"
        val URI_PEDIDOS: Uri = Uri.parse("content://$AUTORIDAD/pedidos")

        const val COL_ID = "_id"
        const val COL_CLIENTE = "cliente"
        const val COL_TELEFONO = "telefono"
        const val COL_DIRECCION = "direccion"
        const val COL_DETALLE = "detalle"
        const val COL_REPARTIDOR = "repartidor"
        const val COL_TOTAL = "total"
        const val COL_ESTADO = "estado"
        const val COL_FECHA = "fecha"
        val COLUMNAS = arrayOf(
            COL_ID, COL_CLIENTE, COL_TELEFONO, COL_DIRECCION, COL_DETALLE,
            COL_REPARTIDOR, COL_TOTAL, COL_ESTADO, COL_FECHA
        )

        private const val PEDIDOS = 1
        private const val PEDIDO = 2
        private val coincidencias = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTORIDAD, "pedidos", PEDIDOS)
            addURI(AUTORIDAD, "pedidos/#", PEDIDO)
        }
    }
}

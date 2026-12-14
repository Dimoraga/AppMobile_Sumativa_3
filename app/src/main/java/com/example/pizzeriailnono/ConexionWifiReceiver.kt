package com.example.pizzeriailnono

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.core.content.ContextCompat

// Responde cuando el teléfono se conecta a una red Wi-Fi: avisa y sincroniza los pedidos pendientes.
// Desde Android 8 este evento no llega a receptores declarados en el manifiesto, por eso se registra
// en código con su IntentFilter (ver registrar) mientras la app está viva, también en segundo plano.
class ConexionWifiReceiver(
    private val consultarWifi: (Context) -> Boolean = Companion::hayWifi   // las pruebas lo reemplazan
) : BroadcastReceiver() {

    private val detector = DetectorTransicionWifi()

    override fun onReceive(contexto: Context, intent: Intent) {
        if (intent.action != ConnectivityManager.CONNECTIVITY_ACTION) return
        val hayWifi = consultarWifi(contexto)
        Log.d("ConexionWifiReceiver", "Cambió la red. Wi-Fi: $hayWifi")
        if (!detector.alCambiar(hayWifi)) return   // solo al pasar de "sin Wi-Fi" a "con Wi-Fi"

        val pendientes = AlmacenPedidos.pendientes()
        val texto = if (pendientes == 0) "Conectado a Wi-Fi. No hay pedidos pendientes por sincronizar."
        else "Conectado a Wi-Fi. Sincronizando $pendientes pedido(s) pendiente(s) con la central."
        Log.i("ConexionWifiReceiver", texto)
        Notificaciones.mostrar(contexto, ID_AVISO, Notificaciones.CANAL_SISTEMA, "Wi-Fi conectado", texto)
    }

    companion object {
        const val ID_AVISO = 2

        // Se miran todas las redes y no solo la "activa": cuando Android avisa que se conectó el Wi-Fi,
        // esa red todavía puede no figurar como la activa y se perdería el aviso.
        @Suppress("DEPRECATION")
        fun hayWifi(contexto: Context): Boolean {
            val gestor = contexto.getSystemService(ConnectivityManager::class.java)
            return gestor.allNetworks.any { red ->
                gestor.getNetworkCapabilities(red)?.let {
                    it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                        it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                } == true
            }
        }

        // Quien lo registra debe llamar a unregisterReceiver al terminar
        @Suppress("DEPRECATION")
        fun registrar(contexto: Context): ConexionWifiReceiver {
            val receptor = ConexionWifiReceiver()
            receptor.detector.conectado = hayWifi(contexto)   // el estado inicial no cuenta como "nueva conexión"
            val filtro = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
            ContextCompat.registerReceiver(contexto, receptor, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)
            return receptor
        }
    }
}

// Recuerda si había Wi-Fi y dice cuándo hay una conexión nueva. Separado del receiver para probarlo sin Android.
class DetectorTransicionWifi(var conectado: Boolean = false) {
    // true solo cuando antes no había Wi-Fi y ahora sí
    fun alCambiar(ahora: Boolean): Boolean {
        val eraNueva = ahora && !conectado
        conectado = ahora
        return eraNueva
    }
}

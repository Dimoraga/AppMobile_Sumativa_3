package com.example.pizzeriailnono

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

// Servicio que envía el aviso al cliente cuando su pedido sale a reparto. Se ejecuta en primer plano
// (con una notificación mínima) para que Android no lo detenga si la app pasa a segundo plano.
class NotificacionPedidoService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notificaciones.crearCanales(this)
        val enCurso = NotificationCompat.Builder(this, Notificaciones.CANAL_SERVICIO)
            .setSmallIcon(R.drawable.ic_pedidos)
            .setContentTitle("Enviando aviso al cliente…")
            .build()
        ServiceCompat.startForeground(
            this, ID_PRIMER_PLANO, enCurso,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        )

        val numero = intent?.getIntExtra(EXTRA_NUMERO, -1) ?: -1
        val titulo = intent?.getStringExtra(EXTRA_TITULO)
        val texto = intent?.getStringExtra(EXTRA_TEXTO)
        if (numero >= 0 && titulo != null && texto != null) {
            Notificaciones.mostrar(this, ID_BASE_AVISO + numero, Notificaciones.CANAL_PEDIDOS, titulo, texto, numero)
        }

        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
        return START_NOT_STICKY
    }

    companion object {
        private const val EXTRA_NUMERO = "numero"
        private const val EXTRA_TITULO = "titulo"
        private const val EXTRA_TEXTO = "texto"
        private const val ID_PRIMER_PLANO = 1
        const val ID_BASE_AVISO = 1000   // id de la notificación de un pedido = esta base + su número

        fun avisar(contexto: Context, numero: Int, titulo: String, texto: String) {
            val app = contexto.applicationContext
            val intent = Intent(app, NotificacionPedidoService::class.java)
                .putExtra(EXTRA_NUMERO, numero)
                .putExtra(EXTRA_TITULO, titulo)
                .putExtra(EXTRA_TEXTO, texto)
            try {
                ContextCompat.startForegroundService(app, intent)
            } catch (e: IllegalStateException) {
                // Android no permite iniciar el servicio desde segundo plano: se avisa directamente
                Notificaciones.mostrar(app, ID_BASE_AVISO + numero, Notificaciones.CANAL_PEDIDOS, titulo, texto, numero)
            }
        }
    }
}

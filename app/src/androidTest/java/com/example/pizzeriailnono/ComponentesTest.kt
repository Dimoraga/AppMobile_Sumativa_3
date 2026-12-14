package com.example.pizzeriailnono

import android.app.NotificationManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Prueba de integración de Content Provider, Service y Broadcast Receiver en un dispositivo real
@RunWith(AndroidJUnit4::class)
class ComponentesTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val contexto: Context = instrumentacion.targetContext
    private val notificaciones get() = contexto.getSystemService(NotificationManager::class.java)

    @Before
    fun preparar() {
        instrumentacion.uiAutomation.grantRuntimePermission(contexto.packageName, "android.permission.POST_NOTIFICATIONS")
        AlmacenPedidos.reiniciar()
        notificaciones.cancelAll()
    }

    @After
    fun limpiar() {
        AlmacenPedidos.reiniciar()
        notificaciones.cancelAll()
    }

    private fun hayNotificacion(id: Int) = notificaciones.activeNotifications.any { it.id == id }

    private fun esperarNotificacion(id: Int): Boolean {
        repeat(50) { if (hayNotificacion(id)) return true; Thread.sleep(100) }
        return false
    }

    // ---------------- Content Provider ----------------
    @Test
    fun providerEntregaLosPedidosConSusColumnas() {
        val pedido = pedidoDePrueba().also { AlmacenPedidos.pedidos.add(it) }
        contexto.contentResolver.query(PedidosProvider.URI_PEDIDOS, null, null, null, null)!!.use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals(pedido.numero, c.getInt(c.getColumnIndexOrThrow(PedidosProvider.COL_ID)))
            assertEquals("Camila Rojas", c.getString(c.getColumnIndexOrThrow(PedidosProvider.COL_CLIENTE)))
            assertEquals(pedido.repartidor.nombre, c.getString(c.getColumnIndexOrThrow(PedidosProvider.COL_REPARTIDOR)))
            assertEquals(pedido.total, c.getInt(c.getColumnIndexOrThrow(PedidosProvider.COL_TOTAL)))
            assertEquals("En preparación", c.getString(c.getColumnIndexOrThrow(PedidosProvider.COL_ESTADO)))
            assertEquals(PedidosProvider.COLUMNAS.size, c.columnCount)
        }
    }

    @Test
    fun providerFiltraPorNumeroYRespetaLaProyeccion() {
        val a = pedidoDePrueba("Ana").also { AlmacenPedidos.pedidos.add(it) }
        pedidoDePrueba("Beto").also { AlmacenPedidos.pedidos.add(it) }
        val uri = ContentUris.withAppendedId(PedidosProvider.URI_PEDIDOS, a.numero.toLong())
        contexto.contentResolver.query(uri, arrayOf(PedidosProvider.COL_CLIENTE), null, null, null)!!.use { c ->
            assertEquals(1, c.count)
            assertEquals(1, c.columnCount)
            c.moveToFirst()
            assertEquals("Ana", c.getString(0))
        }
    }

    @Test
    fun providerSinPedidosDevuelveCursorVacio() {
        contexto.contentResolver.query(PedidosProvider.URI_PEDIDOS, null, null, null, null)!!.use { assertEquals(0, it.count) }
    }

    @Test
    fun providerIndicaElTipoDeContenido() {
        val resolver = contexto.contentResolver
        assertEquals("vnd.android.cursor.dir/vnd.${PedidosProvider.AUTORIDAD}.pedido", resolver.getType(PedidosProvider.URI_PEDIDOS))
        assertEquals(
            "vnd.android.cursor.item/vnd.${PedidosProvider.AUTORIDAD}.pedido",
            resolver.getType(ContentUris.withAppendedId(PedidosProvider.URI_PEDIDOS, 3))
        )
    }

    @Test
    fun providerEsDeSoloLectura() {
        val resolver = contexto.contentResolver
        try { resolver.insert(PedidosProvider.URI_PEDIDOS, ContentValues()); fail("insert debía fallar") } catch (_: UnsupportedOperationException) {}
        try { resolver.delete(PedidosProvider.URI_PEDIDOS, null, null); fail("delete debía fallar") } catch (_: UnsupportedOperationException) {}
        try { resolver.update(PedidosProvider.URI_PEDIDOS, ContentValues(), null, null); fail("update debía fallar") } catch (_: UnsupportedOperationException) {}
    }

    @Test
    fun providerRechazaColumnasYRutasDesconocidas() {
        val resolver = contexto.contentResolver
        try { resolver.query(PedidosProvider.URI_PEDIDOS, arrayOf("clave_secreta"), null, null, null); fail() } catch (_: IllegalArgumentException) {}
        try { resolver.query(android.net.Uri.parse("content://${PedidosProvider.AUTORIDAD}/otra"), null, null, null, null); fail() } catch (_: IllegalArgumentException) {}
    }

    @Test
    fun providerEstaDeclaradoConSuPermisoDeLectura() {
        val info = contexto.packageManager.resolveContentProvider(PedidosProvider.AUTORIDAD, 0)
        assertNotNull(info)
        assertTrue(info!!.exported)
        assertEquals("com.example.pizzeriailnono.permission.LEER_PEDIDOS", info.readPermission)
    }

    // ---------------- Service ----------------
    @Test
    fun servicioPublicaElAvisoDelPedido() {
        val id = NotificacionPedidoService.ID_BASE_AVISO + 7
        NotificacionPedidoService.avisar(contexto, 7, "Tu pedido #7 va en camino", "Pablo lleva 2 x Margarita")
        assertTrue("No apareció la notificación", esperarNotificacion(id))
        val extras = notificaciones.activeNotifications.first { it.id == id }.notification.extras
        assertEquals("Tu pedido #7 va en camino", extras.getString("android.title"))
    }

    @Test
    fun avanzarAEnCaminoAvisaAlClienteYAntesNo() {
        val pedido = pedidoDePrueba().also { AlmacenPedidos.pedidos.add(it) }
        val id = NotificacionPedidoService.ID_BASE_AVISO + pedido.numero
        AlmacenPedidos.avanzar(contexto, pedido)   // Listo: aún no se avisa
        Thread.sleep(800)
        assertFalse(hayNotificacion(id))
        AlmacenPedidos.avanzar(contexto, pedido)   // En camino
        assertTrue(esperarNotificacion(id))
    }

    @Test
    fun elServicioTerminaSolo() {
        NotificacionPedidoService.avisar(contexto, 9, "t", "x")
        esperarNotificacion(NotificacionPedidoService.ID_BASE_AVISO + 9)
        Thread.sleep(500)
        val servicios = instrumentacion.uiAutomation.executeShellCommand("dumpsys activity services ${contexto.packageName}")
        val salida = android.os.ParcelFileDescriptor.AutoCloseInputStream(servicios).bufferedReader().readText()
        assertFalse("El servicio sigue activo", salida.contains("NotificacionPedidoService"))
    }

    // ---------------- Broadcast Receiver ----------------
    @Test
    fun receiverAvisaSoloAlConectarseAWifi() {
        var hayWifi = false
        val receptor = ConexionWifiReceiver { hayWifi }
        val intent = Intent(ConnectivityManager.CONNECTIVITY_ACTION)

        receptor.onReceive(contexto, intent)                     // sin Wi-Fi
        Thread.sleep(300)
        assertFalse(hayNotificacion(ConexionWifiReceiver.ID_AVISO))

        hayWifi = true
        receptor.onReceive(contexto, intent)                     // se conecta
        assertTrue(esperarNotificacion(ConexionWifiReceiver.ID_AVISO))

        notificaciones.cancelAll()
        receptor.onReceive(contexto, intent)                     // sigue conectado: no repite
        Thread.sleep(300)
        assertFalse(hayNotificacion(ConexionWifiReceiver.ID_AVISO))
    }

    @Test
    fun receiverInformaCuantosPedidosSincroniza() {
        AlmacenPedidos.pedidos.add(pedidoDePrueba())
        ConexionWifiReceiver { true }.onReceive(contexto, Intent(ConnectivityManager.CONNECTIVITY_ACTION))
        assertTrue(esperarNotificacion(ConexionWifiReceiver.ID_AVISO))
        val texto = notificaciones.activeNotifications.first { it.id == ConexionWifiReceiver.ID_AVISO }
            .notification.extras.getCharSequence("android.text").toString()
        assertTrue(texto, texto.contains("Sincronizando 1 pedido"))
    }

    @Test
    fun receiverIgnoraOtrasAcciones() {
        ConexionWifiReceiver { true }.onReceive(contexto, Intent(Intent.ACTION_BATTERY_LOW))
        Thread.sleep(300)
        assertFalse(hayNotificacion(ConexionWifiReceiver.ID_AVISO))
    }

    @Test
    fun receiverSeRegistraYSeDesregistraSinFallar() {
        val receptor = ConexionWifiReceiver.registrar(contexto)
        assertNotNull(receptor)
        contexto.unregisterReceiver(receptor)
    }
}

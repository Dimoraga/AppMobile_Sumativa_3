# Pizzería Il Nono

App Android para tomar y hacer seguimiento de los pedidos de una pizzería. El cliente elige sus pizzas, la pizzería confirma el pedido, lo pasa por los estados *En preparación → Listo → En camino* y el repartidor asignado lo lleva. Es la entrega de la actividad "Implementar conceptos clave de Android y un diseño de UI con Jetpack Compose y Material Theme 3".

## Tecnología

| | |
|---|---|
| Lenguaje | Kotlin 2.2 |
| UI | Jetpack Compose + Material Design 3 (tema claro propio) |
| Arquitectura | `ViewModel` + estado de Compose; dominio sin dependencias de Android (`Pedido`, `Inventario`, `Promociones`…) |
| SDK | `minSdk 26`, `targetSdk`/`compileSdk 37` |
| Build | Gradle (AGP 9.4), JDK 17+ |
| Pruebas | JUnit 4, Compose UI Test, Espresso-Intents |

## Qué hace la app

1. **Hacer un pedido:** datos del cliente (validados), menú con control de stock, resumen con descuentos (promoción, 10 % desde la 5ª pizza) e IVA 19 %.
2. **Pedidos del día:** estados, totales, stock, llamar al cliente, verlo en el mapa y exportar la lista.
3. **Repartidores:** pantalla aparte con cada repartidor, sus comunas y los pedidos que lleva.
4. **Clientes y productos:** resúmenes con indicador de progreso.

## Conceptos de Android implementados

| Componente | Clase | Qué hace |
|---|---|---|
| **Activity** | `MainActivity`, `RepartidoresActivity` | Flujo de pedidos y seguimiento de repartidores. Se comunican con un Intent explícito y comparten los pedidos mediante `AlmacenPedidos`. |
| **Service** | `NotificacionPedidoService` | Servicio en primer plano (`dataSync`) que publica "Tu pedido #N va en camino" cuando el pedido pasa a *En camino*. Sigue funcionando con la app en segundo plano y se detiene solo. |
| **Content Provider** | `PedidosProvider` | Comparte los pedidos con otras apps, solo lectura. Protegido con el permiso `LEER_PEDIDOS`. |
| **Broadcast Receiver** | `ConexionWifiReceiver` | Al conectarse a una red Wi-Fi avisa y "sincroniza" los pedidos pendientes. Se registra con un `IntentFilter` en código. |

### Intents

| Tipo | Intent | Dónde |
|---|---|---|
| Explícito | `RepartidoresActivity.intent(contexto, numeroPedido?)` | Menú ▸ Repartidores; el extra `EXTRA_PEDIDO` destaca un pedido |
| Explícito (`PendingIntent`) | Tocar la notificación abre Repartidores en el pedido, con `MainActivity` como pantalla anterior | `Notificaciones.mostrar` |
| Explícito | Inicio del servicio de avisos | `AlmacenPedidos.avanzar` |
| Implícito | `ACTION_DIAL` `tel:+569…` | Botón **Llamar** |
| Implícito | `ACTION_VIEW` `geo:0,0?q=<dirección>` | Botón **Ver en mapa** |
| Implícito | `ACTION_SEND` `text/plain` con selector | **Exportar pedidos** |
| Sistema | `CONNECTIVITY_ACTION` | `ConexionWifiReceiver` |

Si ninguna app atiende un Intent implícito, se muestra un aviso en vez de cerrar la app.

### Content Provider para otras apps

```
content://com.example.pizzeriailnono.provider/pedidos        todos los pedidos
content://com.example.pizzeriailnono.provider/pedidos/<n>    el pedido número n
```

Columnas: `_id, cliente, telefono, direccion, detalle, repartidor, total, estado, fecha`.
Una app externa debe declarar `<uses-permission android:name="com.example.pizzeriailnono.permission.LEER_PEDIDOS" />` (permiso `dangerous`, porque incluye teléfono y dirección) y obtener el permiso del usuario. Insertar, modificar y borrar lanzan `UnsupportedOperationException`.

> Los pedidos viven en memoria (como en la versión de consola). Si Android cierra el proceso, el provider devuelve una lista vacía.

### UI adaptable

- Material 3 en todas las pantallas, con paleta propia y contraste verificado por pruebas.
- En pantallas anchas el contenido principal se centra con ancho máximo de 600 dp.
- Repartidores usa una grilla adaptativa (tarjetas de al menos 280 dp): 1 columna en un teléfono vertical y 2 o más en horizontal o tablet.
- Los botones de contacto bajan de línea (`FlowRow`) con pantallas angostas o letra grande.
- Soporta pantalla de borde a borde (edge-to-edge), rotación y tamaños de letra grandes.

## Resultado esperado

1. Al abrir la app aparece un indicador de carga y luego la pantalla de bienvenida.
2. Con **Ver menú** se completa el pedido y se confirma.
3. En **Pedidos** (menú ▸ Pedidos) se avanza el estado. Al llegar a *En camino* aparece la notificación; al tocarla se abre **Repartidores** con ese pedido destacado.
4. **Llamar** abre el marcador con el número, **Ver en mapa** abre la app de mapas y **Exportar** abre el selector de apps para compartir.
5. Al conectarse a una red Wi-Fi llega el aviso de sincronización.

## Evidencias

Capturas del recorrido real de la app en un emulador (las genera `CapturasTest#recorridoCompleto`, carpeta [`docs/capturas`](docs/capturas)).

**Flujo del pedido (UI Material 3)**

| Bienvenida | Datos del cliente | Menú de pizzas |
|---|---|---|
| ![](docs/capturas/01_bienvenida.png) | ![](docs/capturas/02_formulario_datos.png) | ![](docs/capturas/03_menu_pizzas.png) |

| Resumen | Pedido confirmado | Pedidos del día |
|---|---|---|
| ![](docs/capturas/04_resumen_pedido.png) | ![](docs/capturas/05_pedido_confirmado.png) | ![](docs/capturas/06_pedidos_en_preparacion.png) |

**Activities**

| Clientes | Productos y stock | Repartidores (2ª actividad) | Repartidores en horizontal |
|---|---|---|---|
| ![](docs/capturas/10_clientes.png) | ![](docs/capturas/11_productos.png) | ![](docs/capturas/09_activity_repartidores.png) | ![](docs/capturas/09b_repartidores_horizontal.png) |

**Service: aviso al cliente al pasar a *En camino***

| Pedido en camino | Notificación publicada por el servicio |
|---|---|
| ![](docs/capturas/07_pedido_en_camino.png) | ![](docs/capturas/08_service_notificacion.png) |

**Broadcast Receiver: el teléfono se conecta a Wi-Fi**

![](docs/capturas/13_receiver_wifi_notificacion.png)

Registro del receiver: [`13_receiver_logcat.txt`](docs/capturas/13_receiver_logcat.txt).

**Content Provider:** resultado real de consultar `content://com.example.pizzeriailnono.provider/pedidos` con un `ContentResolver`: [`12_provider_consulta.txt`](docs/capturas/12_provider_consulta.txt).

## Cómo ejecutarla

**Requisitos:** Android Studio (versión reciente con soporte de AGP 9), JDK 17+, Android SDK 37 y un emulador o teléfono con Android 8.0 (API 26) o superior.

1. Clona el repositorio y ábrelo en Android Studio (o usa la línea de comandos).
2. Ejecuta **Run ▸ app**, o por consola:
   ```bash
   ./gradlew installDebug          # Windows: gradlew.bat installDebug
   adb shell am start -n com.example.pizzeriailnono/.MainActivity
   ```
3. En Android 13+ acepta el permiso de notificaciones cuando se pida (aparece al avanzar un pedido por primera vez).

### Probar cada componente a mano

```bash
# Receiver: simular que el teléfono se conecta a Wi-Fi (emulador)
adb shell svc wifi disable; sleep 5; adb shell svc wifi enable; adb logcat -d -s ConexionWifiReceiver

# Service: avanzar un pedido a "En camino" en la app y abrir la barra de notificaciones
adb shell cmd statusbar expand-notifications

# Provider: consultarlo desde otra app que tenga el permiso LEER_PEDIDOS.
# Desde el shell se puede comprobar que está registrado y protegido:
adb shell dumpsys package providers | grep -A3 pizzeriailnono
```

## Pruebas

```bash
./gradlew testDebugUnitTest            # pruebas unitarias (JVM, segundos)
./gradlew connectedDebugAndroidTest    # pruebas en emulador/teléfono conectado (varios minutos)
```

| Archivo | Qué verifica |
|---|---|
| `PedidoTest`, `ResumenesTest`, `GestorCargaTest` | Reglas de negocio: descuentos, IVA, estados, totales, progreso |
| `ContrasteTest` | Contraste de colores (accesibilidad) |
| `IntentsExternosTest` | Número a marcar, consulta de mapa, texto exportado y detector de Wi-Fi |
| `ComponentesTest` | Provider (consulta, filtro, proyección, solo lectura, permiso), Service (notificación y cierre) y Receiver (solo al conectarse a Wi-Fi) |
| `IntentsYActividadesTest` | Intent explícito y su extra, Intents implícitos (llamar, mapa, exportar), avanzar pedidos desde la segunda actividad y la grilla en horizontal |
| `FlujoPedidoTest`, `ProgresoInicialTest` | Flujo completo del pedido, navegación, rotación y stock |
| `CapturasTest` | Genera las capturas de `docs/capturas` (`-Pandroid.testInstrumentationRunnerArguments.class=com.example.pizzeriailnono.CapturasTest#recorridoCompleto`) |

Las pruebas con Intents interceptan los Intents hacia otras apps (no abren el marcador ni los mapas de verdad).

## Estructura

```
app/src/main/java/com/example/pizzeriailnono/
├── MainActivity.kt, RepartidoresActivity.kt      Activities
├── NotificacionPedidoService.kt, Notificaciones.kt   Service y canales de notificación
├── PedidosProvider.kt                             Content Provider
├── ConexionWifiReceiver.kt                        Broadcast Receiver y detector de Wi-Fi
├── IntentsExternos.kt, AccionesPedido.kt          Intents implícitos (llamar, mapa, exportar)
├── AlmacenPedidos.kt                              Pedidos compartidos entre componentes
├── PizzeriaViewModel.kt, Pantallas*.kt, BarraSuperior.kt, ui/theme/   UI con Compose
└── Pedido.kt, Producto.kt, Inventario.tk.kt, …    Dominio (sin dependencias de Android)
```

## Limitaciones

- Los datos no se guardan en disco: se pierden al cerrarse el proceso.
- El estado *En camino* es el último; no hay "Entregado".
- La sincronización con Wi-Fi es simulada (muestra una notificación).
- El evento de Wi-Fi solo se recibe mientras la app está en memoria: Android no entrega ese evento a receptores declarados en el manifiesto.

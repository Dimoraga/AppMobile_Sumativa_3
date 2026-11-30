package com.example.pizzeriailnono

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode

// Duraciones en milisegundos. Todas las animaciones propias de la app usan estos valores
const val DURACION_FADE_OUT = 200
const val DURACION_FADE_IN = 350
private const val PAUSA_ENTRE_ELEMENTOS = 120

// La entrada espera a que termine la salida: primero Fade Out de lo anterior y luego Fade In de lo nuevo
val entradaSuave = fadeIn(tween(DURACION_FADE_IN, delayMillis = DURACION_FADE_OUT))
val salidaSuave = fadeOut(tween(DURACION_FADE_OUT))

// Ícono que ocupa espacio en la barra superior: además abre su lugar, para que el título no salte
val entradaIcono = entradaSuave + expandHorizontally(tween(DURACION_FADE_IN, delayMillis = DURACION_FADE_OUT))
val salidaIcono = salidaSuave + shrinkHorizontally(tween(DURACION_FADE_OUT))

// Mensajes que aparecen dentro de una pantalla: no esperan porque no reemplazan nada,
// y se despliegan en vertical para mover el resto sin saltos
val entradaMensaje = fadeIn(tween(DURACION_FADE_IN)) + expandVertically(tween(DURACION_FADE_IN))
val salidaMensaje = fadeOut(tween(DURACION_FADE_OUT)) + shrinkVertically(tween(DURACION_FADE_OUT))

// Fade In escalonado: 'orden' define el turno de cada elemento. Con animar = false se muestra de inmediato
@Composable
fun AparicionGradual(orden: Int, animar: Boolean, contenido: @Composable () -> Unit) {
    val yaVisible = !animar || LocalInspectionMode.current   // la vista previa tampoco anima
    val estado = remember { MutableTransitionState(yaVisible).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = estado,
        enter = fadeIn(tween(DURACION_FADE_IN, delayMillis = DURACION_FADE_OUT + orden * PAUSA_ENTRE_ELEMENTOS))
    ) { contenido() }
}

// Devuelve el último valor no nulo, para que un elemento conserve su contenido mientras hace Fade Out
@Composable
fun <T : Any> recordarUltimo(valor: T?): T? {
    val memoria = remember { arrayOfNulls<Any>(1) }
    if (valor != null) memoria[0] = valor
    @Suppress("UNCHECKED_CAST")
    return memoria[0] as T?
}

// Ignora los toques en una pantalla que ya se está desvaneciendo
fun Modifier.bloquearToques(bloquear: Boolean): Modifier =
    if (!bloquear) this else pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

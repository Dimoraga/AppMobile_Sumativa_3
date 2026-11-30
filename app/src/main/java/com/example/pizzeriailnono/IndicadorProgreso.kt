package com.example.pizzeriailnono

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// Notificador de progreso: aparece mientras 'carga' no sea null y se oculta solo al terminar.
// Muestra el ícono y el color de la sección, qué se está haciendo y un detalle.
@Composable
fun IndicadorProgreso(carga: Carga?, modifier: Modifier = Modifier) {
    val mostrada = recordarUltimo(carga)   // conserva el contenido mientras hace Fade Out
    AnimatedVisibility(visible = carga != null, modifier = modifier, enter = entradaSuave, exit = salidaSuave) {
        if (mostrada != null) TarjetaProgreso(mostrada)
    }
}

@Composable
private fun TarjetaProgreso(carga: Carga) {
    val color = colorDe(carga.seccion)
    Card(
        Modifier
            .padding(24.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
    ) {
        Column(
            // liveRegion: los lectores de pantalla anuncian el mensaje al aparecer
            modifier = Modifier
                .verticalScroll(rememberScrollState())   // con letra grande o en horizontal no se corta
                .fillMaxWidth()
                .padding(24.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // El ícono es decorativo: el mensaje ya describe la carga
            Icon(painterResource(carga.icono), contentDescription = null, tint = color, modifier = Modifier.size(40.dp))
            Text(
                stringResource(carga.mensaje),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(carga.detalle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (carga.esResumen) {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = color)
            } else {
                CircularProgressIndicator(color = color)
            }
        }
    }
}

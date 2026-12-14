package com.example.pizzeriailnono

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

// Llamar al cliente y ver su dirección en el mapa: abren otras apps con Intents implícitos.
// FlowRow baja el segundo botón a otra línea si la pantalla es angosta o la letra es grande.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccionesContacto(pedido: Pedido) {
    val contexto = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { IntentsExternos.iniciar(contexto, IntentsExternos.llamar(pedido)) }) {
            Text(stringResource(R.string.accion_llamar))
        }
        OutlinedButton(onClick = { IntentsExternos.iniciar(contexto, IntentsExternos.verEnMapa(pedido)) }) {
            Text(stringResource(R.string.accion_mapa))
        }
    }
}

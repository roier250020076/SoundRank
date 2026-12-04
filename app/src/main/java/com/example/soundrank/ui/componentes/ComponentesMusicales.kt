package com.example.soundrank.ui.componentes

/**
 * Componentes compartidos por las vistas Compose de listas y perfiles.
 * FilaMusical delega clic a abrir y dibuja título, detalle y PortadaMusical de 250 px.
 * PortadaMusical adapta ImageView mediante AndroidView y llama al mismo Portadas.cargar usado por XML.
 * No descarga por su cuenta ni contiene lógica de navegación. cantidadCanciones solo formatea el contador.
 */

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soundrank.herramientas.Portadas
import com.example.soundrank.modelo.repository.FuentePortada

internal fun cantidadCanciones(n: Int) = if (n == 1) "1 canción" else "$n canciones"

@Composable
internal fun FilaMusical(titulo: String, detalle: String, portada: FuentePortada = FuentePortada(), abrir: () -> Unit) {
    Surface(onClick = abrir, shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PortadaMusical(portada, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface)
                if (detalle.isNotBlank()) Text(detalle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun PortadaMusical(fuente: FuentePortada, modifier: Modifier, pixeles: Int = 250) {
    AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
        modifier = modifier, update = { Portadas.cargar(it, fuente, pixeles) })
}

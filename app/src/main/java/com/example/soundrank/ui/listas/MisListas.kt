package com.example.soundrank.ui.listas

/**
 * Sección reutilizada por Perfil y Biblioteca: lista de ListaResumen recibida del controlador.
 * Cada FilaMusical muestra nombre, cantidad y FuentePortada(lista=id); pulsar llama abrirLista(id).
 * No guarda ni consulta bases directamente; PortadasRepository deriva la primera portada disponible.
 */

import com.example.soundrank.modelo.repository.FuentePortada
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.soundrank.modelo.database.relaciones.ListaResumen
import com.example.soundrank.ui.componentes.FilaMusical
import com.example.soundrank.ui.componentes.cantidadCanciones

@Composable
internal fun MisListas(listas: List<ListaResumen>, estado: String, abrirLista: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (estado.isNotBlank()) Text(estado, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listas.forEach { resumen ->
            FilaMusical(resumen.lista.nombre, cantidadCanciones(resumen.cantidadCanciones), FuentePortada(lista = resumen.lista.id)) {
                abrirLista(resumen.lista.id)
            }
        }
    }
}

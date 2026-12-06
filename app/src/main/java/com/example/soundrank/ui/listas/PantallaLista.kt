package com.example.soundrank.ui.listas

/**
 * Vista Compose; las escrituras pertenecen a ListaViewModel y ListaRepository.
 * Crear lista envía nombre/descripcion; Añadir de mis favoritos abre selección de canciones disponibles.
 * Cada checkbox cambia únicamente seleccion (rememberSaveable); Añadir confirma los IDs todavía disponibles.
 * Ver mi lista cierra selector vacío. Atrás primero descarta selección; fuera del selector llama volver.
 * Filas existentes llaman abrir(recording MBID). Durante guardado se evitan envíos y retrocesos duplicados.
 */

import com.example.soundrank.modelo.repository.FuentePortada
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soundrank.R
import com.example.soundrank.controlador.viewmodel.ListaViewModel
import com.example.soundrank.ui.componentes.FilaMusical
import com.example.soundrank.ui.componentes.cantidadCanciones

@Composable
internal fun PantallaLista(modelo: ListaViewModel, volver: () -> Unit, abrir: (String) -> Unit) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var seleccion by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val atras = {
        if (!modelo.guardando) {
            if (modelo.elegir) {
                seleccion = arrayListOf()
                modelo.mostrarSelector(false)
            } else volver()
        }
    }
    BackHandler(onBack = atras)
    val lista = modelo.lista
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 20.dp)) {
            IconButton(onClick = atras, enabled = !modelo.guardando) {
                Icon(painterResource(R.drawable.ic_arrow_back), "Regresar")
            }
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(when {
                        modelo.elegir -> "Añadir canciones"
                        lista != null -> lista.nombre
                        modelo.cargando -> "Mis listas"
                        else -> "Nueva lista"
                    }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                if (modelo.error.isNotEmpty()) item { Text(modelo.error, color = MaterialTheme.colorScheme.error) }
                when {
                    modelo.cargando -> if (modelo.error.isEmpty()) item { CircularProgressIndicator() }
                    lista == null -> {
                        item {
                            OutlinedTextField(nombre, { nombre = it }, modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nombre de la lista") }, singleLine = true)
                        }
                        item {
                            OutlinedTextField(descripcion, { descripcion = it }, modifier = Modifier.fillMaxWidth(),
                                label = { Text("Descripción (opcional)") }, minLines = 3, maxLines = 6)
                        }
                        item {
                            Button(onClick = { modelo.crear(nombre, descripcion) },
                                enabled = nombre.isNotBlank() && !modelo.guardando, modifier = Modifier.fillMaxWidth()) {
                                Text("Crear lista")
                            }
                        }
                    }
                    modelo.elegir -> {
                        item { Text(lista.nombre, color = MaterialTheme.colorScheme.primary) }
                        item { Text(if (modelo.disponibles.isEmpty())
                            "Todavía no tienes favoritos. Marca una canción como favorita para añadirla aquí."
                            else "Elige tus favoritos. Al seleccionar un álbum se añadirán sus canciones.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(modelo.disponibles, key = { "${it.cancion}:${it.id}" }) { cancion ->
                            val agregada = cancion.cancion && modelo.canciones.any { it.musicBrainzId == cancion.id }
                            val clave = "${cancion.cancion}:${cancion.id}"
                            val marcada = agregada || clave in seleccion
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Row(Modifier.fillMaxWidth().toggleable(marcada, enabled = !modelo.guardando && !agregada,
                                    role = Role.Checkbox, onValueChange = { incluir ->
                                        seleccion = ArrayList(if (incluir) seleccion + clave else seleccion - clave)
                                    }).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(cancion.titulo, fontWeight = FontWeight.SemiBold)
                                        Text(cancion.artista, style = MaterialTheme.typography.bodySmall)
                                        Text(if (cancion.cancion) "Canción" else "Álbum · añadir todas sus canciones", style = MaterialTheme.typography.labelSmall)
                                        if (agregada) Text("Ya está en la lista", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Checkbox(checked = marcada, onCheckedChange = null)
                                }
                            }
                        }
                    }
                    else -> {
                        lista.descripcion?.let { item { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                        item { Text(cantidadCanciones(modelo.canciones.size), color = MaterialTheme.colorScheme.primary) }
                        if (modelo.esPropia) item {
                            Button(onClick = { seleccion = arrayListOf(); modelo.mostrarSelector(true) },
                                modifier = Modifier.fillMaxWidth()) { Text("Añadir de mis favoritos") }
                        }
                        items(modelo.canciones, key = { it.musicBrainzId }) { cancion ->
                            FilaMusical(cancion.titulo, "", FuentePortada(cancion = cancion.musicBrainzId)) { abrir(cancion.musicBrainzId) }
                        }
                    }
                }
            }
            if (modelo.elegir && !modelo.cargando) {
                val ids = seleccion.filter { clave -> modelo.disponibles.any { "${it.cancion}:${it.id}" == clave && (!it.cancion || modelo.canciones.none { c -> c.musicBrainzId == it.id }) } }
                Button(onClick = { if (ids.isEmpty()) atras() else modelo.agregar(ids) },
                    enabled = !modelo.guardando, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(if (modelo.guardando) "Añadiendo…" else if (ids.isEmpty()) "Ver mi lista" else "Añadir seleccionados (${ids.size})")
                }
            }
        }
    }
}

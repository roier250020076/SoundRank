package com.example.soundrank.ui.social

/**
 * Vistas Compose para feed, reseña completa y perfil público; reciben estado de SocialViewModel.
 * FotoAutor carga avatar con Coil (ic_person si falla); tocar avatar/nombre llama abrirPerfil(usuarioId).
 * TarjetaResena separa el autor del contenido: portada/texto de reseña llaman abrirResena(resenaId).
 * PantallaSocial: Regresar -> volver; Reintentar -> modelo.cargar; Ver canción o álbum -> abrirContenido.
 * Editar mi reseña aparece solo cuando usuarioActual coincide con autor.id y llama editar.
 * Pestañas Reseñas/Favoritos/Listas solo cambian seccion; filas llaman abrirResena, abrirContenido o abrirLista.
 * Portadas musicales: 250 px en tarjetas/filas y 500 px en la reseña completa.
 */

import com.example.soundrank.controlador.viewmodel.SocialViewModel
import com.example.soundrank.ui.componentes.FilaMusical
import com.example.soundrank.ui.componentes.cantidadCanciones
import android.widget.ImageView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.load
import com.example.soundrank.R
import com.example.soundrank.ui.componentes.PortadaMusical
import com.example.soundrank.modelo.repository.*
import java.text.DateFormat
import java.util.Date

@Composable
private fun FotoAutor(autor: AutorPublico, grande: Boolean = false, abrir: (() -> Unit)? = null) {
    val modifier = Modifier.size(if (grande) 80.dp else 48.dp).clip(CircleShape)
    AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
        modifier = if (abrir == null) modifier else modifier.clickable(
            role = Role.Button, onClickLabel = "Ver perfil de ${autor.nombre}", onClick = abrir),
        update = {
            it.contentDescription = "Foto de ${autor.nombre}"
            it.setBackgroundColor(android.graphics.Color.rgb(35, 56, 27))
            it.load(autor.foto) { fallback(R.drawable.ic_person); error(R.drawable.ic_person) }
        })
}

@Composable
private fun AutorResena(autor: AutorPublico, fecha: Long, abrir: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FotoAutor(autor, abrir = { abrir(autor.id) })
        Column(Modifier.weight(1f)) {
            Text(autor.nombre, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { abrir(autor.id) })
            Text("@${autor.username}", color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(fecha)),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun TarjetaResena(publicacion: ResenaPublica, abrirPerfil: (Int) -> Unit, abrir: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AutorResena(publicacion.autor, publicacion.resena.actualizadaEn, abrirPerfil)
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button,
                onClickLabel = "Ver reseña de ${publicacion.contenido.titulo}", onClick = abrir),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PortadaMusical(publicacion.contenido.fuentePortada, Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)))
                Text(publicacion.contenido.titulo, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Text(publicacion.contenido.artista, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${publicacion.resena.puntuacionSobreDiez()}/10",
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                publicacion.resena.texto?.takeIf { it.isNotBlank() }?.let {
                    Text(it, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                Text("Ver reseña", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
internal fun FeedSocial(modelo: SocialViewModel, abrirPerfil: (Int) -> Unit, abrirResena: (Long) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Feed", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        if (modelo.cargando) item { CircularProgressIndicator() }
        if (modelo.error.isNotBlank()) item { EstadoError(modelo) }
        if (!modelo.cargando && modelo.error.isBlank() && modelo.feed.isEmpty()) item {
            Text("Todavía no hay reseñas. Las reseñas que publiquen las cuentas de este dispositivo aparecerán aquí.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(modelo.feed, key = { it.resena.id }) {
            TarjetaResena(it, abrirPerfil) { abrirResena(it.resena.id) }
        }
    }
}

@Composable
private fun EstadoError(modelo: SocialViewModel) {
    Column {
        Text(modelo.error, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = modelo::cargar) { Text("Reintentar") }
    }
}

@Composable
internal fun PantallaSocial(modelo: SocialViewModel, volver: () -> Unit,
    abrirPerfil: (Int) -> Unit, abrirResena: (Long) -> Unit,
    abrirContenido: (Contenido) -> Unit, abrirLista: (Long) -> Unit,
    editar: (ResenaPublica) -> Unit) {
    var seccion by rememberSaveable { mutableStateOf(0) }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = volver) { Icon(painterResource(R.drawable.ic_arrow_back), "Regresar") }
                Text(if (modelo.usuarioId != null) "Perfil" else "Reseña",
                    style = MaterialTheme.typography.titleLarge)
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (modelo.cargando) item { CircularProgressIndicator() }
                if (modelo.error.isNotBlank()) item { EstadoError(modelo) }
                modelo.detalle?.let { detalle ->
                    item { AutorResena(detalle.autor, detalle.resena.actualizadaEn, abrirPerfil) }
                    item {
                        PortadaMusical(detalle.contenido.fuentePortada,
                            Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)), 500)
                    }
                    item { Text(detalle.contenido.titulo, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold) }
                    item { Text(detalle.contenido.artista, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    item { Text("${detalle.resena.puntuacionSobreDiez()}/10",
                        style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
                    item { Text(detalle.resena.texto?.takeIf { it.isNotBlank() } ?: "Reseña sin comentario.",
                        style = MaterialTheme.typography.bodyLarge) }
                    if (detalle.resena.recomienda) item { Text("Recomienda escucharla") }
                    if (detalle.resena.quiereReescuchar) item { Text("Quiere volver a escucharla") }
                    item { OutlinedButton(onClick = { abrirContenido(detalle.contenido) },
                        modifier = Modifier.fillMaxWidth()) { Text("Ver canción o álbum") } }
                    if (modelo.usuarioActual == detalle.autor.id) item {
                        Button(onClick = { editar(detalle) }, modifier = Modifier.fillMaxWidth()) { Text("Editar mi reseña") }
                    }
                }
                modelo.perfil?.let { perfil ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FotoAutor(perfil.autor, grande = true)
                            Text(perfil.autor.nombre, style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold)
                            Text("@${perfil.autor.username}", color = MaterialTheme.colorScheme.primary)
                            if (perfil.autor.biografia.isNotBlank()) Text(perfil.autor.biografia)
                        }
                    }
                    item {
                        SecondaryScrollableTabRow(selectedTabIndex = seccion, edgePadding = 0.dp) {
                            listOf("Reseñas", "Favoritos", "Listas").forEachIndexed { indice, titulo ->
                                Tab(selected = seccion == indice, onClick = { seccion = indice },
                                    text = { Text(titulo) })
                            }
                        }
                    }
                    when (seccion) {
                        0 -> {
                            if (perfil.resenas.isEmpty()) item { Text("Todavía no tiene reseñas.") }
                            items(perfil.resenas, key = { it.resena.id }) {
                                TarjetaResena(it, abrirPerfil) { abrirResena(it.resena.id) }
                            }
                        }
                        1 -> {
                            if (perfil.favoritos.isEmpty()) item { Text("Todavía no tiene favoritos.") }
                            items(perfil.favoritos, key = { "${it.cancion}:${it.id}" }) {
                                FilaMusical(it.titulo, it.artista, it.fuentePortada) { abrirContenido(it) }
                            }
                        }
                        2 -> {
                            if (perfil.listas.isEmpty()) item { Text("Todavía no tiene listas.") }
                            items(perfil.listas, key = { it.lista.id }) {
                                FilaMusical(it.lista.nombre, cantidadCanciones(it.cantidadCanciones), FuentePortada(lista = it.lista.id)) { abrirLista(it.lista.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

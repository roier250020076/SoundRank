package com.example.soundrank.modelo.repository

/**
 * API común de resolución para Portadas.cargar; FuentePortada acepta URL, grupo, release, recording o lista.
 * candidatas delega a CoverResolucion; para una lista recorre canciones en orden hasta la primera con imagen.
 * Lista vacía o sin imagen emite lista vacía para mantener el placeholder musical.
 * alternativa notifica fallo de descarga a CoverResolucion y vuelve a resolver evitando esa imagen temporalmente.
 * Las vistas XML y Compose consumen esta misma ruta, sin lógica HTTP duplicada.
 */

import android.content.Context
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Album
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

data class FuentePortada(val url: String? = null, val grupo: String? = null, val release: String? = null,
    val cancion: String? = null, val lista: Long? = null, val titulo: String? = null,
    val ediciones: List<com.google.gson.JsonObject> = emptyList()) {
    companion object {
        /** Construye fuente preservando URL, release-group, edición seleccionada y título del álbum local. */
        fun deAlbum(album: Album) = FuentePortada(album.portadaUrl, album.musicBrainzId, album.releaseSeleccionadoId, titulo = album.titulo)
    }
}

object PortadasRepository {
    /** Registra error de la imagen y obtiene la siguiente selección disponible para la misma fuente. */
    suspend fun alternativa(context: Context, fuente: FuentePortada, url: String,
        pixeles: Int, estado: Int?): String? {
        CoverResolucion.falloImagen(context, fuente, url, estado)
        return candidatas(context, fuente, pixeles).first().firstOrNull()
    }



    /** Emite URL resuelta; en playlists observa el orden y busca la primera canción con portada. */
    fun candidatas(context: Context, fuente: FuentePortada, pixeles: Int): Flow<List<String>> =
        if (fuente.lista != null) {
            SoundRankDatabase.obtenerInstancia(context).listaCancionDao().observarCancionesOrdenadas(fuente.lista).map { canciones ->
                var url: String? = null
                for (cancion in canciones) {
                    url = CoverResolucion.resolver(context, FuentePortada(cancion = cancion.musicBrainzId, titulo = cancion.titulo), pixeles)
                    if (url != null) break
                }
                listOfNotNull(url)
            }
        } else kotlinx.coroutines.flow.flow { emit(listOfNotNull(CoverResolucion.resolver(context, fuente, pixeles))) }
}

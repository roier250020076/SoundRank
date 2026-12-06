package com.example.soundrank.modelo.repository

/**
 * Importador MusicBrainz llamado por MusicaRepository; convierte JSON en entidades y créditos locales.
 * BusquedaParcial administra búsqueda incremental; tendencias solicita tres álbumes, sin ranking de popularidad.
 * album obtiene release-group y ediciones; cancion obtiene recording, guarda metadatos y conserva releases.
 * Para relacionar pistas consulta release con recordings y usa posiciones reales del medio/track.
 * MusicaRepository realiza escrituras transaccionales; CoverResolucion decide la portada disponible.
 * Este servicio nunca importa calificaciones de MusicBrainz: las puntuaciones pertenecen a usuarios locales.
 */

import com.example.soundrank.modelo.remoto.*
import com.example.soundrank.modelo.entity.*
import com.google.gson.JsonObject

/** Solo metadatos musicales; nunca importa puntuaciones externas. */
class CatalogoRemoto(private val local: MusicaRepository) {
    /** Llamada de búsqueda por endpoint con query, fmt=json y límite; pasa por el regulador MusicBrainz.solicitar. */
    private suspend fun buscar(tipo: String, query: String, limit: Int = 15) = MusicBrainz.solicitar {
        MusicBrainz.api.buscar(tipo, mapOf("query" to query, "fmt" to "json", "limit" to limit.toString()))
    }
    private val busqueda=BusquedaParcial { endpoint,query ->
        try {
            buscar(endpoint,query).also { android.util.Log.d("SoundRankMB","$endpoint elementos="+it.lista(if(endpoint=="release-group") "release-groups" else if(endpoint=="artist") "artists" else "recordings").size) }
        } catch(e: kotlinx.coroutines.CancellationException) { throw e }
        catch(e: Exception) { android.util.Log.e("SoundRankMB","Falló $endpoint",e); throw e }
    }
    /** Entrega el flujo parcial de categorías a MusicaRepository y activitybusqueda. */
    fun observarBusqueda(texto: String)=busqueda.observar(texto)
    /** Consulta primarytype:album y devuelve tres tarjetas de metadatos, sin guardar reseñas externas. */
    suspend fun tendencias(): List<ResultadoBusqueda> = buscar("release-group", "primarytype:album", 3)
        .lista("release-groups").map { ResultadoBusqueda(it.texto("id")!!, it.texto("title").orEmpty(), creditos(it), TipoResultado.ALBUM) }
    /** Compone nombres acreditados y joinphrase, respetando colaboraciones del JSON. */
    private fun creditos(o: JsonObject) = o.lista("artist-credit").joinToString("") { (it.texto("name") ?: it.obj("artist")?.texto("name")).orEmpty() + it.texto("joinphrase").orEmpty() }
    /** Persiste artistas acreditados antes de crear relaciones que los referencian. */
    private suspend fun artistas(o: JsonObject) {
        for (c in o.lista("artist-credit")) c.obj("artist")?.let {
            local.guardarArtista(Artista(it.texto("id")!!, it.texto("name").orEmpty(), System.currentTimeMillis(), pais = it.texto("country")))
        }
    }
    /** Convierte recording JSON en Cancion y CancionArtista; actualizadoEn toma la hora de importación. */
    private suspend fun guardarCancion(o: JsonObject) {
        artistas(o)
        val id = o.texto("id")!!
        local.guardarCancion(Cancion(id, o.texto("title").orEmpty(), System.currentTimeMillis(), o.texto("length")?.toIntOrNull()),
            o.lista("artist-credit").mapIndexedNotNull { i, c -> c.obj("artist")?.let { CancionArtista(id, it.texto("id")!!, i, c.texto("name") ?: it.texto("name").orEmpty(), c.texto("joinphrase").orEmpty()) } })
    }
    /** Consulta release-group con artistas/releases; prepara metadatos y URL candidata que CoverResolucion verificará. */
    suspend fun album(id: String) {
        val o = MusicBrainz.solicitar { MusicBrainz.api.obtener("release-group", id, mapOf("fmt" to "json", "inc" to "artists+releases")) }
        artistas(o)
        val release = o.lista("releases").firstOrNull { it.texto("status") == "Official" } ?: o.lista("releases").firstOrNull()
        local.guardarAlbum(Album(id, o.texto("title").orEmpty(), System.currentTimeMillis(), o.texto("first-release-date"), o.texto("primary-type"),
            "https://coverartarchive.org/release-group/$id/front-250", release?.texto("id")),
            o.lista("artist-credit").mapIndexedNotNull { i,c -> c.obj("artist")?.let { AlbumArtista(id,it.texto("id")!!,i,c.texto("name") ?: it.texto("name").orEmpty(), c.texto("joinphrase").orEmpty()) } })
    }

    /** Importa pistas de la edición del álbum solo cuando el usuario decide añadirlo. */
    suspend fun pistasAlbum(id: String) {
        if (local.obtenerAlbum(id)?.releaseSeleccionadoId == null) album(id)
        val release = requireNotNull(local.obtenerAlbum(id)?.releaseSeleccionadoId) { "El álbum no tiene una edición disponible." }
        val edicion = MusicBrainz.solicitar {
            MusicBrainz.api.obtener("release", release, mapOf("fmt" to "json", "inc" to "recordings+artist-credits"))
        }
        val pistas = mutableListOf<AlbumCancion>()
        for (medio in edicion.lista("media")) for (pista in medio.lista("tracks")) {
            val recording = pista.obj("recording") ?: continue
            val recordingId = recording.texto("id") ?: continue
            val disco = medio.texto("position")?.toIntOrNull() ?: continue
            val posicion = pista.texto("position")?.toIntOrNull() ?: continue
            guardarCancion(recording)
            pistas.add(AlbumCancion(id, release, disco, posicion, recordingId,
                pista.texto("title").orEmpty(), pista.texto("length")?.toIntOrNull()))
        }
        require(pistas.isNotEmpty()) { "MusicBrainz no tiene canciones para esta edición." }
        local.guardarPistas(id, release, pistas)
    }
    /** Importa recording primero y después pistas reales de una edición; conserva la respuesta para resolver portadas. */
    suspend fun cancion(id: String) {
        val o = MusicBrainz.solicitar { MusicBrainz.api.obtener("recording", id, mapOf("fmt" to "json", "inc" to "artists+releases+release-groups")) }
        guardarCancion(o)
        CoverResolucion.conservarRecording(o)
        val release = SeleccionPortada { _, _ -> null }.ordenar(o.lista("releases")).firstOrNull { it.obj("release-group") != null } ?: run { guardarCancion(o); return }
        val group = release.obj("release-group") ?: run { guardarCancion(o); return }
        val albumId = group.texto("id") ?: run { guardarCancion(o); return }
        album(albumId)
        val releaseId = release.texto("id") ?: return
        // Solo la grabación conocida, sin inventar números de pista de la edición.
        val edicion = MusicBrainz.solicitar { MusicBrainz.api.obtener("release", releaseId, mapOf("fmt" to "json", "inc" to "recordings+artist-credits")) }
        val pistas = mutableListOf<AlbumCancion>()
        for (medio in edicion.lista("media")) for (pista in medio.lista("tracks")) {
            val recording = pista.obj("recording") ?: continue
            guardarCancion(recording)
            pistas.add(AlbumCancion(albumId, releaseId, medio.texto("position")?.toIntOrNull() ?: 1,
                pista.texto("position")?.toIntOrNull() ?: continue, recording.texto("id")!!, pista.texto("title").orEmpty(), pista.texto("length")?.toIntOrNull()))
        }
        guardarCancion(o)
        local.guardarPistas(albumId, releaseId, pistas)
        local.obtenerAlbum(albumId)?.let { local.guardarAlbum(it.copy(releaseSeleccionadoId=releaseId)) }
    }
}

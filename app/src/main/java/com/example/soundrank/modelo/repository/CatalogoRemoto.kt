package com.example.soundrank.modelo.repository

import com.example.soundrank.modelo.remoto.*
import com.example.soundrank.modelo.entity.*
import com.google.gson.JsonObject

/** Solo metadatos musicales; nunca importa puntuaciones externas. */
class CatalogoRemoto(private val local: MusicaRepository) {
    private val cache = linkedMapOf<String, Pair<Long, List<ResultadoBusqueda>>>()
    private suspend fun buscar(tipo: String, query: String, limit: Int = 15) = MusicBrainz.solicitar {
        MusicBrainz.api.buscar(tipo, mapOf("query" to query, "fmt" to "json", "limit" to limit.toString()))
    }
    suspend fun buscar(texto: String): List<ResultadoBusqueda> {
        synchronized(cache) { cache[texto]?.takeIf { System.currentTimeMillis() - it.first < 300000 }?.let { return it.second } }
        val literal = texto.filter { it.isLetterOrDigit() || it.isWhitespace() }.trim()
        if (literal.isEmpty()) return emptyList()
        val q = "\"$literal\""
        val canciones = buscar("recording", "recording:$q OR artist:$q").lista("recordings")
        val albumes = buscar("release-group", "releasegroup:$q OR artist:$q").lista("release-groups")
        val artistas = buscar("artist", "artist:$q").lista("artists")
        val resultados = canciones.map { ResultadoBusqueda(it.texto("id")!!, it.texto("title").orEmpty(), creditos(it), TipoResultado.CANCION) } +
            albumes.map { ResultadoBusqueda(it.texto("id")!!, it.texto("title").orEmpty(), creditos(it), TipoResultado.ALBUM) } +
            artistas.map { ResultadoBusqueda(it.texto("id")!!, it.texto("name").orEmpty(), it.texto("country"), TipoResultado.ARTISTA) }
        synchronized(cache) { if (cache.size >= 20) cache.remove(cache.keys.first()); cache[texto] = System.currentTimeMillis() to resultados }
        return resultados
    }
    suspend fun tendencias(): List<ResultadoBusqueda> = buscar("release-group", "primarytype:album", 3)
        .lista("release-groups").map { ResultadoBusqueda(it.texto("id")!!, it.texto("title").orEmpty(), creditos(it), TipoResultado.ALBUM) }
    private fun creditos(o: JsonObject) = o.lista("artist-credit").joinToString("") { (it.texto("name") ?: it.obj("artist")?.texto("name")).orEmpty() + it.texto("joinphrase").orEmpty() }
    private suspend fun artistas(o: JsonObject) {
        for (c in o.lista("artist-credit")) c.obj("artist")?.let {
            local.guardarArtista(Artista(it.texto("id")!!, it.texto("name").orEmpty(), System.currentTimeMillis(), pais = it.texto("country")))
        }
    }
    private suspend fun guardarCancion(o: JsonObject) {
        artistas(o)
        val id = o.texto("id")!!
        local.guardarCancion(Cancion(id, o.texto("title").orEmpty(), System.currentTimeMillis(), o.texto("length")?.toIntOrNull()),
            o.lista("artist-credit").mapIndexedNotNull { i, c -> c.obj("artist")?.let { CancionArtista(id, it.texto("id")!!, i, c.texto("name") ?: it.texto("name").orEmpty(), c.texto("joinphrase").orEmpty()) } })
    }
    suspend fun album(id: String) {
        val o = MusicBrainz.solicitar { MusicBrainz.api.obtener("release-group", id, mapOf("fmt" to "json", "inc" to "artists+releases")) }
        artistas(o)
        val release = o.lista("releases").firstOrNull { it.texto("status") == "Official" } ?: o.lista("releases").firstOrNull()
        local.guardarAlbum(Album(id, o.texto("title").orEmpty(), System.currentTimeMillis(), o.texto("first-release-date"), o.texto("primary-type"),
            "https://coverartarchive.org/release-group/$id/front-250", release?.texto("id")),
            o.lista("artist-credit").mapIndexedNotNull { i,c -> c.obj("artist")?.let { AlbumArtista(id,it.texto("id")!!,i,c.texto("name") ?: it.texto("name").orEmpty(), c.texto("joinphrase").orEmpty()) } })
    }
    suspend fun cancion(id: String) {
        val o = MusicBrainz.solicitar { MusicBrainz.api.obtener("recording", id, mapOf("fmt" to "json", "inc" to "artists+releases+release-groups")) }
        val release = o.lista("releases").firstOrNull { it.obj("release-group") != null } ?: run { guardarCancion(o); return }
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

package com.example.soundrank.modelo.repository

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.util.Locale

/** Catálogo local con metadatos remotos bajo demanda. */
class MusicaRepository(private val db: SoundRankDatabase) {
    private val remoto by lazy { CatalogoRemoto(this) }
    fun observarBusquedaRemota(texto: String) = remoto.observarBusqueda(texto)
    suspend fun buscarRemoto(texto: String) = remoto.buscar(texto)
    suspend fun tendencias() = remoto.tendencias()
    suspend fun relacionado(id: String) = db.albumDao().relacionado(id)
    suspend fun asegurar(id: String, cancion: Boolean) {
        val fecha = if (cancion) obtenerCancion(id)?.actualizadoEn else obtenerAlbum(id)?.actualizadoEn
        if (fecha != null && System.currentTimeMillis() - fecha < 86400000) return
        try { if (cancion) remoto.cancion(id) else remoto.album(id) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { if (fecha == null) throw e }
    }
    /**
     * Busca títulos y artistas acreditados. Los comodines escritos por el usuario
     * se tratan como texto literal. Room vuelve a emitir al cambiar el catálogo.
     */
    fun buscarEnCatalogo(texto: String, limitePorTipo: Int = 100): Flow<List<ResultadoBusqueda>> {
        require(limitePorTipo > 0) { "El límite debe ser positivo" }
        val consulta = texto.trim()
        if (consulta.isEmpty()) return flowOf(emptyList())
        val literal = consulta.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val patron = "%$literal%"
        return combine(
            db.cancionDao().observarResumenes(limitePorTipo, patron),
            db.albumDao().observarResumenes(limitePorTipo, patron),
            db.artistaDao().observarBusqueda(patron, limitePorTipo)
        ) { canciones, albumes, artistas ->
            buildList {
                canciones.forEach {
                    add(ResultadoBusqueda(it.cancion.musicBrainzId, it.cancion.titulo, it.artistas, TipoResultado.CANCION))
                }
                albumes.forEach {
                    add(ResultadoBusqueda(it.album.musicBrainzId, it.album.titulo, it.artistas, TipoResultado.ALBUM))
                }
                artistas.forEach {
                    add(ResultadoBusqueda(it.musicBrainzId, it.nombre, it.pais, TipoResultado.ARTISTA))
                }
            }.sortedWith(compareBy<ResultadoBusqueda> { it.tipo.ordinal }
                .thenBy { it.titulo.lowercase(Locale.ROOT) }.thenBy { it.id })
        }.distinctUntilChanged()
    }

    fun observarAlbumes(limite: Int = 30) =
        db.albumDao().observarResumenes(limiteValido(limite)).distinctUntilChanged()

    fun observarCanciones(limite: Int = 50) =
        db.cancionDao().observarResumenes(limiteValido(limite)).distinctUntilChanged()

    suspend fun obtenerAlbum(id: String) = db.albumDao().porId(id)
    suspend fun obtenerCancion(id: String) = db.cancionDao().porId(id)
    suspend fun obtenerArtista(id: String) = db.artistaDao().porId(id)
    suspend fun buscarAlbumes(texto: String) = db.albumDao().buscar(texto.trim())
    suspend fun buscarCanciones(texto: String) = db.cancionDao().buscar(texto.trim())
    suspend fun buscarArtistas(texto: String) = db.artistaDao().buscar(texto.trim())
    suspend fun pistasDeAlbum(id: String) = db.albumCancionDao().pistasDeEdicionSeleccionada(id)
    suspend fun artistasDeAlbum(id: String) = db.albumArtistaDao().artistas(id)
    suspend fun artistasDeCancion(id: String) = db.cancionArtistaDao().artistas(id)

    suspend fun guardarArtista(artista: Artista) = db.withTransaction {
        if (db.artistaDao().porId(artista.musicBrainzId) == null) db.artistaDao().insertar(artista)
        else db.artistaDao().actualizar(artista)
        Unit
    }

    /** null conserva créditos; una lista vacía los elimina explícitamente. */
    suspend fun guardarAlbum(album: Album, creditos: List<AlbumArtista>? = null) = db.withTransaction {
        require(creditos == null || creditos.all { it.albumId == album.musicBrainzId })
        if (db.albumDao().porId(album.musicBrainzId) == null) db.albumDao().insertar(album)
        else db.albumDao().actualizar(album)
        if (creditos != null) {
            db.albumArtistaDao().eliminarCreditos(album.musicBrainzId)
            db.albumArtistaDao().insertarTodos(creditos)
        }
    }

    suspend fun guardarCancion(cancion: Cancion, creditos: List<CancionArtista>? = null) = db.withTransaction {
        require(creditos == null || creditos.all { it.cancionId == cancion.musicBrainzId })
        if (db.cancionDao().porId(cancion.musicBrainzId) == null) db.cancionDao().insertar(cancion)
        else db.cancionDao().actualizar(cancion)
        if (creditos != null) {
            db.cancionArtistaDao().eliminarCreditos(cancion.musicBrainzId)
            db.cancionArtistaDao().insertarTodos(creditos)
        }
    }

    suspend fun guardarPistas(albumId: String, releaseId: String, pistas: List<AlbumCancion>) =
        db.withTransaction {
            require(pistas.all { it.albumId == albumId && it.releaseId == releaseId })
            db.albumCancionDao().eliminarEdicion(albumId, releaseId)
            db.albumCancionDao().insertarTodos(pistas)
            Unit
        }

    suspend fun eliminarAlbum(album: Album) = db.albumDao().eliminar(album)
    suspend fun eliminarCancion(cancion: Cancion) = db.cancionDao().eliminar(cancion)
    suspend fun eliminarArtista(artista: Artista) = db.artistaDao().eliminar(artista)

    private fun limiteValido(limite: Int): Int {
        require(limite > 0) { "El límite debe ser positivo" }
        return limite
    }
}

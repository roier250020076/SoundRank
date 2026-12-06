package com.example.soundrank.modelo.repository

/**
 * Acceso al catálogo de Room y puerta a CatalogoRemoto para metadatos bajo demanda.
 * asegurar reutiliza metadatos de menos de 24 h o canción con álbum relacionado; si faltan consulta MusicBrainz.
 * Si hay datos locales, un fallo remoto no impide mostrarlos. Las consultas observar* devuelven Flow.
 * guardarAlbum/guardarCancion actualizan sin REPLACE y reemplazan créditos solo si se suministran.
 * Una portada concreta guardada se conserva frente a null o una URL sintética /front.
 * guardarPistas sustituye únicamente las asociaciones de una edición dentro de una transacción.
 */

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.flow.distinctUntilChanged

/** Catálogo local con metadatos remotos bajo demanda. */
class MusicaRepository(private val db: SoundRankDatabase) {
    /** Room es la primera fuente; la red solo se usa si aún no hay pistas de la edición. */
    suspend fun cancionesParaLista(albumId: String): List<String> {
        if (pistasDeAlbum(albumId).isEmpty()) remoto.pistasAlbum(albumId)
        return pistasDeAlbum(albumId).map { it.cancion.musicBrainzId }.distinct()
    }
    private val remoto by lazy { CatalogoRemoto(this) }
    /** Delega a BusquedaParcial mediante CatalogoRemoto; emite categorías a medida que responden. */
    fun observarBusquedaRemota(texto: String) = remoto.observarBusqueda(texto)
    /** Devuelve tres resultados de álbumes MusicBrainz; el endpoint usado no aporta popularidad. */
    suspend fun tendencias() = remoto.tendencias()
    /** Consulta AlbumDao.relacionado usando recording MBID; evita reconstruir una relación local por red. */
    suspend fun relacionado(id: String) = db.albumDao().relacionado(id)
    /** Comprueba frescura/relación local antes de importar; conserva metadatos disponibles ante fallos remotos. */
    suspend fun asegurar(id: String, cancion: Boolean) {
        val fecha = if (cancion) obtenerCancion(id)?.actualizadoEn else obtenerAlbum(id)?.actualizadoEn
        if (fecha != null && System.currentTimeMillis() - fecha < 86400000) return
        if (cancion && relacionado(id) != null) return
        try { if (cancion) remoto.cancion(id) else remoto.album(id) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { if (fecha == null) throw e }
    }
    /** Observa resúmenes del catálogo local con límite positivo y elimina emisiones iguales. */
    fun observarAlbumes(limite: Int = 30) =
        db.albumDao().observarResumenes(limiteValido(limite)).distinctUntilChanged()

    /** Observa canciones locales y promedios para Inicio; Room reemite al cambiar datos. */
    fun observarCanciones(limite: Int = 50) =
        db.cancionDao().observarResumenes(limiteValido(limite)).distinctUntilChanged()

    /** Busca un release-group en Room por su MBID; null si no se ha importado. */
    suspend fun obtenerAlbum(id: String) = db.albumDao().porId(id)
    /** Busca un recording en Room por su MBID; no descarga metadatos por sí solo. */
    suspend fun obtenerCancion(id: String) = db.cancionDao().porId(id)
    /** Lee artista local por MBID; utilizado también por las pruebas de repositorios. */
    suspend fun obtenerArtista(id: String) = db.artistaDao().porId(id)
    /** Obtiene solo pistas de releaseSeleccionadoId con su recording asociado. */
    suspend fun pistasDeAlbum(id: String) = db.albumCancionDao().pistasDeEdicionSeleccionada(id)
    /** JOIN de créditos del álbum a artistas en orden de acreditación. */
    suspend fun artistasDeAlbum(id: String) = db.albumArtistaDao().artistas(id)
    /** JOIN de créditos del recording a artistas en orden de acreditación. */
    suspend fun artistasDeCancion(id: String) = db.cancionArtistaDao().artistas(id)

    /** Inserta si no existe o actualiza sin eliminar referencias de créditos. */
    suspend fun guardarArtista(artista: Artista) = db.withTransaction {
        if (db.artistaDao().porId(artista.musicBrainzId) == null) db.artistaDao().insertar(artista)
        else db.artistaDao().actualizar(artista)
        Unit
    }

    /** null conserva créditos; una lista vacía los elimina explícitamente. */
    /** Guarda metadatos y créditos atómicamente; preserva portada válida y edición previa si faltan en la respuesta. */
    suspend fun guardarAlbum(album: Album, creditos: List<AlbumArtista>? = null) = db.withTransaction {
        require(creditos == null || creditos.all { it.albumId == album.musicBrainzId })
        if (db.albumDao().porId(album.musicBrainzId) == null) db.albumDao().insertar(album)
        else {
            val anterior = requireNotNull(db.albumDao().porId(album.musicBrainzId))
            val url = if (album.portadaUrl.isNullOrBlank() || album.portadaUrl.contains("/front")) anterior.portadaUrl ?: album.portadaUrl else album.portadaUrl
            db.albumDao().actualizar(album.copy(portadaUrl = url, releaseSeleccionadoId = album.releaseSeleccionadoId ?: anterior.releaseSeleccionadoId))
        }
        if (creditos != null) {
            db.albumArtistaDao().eliminarCreditos(album.musicBrainzId)
            db.albumArtistaDao().insertarTodos(creditos)
        }
    }

    /** Guarda recording y créditos atómicamente; null en créditos conserva los existentes. */
    suspend fun guardarCancion(cancion: Cancion, creditos: List<CancionArtista>? = null) = db.withTransaction {
        require(creditos == null || creditos.all { it.cancionId == cancion.musicBrainzId })
        if (db.cancionDao().porId(cancion.musicBrainzId) == null) db.cancionDao().insertar(cancion)
        else db.cancionDao().actualizar(cancion)
        if (creditos != null) {
            db.cancionArtistaDao().eliminarCreditos(cancion.musicBrainzId)
            db.cancionArtistaDao().insertarTodos(creditos)
        }
    }

    /** Verifica que todas las pistas pertenecen al álbum/edición recibidos antes de sustituir sus asociaciones. */
    suspend fun guardarPistas(albumId: String, releaseId: String, pistas: List<AlbumCancion>) =
        db.withTransaction {
            require(pistas.all { it.albumId == albumId && it.releaseId == releaseId })
            db.albumCancionDao().eliminarEdicion(albumId, releaseId)
            db.albumCancionDao().insertarTodos(pistas)
            Unit
        }


    /** Rechaza límites no positivos antes de ejecutar SQL. */
    private fun limiteValido(limite: Int): Int {
        require(limite > 0) { "El límite debe ser positivo" }
        return limite
    }
}

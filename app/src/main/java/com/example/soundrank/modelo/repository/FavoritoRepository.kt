package com.example.soundrank.modelo.repository

/**
 * Gestiona FavoritoDao para la cuenta Room recibida, sin consultar MusicBrainz.
 * marcarCancion/marcarAlbum comprueban existencia dentro de transacción y no duplican ni reemplazan filas.
 * quitar* elimina solo el favorito del usuario/contenido, nunca la canción, álbum ni reseña.
 * observarPorUsuario actualiza Perfil, Biblioteca y el selector de canciones de una playlist.
 */

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Favorito
import kotlinx.coroutines.flow.distinctUntilChanged

class FavoritoRepository(private val db: SoundRankDatabase) {
    private val dao = db.favoritoDao()

    /** Fuente directa del selector de playlists, ligada a los favoritos guardados en Room. */
    fun observarCanciones(usuarioId: Int) = dao.observarCanciones(usuarioId).distinctUntilChanged()

    /** Flow para Perfil/Biblioteca/selector de playlist, ordenado por creación descendente. */
    fun observarPorUsuario(usuarioId: Int) = dao.observarPorUsuario(usuarioId).distinctUntilChanged()
    /** Lee favoritos una sola vez para operaciones de repositorios y pruebas. */
    suspend fun porUsuario(usuarioId: Int) = dao.porUsuario(usuarioId)
    /** Comprueba la pareja usuario Room/recording sin crear registros. */
    suspend fun esCancionFavorita(usuarioId: Int, id: String) = dao.esCancionFavorita(usuarioId, id)
    /** Comprueba la pareja usuario Room/release-group sin crear registros. */
    suspend fun esAlbumFavorito(usuarioId: Int, id: String) = dao.esAlbumFavorito(usuarioId, id)

    /** Devuelve false si ya estaba marcado; nunca reemplaza su registro original. */
    /** Inserción idempotente dentro de transacción; devuelve false si ya existía. */
    suspend fun marcarCancion(usuarioId: Int, id: String, fecha: Long = System.currentTimeMillis()): Boolean =
        db.withTransaction {
            if (dao.esCancionFavorita(usuarioId, id)) return@withTransaction false
            dao.insertar(Favorito(usuarioId = usuarioId, creadoEn = fecha, cancionId = id))
            true
        }

    /** Inserción idempotente de favorito de álbum; conserva fecha anterior si ya existía. */
    suspend fun marcarAlbum(usuarioId: Int, id: String, fecha: Long = System.currentTimeMillis()): Boolean =
        db.withTransaction {
            if (dao.esAlbumFavorito(usuarioId, id)) return@withTransaction false
            dao.insertar(Favorito(usuarioId = usuarioId, creadoEn = fecha, albumId = id))
            true
        }

    /** Desmarca solo esta grabación para este usuario. */
    suspend fun quitarCancion(usuarioId: Int, id: String) = dao.quitarCancion(usuarioId, id)
    /** Desmarca solo este álbum para este usuario. */
    suspend fun quitarAlbum(usuarioId: Int, id: String) = dao.quitarAlbum(usuarioId, id)
}

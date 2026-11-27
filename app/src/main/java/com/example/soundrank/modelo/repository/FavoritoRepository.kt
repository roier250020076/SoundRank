package com.example.soundrank.modelo.repository

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Favorito
import kotlinx.coroutines.flow.distinctUntilChanged

class FavoritoRepository(private val db: SoundRankDatabase) {
    private val dao = db.favoritoDao()

    fun observarPorUsuario(usuarioId: Int) = dao.observarPorUsuario(usuarioId).distinctUntilChanged()
    suspend fun porUsuario(usuarioId: Int) = dao.porUsuario(usuarioId)
    suspend fun esCancionFavorita(usuarioId: Int, id: String) = dao.esCancionFavorita(usuarioId, id)
    suspend fun esAlbumFavorito(usuarioId: Int, id: String) = dao.esAlbumFavorito(usuarioId, id)

    /** Devuelve false si ya estaba marcado; nunca reemplaza su registro original. */
    suspend fun marcarCancion(usuarioId: Int, id: String, fecha: Long = System.currentTimeMillis()): Boolean =
        db.withTransaction {
            if (dao.esCancionFavorita(usuarioId, id)) return@withTransaction false
            dao.insertar(Favorito(usuarioId = usuarioId, creadoEn = fecha, cancionId = id))
            true
        }

    suspend fun marcarAlbum(usuarioId: Int, id: String, fecha: Long = System.currentTimeMillis()): Boolean =
        db.withTransaction {
            if (dao.esAlbumFavorito(usuarioId, id)) return@withTransaction false
            dao.insertar(Favorito(usuarioId = usuarioId, creadoEn = fecha, albumId = id))
            true
        }

    suspend fun quitarCancion(usuarioId: Int, id: String) = dao.quitarCancion(usuarioId, id)
    suspend fun quitarAlbum(usuarioId: Int, id: String) = dao.quitarAlbum(usuarioId, id)
}

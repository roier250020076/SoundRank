package com.example.soundrank.modelo.database.dao

/**
 * favoritos; FavoritoRepository marca/quita por usuario y destino. observarPorUsuario ordena por creación descendente; EXISTS devuelve estado del corazón.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritoDao : CrudDao<Favorito> {
    @Query("SELECT * FROM favoritos WHERE usuarioId = :usuarioId ORDER BY creadoEn DESC, id DESC")
    fun observarPorUsuario(usuarioId: Int): Flow<List<Favorito>>

    @Query("SELECT * FROM favoritos WHERE id = :id")
    suspend fun porId(id: Long): Favorito?

    @Query("SELECT * FROM favoritos ORDER BY id")
    suspend fun todos(): List<Favorito>

    @Query("SELECT * FROM favoritos WHERE usuarioId = :usuarioId ORDER BY creadoEn DESC, id DESC")
    suspend fun porUsuario(usuarioId: Int): List<Favorito>

    @Query("SELECT EXISTS(SELECT 1 FROM favoritos WHERE usuarioId = :usuarioId AND albumId = :albumId)")
    suspend fun esAlbumFavorito(usuarioId: Int, albumId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favoritos WHERE usuarioId = :usuarioId AND cancionId = :cancionId)")
    suspend fun esCancionFavorita(usuarioId: Int, cancionId: String): Boolean

    @Query("DELETE FROM favoritos WHERE usuarioId = :usuarioId AND albumId = :albumId")
    suspend fun quitarAlbum(usuarioId: Int, albumId: String): Int

    @Query("DELETE FROM favoritos WHERE usuarioId = :usuarioId AND cancionId = :cancionId")
    suspend fun quitarCancion(usuarioId: Int, cancionId: String): Int
}

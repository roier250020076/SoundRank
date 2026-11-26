package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface ResenaDao : CrudDao<Resena> {
    @Query("SELECT * FROM resenas WHERE id = :id")
    suspend fun porId(id: Long): Resena?

    @Query("SELECT * FROM resenas ORDER BY id")
    suspend fun todos(): List<Resena>

    @Query("SELECT * FROM resenas WHERE usuarioId = :usuarioId ORDER BY creadaEn DESC, id DESC")
    suspend fun porUsuario(usuarioId: Int): List<Resena>

    @Query("SELECT * FROM resenas WHERE albumId = :albumId ORDER BY creadaEn DESC, id DESC")
    suspend fun porAlbum(albumId: String): List<Resena>

    @Query("SELECT * FROM resenas WHERE cancionId = :cancionId ORDER BY creadaEn DESC, id DESC")
    suspend fun porCancion(cancionId: String): List<Resena>

    @Query("SELECT * FROM resenas WHERE usuarioId = :usuarioId AND albumId = :albumId")
    suspend fun deUsuarioEnAlbum(usuarioId: Int, albumId: String): Resena?

    @Query("SELECT * FROM resenas WHERE usuarioId = :usuarioId AND cancionId = :cancionId")
    suspend fun deUsuarioEnCancion(usuarioId: Int, cancionId: String): Resena?

    @Query("SELECT AVG(puntuacion) / 10.0 FROM resenas WHERE albumId = :albumId")
    suspend fun promedioAlbumSobreDiez(albumId: String): Double?

    @Query("SELECT AVG(puntuacion) / 10.0 FROM resenas WHERE cancionId = :cancionId")
    suspend fun promedioCancionSobreDiez(cancionId: String): Double?
}

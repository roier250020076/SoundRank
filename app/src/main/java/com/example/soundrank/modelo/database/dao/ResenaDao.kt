package com.example.soundrank.modelo.database.dao

/**
 * resenas; ResenaRepository consulta y calcula promedios locales. observarRecientes une usuarios y título, ordena por actualización/ID descendente para Inicio y Feed.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.database.relaciones.ResenaResumen
import kotlinx.coroutines.flow.Flow

@Dao
interface ResenaDao : CrudDao<Resena> {
    @Query("SELECT * FROM resenas WHERE id = :id")
    fun observar(id: Long): Flow<Resena?>

    @Query("""
        SELECT r.*, u.nombre AS autor,
            COALESCE(a.titulo, c.titulo) AS tituloContenido
        FROM resenas r
        JOIN usuarios u ON u.id = r.usuarioId
        LEFT JOIN albumes a ON a.musicBrainzId = r.albumId
        LEFT JOIN canciones c ON c.musicBrainzId = r.cancionId
        ORDER BY r.actualizadaEn DESC, r.id DESC LIMIT :limite
    """)
    fun observarRecientes(limite: Int): Flow<List<ResenaResumen>>

    @Query("SELECT * FROM resenas WHERE usuarioId = :usuarioId ORDER BY actualizadaEn DESC, id DESC")
    fun observarPorUsuario(usuarioId: Int): Flow<List<Resena>>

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

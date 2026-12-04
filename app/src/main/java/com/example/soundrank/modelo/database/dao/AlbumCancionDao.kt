package com.example.soundrank.modelo.database.dao

/**
 * album_cancion; MusicaRepository y CoverResolucion leen/escriben pistas por edición. pistasDeEdicionSeleccionada respeta Album.releaseSeleccionadoId, no mezcla ediciones.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

import com.example.soundrank.modelo.database.relaciones.PistaConCancion

@Dao
interface AlbumCancionDao : CrudDao<AlbumCancion> {
    @Query("SELECT * FROM album_cancion WHERE albumId = :albumId AND releaseId = :releaseId ORDER BY numeroDisco, posicion")
    suspend fun porEdicion(albumId: String, releaseId: String): List<AlbumCancion>

    @Transaction
    @Query("SELECT * FROM album_cancion WHERE albumId = :albumId AND releaseId = :releaseId ORDER BY numeroDisco, posicion")
    suspend fun pistasConCanciones(albumId: String, releaseId: String): List<PistaConCancion>

    @Transaction
    @Query("SELECT ac.* FROM album_cancion ac INNER JOIN albumes a ON a.musicBrainzId = ac.albumId AND a.releaseSeleccionadoId = ac.releaseId WHERE ac.albumId = :albumId ORDER BY ac.numeroDisco, ac.posicion")
    suspend fun pistasDeEdicionSeleccionada(albumId: String): List<PistaConCancion>

    @Query("SELECT a.* FROM albumes a INNER JOIN album_cancion ac ON a.musicBrainzId = ac.albumId WHERE ac.cancionId = :cancionId GROUP BY a.musicBrainzId ORDER BY a.titulo, a.musicBrainzId")
    suspend fun albumesDeCancion(cancionId: String): List<Album>

    @Query("DELETE FROM album_cancion WHERE albumId = :albumId AND releaseId = :releaseId")
    suspend fun eliminarEdicion(albumId: String, releaseId: String): Int
}

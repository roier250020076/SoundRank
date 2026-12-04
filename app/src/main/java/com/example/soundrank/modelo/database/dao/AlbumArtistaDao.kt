package com.example.soundrank.modelo.database.dao

/**
 * album_artista; MusicaRepository reemplaza créditos en transacción. artistas hace JOIN con artistas, ordenado por ordenCredito; eliminarCreditos borra enlaces, no artistas.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface AlbumArtistaDao : CrudDao<AlbumArtista> {
    @Query("SELECT * FROM album_artista WHERE albumId = :id ORDER BY ordenCredito")
    suspend fun creditos(id: String): List<AlbumArtista>

    @Query("SELECT a.* FROM artistas a INNER JOIN album_artista credito ON a.musicBrainzId = credito.artistaId WHERE credito.albumId = :id ORDER BY credito.ordenCredito")
    suspend fun artistas(id: String): List<Artista>

    @Query("DELETE FROM album_artista WHERE albumId = :id")
    suspend fun eliminarCreditos(id: String): Int
}

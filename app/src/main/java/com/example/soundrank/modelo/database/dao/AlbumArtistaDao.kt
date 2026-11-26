package com.example.soundrank.modelo.database.dao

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

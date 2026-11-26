package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface AlbumDao : CrudDao<Album> {
    @Query("SELECT * FROM albumes WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Album?

    @Query("SELECT * FROM albumes ORDER BY titulo, musicBrainzId")
    suspend fun todos(): List<Album>

    @Query("SELECT * FROM albumes WHERE titulo LIKE '%' || :texto || '%' ORDER BY titulo, musicBrainzId")
    suspend fun buscar(texto: String): List<Album>

    @Query("SELECT a.* FROM albumes a INNER JOIN album_artista aa ON a.musicBrainzId = aa.albumId WHERE aa.artistaId = :artistaId GROUP BY a.musicBrainzId ORDER BY a.titulo, a.musicBrainzId")
    suspend fun porArtista(artistaId: String): List<Album>
}

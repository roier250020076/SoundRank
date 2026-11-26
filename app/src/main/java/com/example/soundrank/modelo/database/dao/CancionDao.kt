package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface CancionDao : CrudDao<Cancion> {
    @Query("SELECT * FROM canciones WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Cancion?

    @Query("SELECT * FROM canciones ORDER BY titulo, musicBrainzId")
    suspend fun todos(): List<Cancion>

    @Query("SELECT * FROM canciones WHERE titulo LIKE '%' || :texto || '%' ORDER BY titulo, musicBrainzId")
    suspend fun buscar(texto: String): List<Cancion>

    @Query("SELECT c.* FROM canciones c INNER JOIN cancion_artista ca ON c.musicBrainzId = ca.cancionId WHERE ca.artistaId = :artistaId GROUP BY c.musicBrainzId ORDER BY c.titulo, c.musicBrainzId")
    suspend fun porArtista(artistaId: String): List<Cancion>
}

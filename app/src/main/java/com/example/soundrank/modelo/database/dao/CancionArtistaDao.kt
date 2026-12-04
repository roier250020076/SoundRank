package com.example.soundrank.modelo.database.dao

/**
 * cancion_artista; MusicaRepository guarda créditos de recording. artistas resuelve nombres en orden; eliminarCreditos elimina asociaciones para renovarlas.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface CancionArtistaDao : CrudDao<CancionArtista> {
    @Query("SELECT * FROM cancion_artista WHERE cancionId = :id ORDER BY ordenCredito")
    suspend fun creditos(id: String): List<CancionArtista>

    @Query("SELECT a.* FROM artistas a INNER JOIN cancion_artista credito ON a.musicBrainzId = credito.artistaId WHERE credito.cancionId = :id ORDER BY credito.ordenCredito")
    suspend fun artistas(id: String): List<Artista>

    @Query("DELETE FROM cancion_artista WHERE cancionId = :id")
    suspend fun eliminarCreditos(id: String): Int
}

package com.example.soundrank.modelo.database.dao

/**
 * canciones; MusicaRepository obtiene/observa recordings. observarResumenes une créditos y calcula promedio de reseñas locales /10, con filtro de título/artista y límite.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.database.relaciones.CancionResumen
import kotlinx.coroutines.flow.Flow

@Dao
interface CancionDao : CrudDao<Cancion> {
    @Query("""
        SELECT c.*,
            (SELECT GROUP_CONCAT(nombre, ', ') FROM (
                SELECT artista.nombre AS nombre
                FROM cancion_artista credito
                JOIN artistas artista ON artista.musicBrainzId = credito.artistaId
                WHERE credito.cancionId = c.musicBrainzId
                ORDER BY credito.ordenCredito
            )) AS artistas,
            (SELECT AVG(r.puntuacion) / 10.0 FROM resenas r
                WHERE r.cancionId = c.musicBrainzId) AS promedioSobreDiez
        FROM canciones c
        WHERE c.titulo LIKE :patron ESCAPE '\'
            OR EXISTS (
                SELECT 1 FROM cancion_artista cc
                JOIN artistas ar ON ar.musicBrainzId = cc.artistaId
                WHERE cc.cancionId = c.musicBrainzId
                    AND (ar.nombre LIKE :patron ESCAPE '\' OR cc.nombreAcreditado LIKE :patron ESCAPE '\')
            )
        ORDER BY c.actualizadoEn DESC, c.musicBrainzId LIMIT :limite
    """)
    fun observarResumenes(limite: Int, patron: String = "%"): Flow<List<CancionResumen>>

    @Query("SELECT * FROM canciones WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Cancion?

    @Query("SELECT * FROM canciones ORDER BY titulo, musicBrainzId")
    suspend fun todos(): List<Cancion>

    @Query("SELECT * FROM canciones WHERE titulo LIKE '%' || :texto || '%' ORDER BY titulo, musicBrainzId")
    suspend fun buscar(texto: String): List<Cancion>

    @Query("SELECT c.* FROM canciones c INNER JOIN cancion_artista ca ON c.musicBrainzId = ca.cancionId WHERE ca.artistaId = :artistaId GROUP BY c.musicBrainzId ORDER BY c.titulo, c.musicBrainzId")
    suspend fun porArtista(artistaId: String): List<Cancion>
}

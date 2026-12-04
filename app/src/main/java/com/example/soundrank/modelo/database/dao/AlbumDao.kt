package com.example.soundrank.modelo.database.dao

/**
 * albumes; MusicaRepository consulta metadatos y CoverResolucion guarda portada/release. relacionado cruza album_cancion; observarResumenes incorpora créditos ordenados para Inicio.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.database.relaciones.AlbumResumen
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao : CrudDao<Album> {
    @Query("UPDATE albumes SET portadaUrl = :url, releaseSeleccionadoId = COALESCE(:release, releaseSeleccionadoId) WHERE musicBrainzId = :id")
    suspend fun guardarPortada(id: String, url: String, release: String?)

    @Query("""
        SELECT a.*,
            (SELECT GROUP_CONCAT(nombre, ', ') FROM (
                SELECT artista.nombre AS nombre
                FROM album_artista credito
                JOIN artistas artista ON artista.musicBrainzId = credito.artistaId
                WHERE credito.albumId = a.musicBrainzId
                ORDER BY credito.ordenCredito
            )) AS artistas
        FROM albumes a
        WHERE a.titulo LIKE :patron ESCAPE '\'
            OR EXISTS (
                SELECT 1 FROM album_artista ac
                JOIN artistas ar ON ar.musicBrainzId = ac.artistaId
                WHERE ac.albumId = a.musicBrainzId
                    AND (ar.nombre LIKE :patron ESCAPE '\' OR ac.nombreAcreditado LIKE :patron ESCAPE '\')
            )
        ORDER BY a.actualizadoEn DESC, a.musicBrainzId LIMIT :limite
    """)
    fun observarResumenes(limite: Int, patron: String = "%"): Flow<List<AlbumResumen>>

    @Query("SELECT a.* FROM albumes a JOIN album_cancion ac ON ac.albumId = a.musicBrainzId WHERE ac.cancionId = :id ORDER BY a.fechaLanzamiento, a.musicBrainzId LIMIT 1")
    suspend fun relacionado(id: String): Album?

    @Query("SELECT * FROM albumes WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Album?

    @Query("SELECT * FROM albumes ORDER BY titulo, musicBrainzId")
    suspend fun todos(): List<Album>

    @Query("SELECT * FROM albumes WHERE titulo LIKE '%' || :texto || '%' ORDER BY titulo, musicBrainzId")
    suspend fun buscar(texto: String): List<Album>

    @Query("SELECT a.* FROM albumes a INNER JOIN album_artista aa ON a.musicBrainzId = aa.albumId WHERE aa.artistaId = :artistaId GROUP BY a.musicBrainzId ORDER BY a.titulo, a.musicBrainzId")
    suspend fun porArtista(artistaId: String): List<Album>
}

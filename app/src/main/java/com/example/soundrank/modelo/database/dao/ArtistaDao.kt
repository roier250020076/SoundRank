package com.example.soundrank.modelo.database.dao

/**
 * artistas; MusicaRepository consulta por MBID/nombre. Las búsquedas locales por nombre se verifican también en las pruebas de persistencia.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface ArtistaDao : CrudDao<Artista> {
    @Query("SELECT * FROM artistas WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Artista?

    @Query("SELECT * FROM artistas ORDER BY nombre, musicBrainzId")
    suspend fun todos(): List<Artista>

    @Query("SELECT * FROM artistas WHERE nombre LIKE '%' || :texto || '%' ORDER BY nombre, musicBrainzId")
    suspend fun buscar(texto: String): List<Artista>
}

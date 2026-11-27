package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtistaDao : CrudDao<Artista> {
    @Query("""
        SELECT * FROM artistas WHERE nombre LIKE :patron ESCAPE '\'
        ORDER BY nombre COLLATE NOCASE, musicBrainzId LIMIT :limite
    """)
    fun observarBusqueda(patron: String, limite: Int): Flow<List<Artista>>

    @Query("SELECT * FROM artistas WHERE musicBrainzId = :id")
    suspend fun porId(id: String): Artista?

    @Query("SELECT * FROM artistas ORDER BY nombre, musicBrainzId")
    suspend fun todos(): List<Artista>

    @Query("SELECT * FROM artistas WHERE nombre LIKE '%' || :texto || '%' ORDER BY nombre, musicBrainzId")
    suspend fun buscar(texto: String): List<Artista>
}

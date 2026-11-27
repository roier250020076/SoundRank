package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.database.relaciones.ListaResumen
import kotlinx.coroutines.flow.Flow

@Dao
interface ListaDao : CrudDao<Lista> {
    @Query("""
        SELECT l.*, (SELECT COUNT(*) FROM lista_cancion lc WHERE lc.listaId = l.id) AS cantidadCanciones
        FROM listas l WHERE l.usuarioId = :usuarioId ORDER BY l.actualizadaEn DESC, l.id DESC
    """)
    fun observarPorUsuario(usuarioId: Int): Flow<List<ListaResumen>>

    @Query("SELECT * FROM listas WHERE id = :id")
    suspend fun porId(id: Long): Lista?

    @Query("SELECT * FROM listas ORDER BY id")
    suspend fun todos(): List<Lista>

    @Query("SELECT * FROM listas WHERE usuarioId = :usuarioId ORDER BY creadaEn DESC, id DESC")
    suspend fun porUsuario(usuarioId: Int): List<Lista>
}

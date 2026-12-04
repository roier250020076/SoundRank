package com.example.soundrank.modelo.database.dao

/**
 * listas; ListaRepository consulta por propietario. observarPorUsuario añade cantidad mediante subconsulta lista_cancion y ordena por actualización descendente.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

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

package com.example.soundrank.modelo.database.dao

/**
 * Operaciones comunes heredadas por los DAO: insertar/insertarTodos devuelven IDs, actualizar/eliminar cantidad de filas afectadas. ABORT mantiene integridad ante conflictos; no se usa REPLACE.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

/**
 * INSERT aborta ante duplicados. UPDATE conserva el ID y las relaciones.
 * Nunca usamos REPLACE: SQLite podría borrar filas referenciadas.
 * Las llamadas suspend se ejecutan fuera del hilo principal mediante Room.
 */
interface CrudDao<T> {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(entidad: T): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarTodos(entidades: List<T>): List<Long>

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun actualizar(entidad: T): Int

    @Delete
    suspend fun eliminar(entidad: T): Int
}

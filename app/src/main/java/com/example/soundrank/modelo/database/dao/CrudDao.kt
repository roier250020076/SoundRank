package com.example.soundrank.modelo.database.dao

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

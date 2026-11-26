package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface ListaDao : CrudDao<Lista> {
    @Query("SELECT * FROM listas WHERE id = :id")
    suspend fun porId(id: Long): Lista?

    @Query("SELECT * FROM listas ORDER BY id")
    suspend fun todos(): List<Lista>

    @Query("SELECT * FROM listas WHERE usuarioId = :usuarioId ORDER BY creadaEn DESC, id DESC")
    suspend fun porUsuario(usuarioId: Int): List<Lista>
}

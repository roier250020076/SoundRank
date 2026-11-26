package com.example.soundrank.modelo.database.dao

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface UsuarioDao : CrudDao<Usuario> {
    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun porId(id: Int): Usuario?

    @Query("SELECT * FROM usuarios ORDER BY id")
    suspend fun todos(): List<Usuario>

    @Query("SELECT * FROM usuarios WHERE username = :username LIMIT 1")
    suspend fun porUsername(username: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun porEmail(email: String): Usuario?
}

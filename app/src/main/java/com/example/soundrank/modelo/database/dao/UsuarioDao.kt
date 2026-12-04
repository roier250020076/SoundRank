package com.example.soundrank.modelo.database.dao

/**
 * usuarios de Room; SesionRepository busca username/email y SocialRepository obtiene autor. No valida contraseñas ni consulta la tabla homónima de BaseDatos.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*

@Dao
interface UsuarioDao : CrudDao<Usuario> {
    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observar(id: Int): kotlinx.coroutines.flow.Flow<Usuario?>

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun porId(id: Int): Usuario?

    @Query("SELECT * FROM usuarios ORDER BY id")
    suspend fun todos(): List<Usuario>

    @Query("SELECT * FROM usuarios WHERE username = :username LIMIT 1")
    suspend fun porUsername(username: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun porEmail(email: String): Usuario?
}

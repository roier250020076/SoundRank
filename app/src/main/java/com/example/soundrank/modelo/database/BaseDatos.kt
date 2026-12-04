package com.example.soundrank.modelo.database

/**
 * SQLiteOpenHelper del login: archivo soundrank.db, versión 2, tabla usuarios con User.
 * activityregistro llama insertarUsuario/existe*; activitylogin llama login con usuario o correo y contraseña.
 * idPorCuenta es usado por SocialRepository para enlazar el perfil local con Usuario de Room.
 * Consultas parametrizadas con ?: valores no se concatenan al SQL. Cursor.use libera cada cursor.
 * Implementación actual guarda password como texto y onUpgrade recrea la tabla; comentar no cambia ese esquema.
 * No es la base musical: SoundRankDatabase abre otro archivo y usa IDs independientes.
 */

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.soundrank.modelo.entity.User

// Base de datos local (SQLite) donde se guardan los usuarios
class BaseDatos(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_BD, null, VERSION_BD) {

    // Se ejecuta solo la primera vez: crea la tabla
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLA_USUARIOS (" +
                "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COL_NOMBRE TEXT NOT NULL, " +
                "$COL_USERNAME TEXT UNIQUE NOT NULL, " +
                "$COL_EMAIL TEXT UNIQUE NOT NULL, " +
                "$COL_PASSWORD TEXT NOT NULL)"
        )
    }

    // Si cambias VERSION_BD, borra la tabla y la vuelve a crear
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLA_USUARIOS")
        onCreate(db)
    }

    // Registro: devuelve true si se insertó (false si el usuario o correo ya existen)
    fun insertarUsuario(user: User): Boolean {
        val valores = ContentValues().apply {
            put(COL_NOMBRE, user.nombre)
            put(COL_USERNAME, user.username)
            put(COL_EMAIL, user.email)
            put(COL_PASSWORD, user.password)
        }
        return writableDatabase.insert(TABLA_USUARIOS, null, valores) != -1L
    }

    // Registro: revisa si ya hay alguien con ese usuario
    fun existeUsername(username: String): Boolean =
        existe("$COL_USERNAME = ?", arrayOf(username))

    // Registro: revisa si ya hay alguien con ese correo
    fun existeEmail(email: String): Boolean =
        existe("$COL_EMAIL = ?", arrayOf(email))

    // Login: acepta el usuario O el correo, más la contraseña.
    // Devuelve el usuario si coinciden, o null si no
    fun login(usuarioOCorreo: String, password: String): User? {
        readableDatabase.query(
            TABLA_USUARIOS,
            null, // todas las columnas
            "($COL_USERNAME = ? OR $COL_EMAIL = ?) AND $COL_PASSWORD = ?",
            arrayOf(usuarioOCorreo, usuarioOCorreo, password),
            null, null, null
        ).use { cursor ->
            return if (cursor.moveToFirst()) leerUsuario(cursor) else null
        }
    }

    /** SocialRepository usa username y email para recuperar el ID de login y leer PerfilLocal correcto. */
    fun idPorCuenta(username: String, email: String): Int? =
        readableDatabase.query(TABLA_USUARIOS, arrayOf(COL_ID),
            "$COL_USERNAME = ? AND $COL_EMAIL = ?", arrayOf(username, email), null, null, null)
            .use { if (it.moveToFirst()) it.getInt(0) else null }

    /** Consulta parametrizada compartida por validaciones de usuario/correo; cierra cursor automáticamente. */
    private fun existe(where: String, args: Array<String>): Boolean =
        readableDatabase.query(TABLA_USUARIOS, arrayOf(COL_ID), where, args, null, null, null)
            .use { it.moveToFirst() }

    // Convierte la fila actual del cursor en un objeto User
    private fun leerUsuario(cursor: Cursor) = User(
        id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
        nombre = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOMBRE)),
        username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
        email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
        password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
    )

    companion object {
        private const val NOMBRE_BD = "soundrank.db"
        private const val VERSION_BD = 2 // v2: se agregaron nombre y email

        const val TABLA_USUARIOS = "usuarios"
        const val COL_ID = "id"
        const val COL_NOMBRE = "nombre"
        const val COL_USERNAME = "username"
        const val COL_EMAIL = "email"
        const val COL_PASSWORD = "password"
    }
}

package com.example.soundrank.modelo.database

import android.content.ContentValues
import android.content.Context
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
                "$COL_USERNAME TEXT UNIQUE NOT NULL, " +
                "$COL_PASSWORD TEXT NOT NULL)"
        )
    }

    // Si cambias VERSION_BD, borra la tabla y la vuelve a crear
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLA_USUARIOS")
        onCreate(db)
    }

    // Registro: devuelve true si se insertó (false si el usuario ya existe)
    fun insertarUsuario(user: User): Boolean {
        val valores = ContentValues().apply {
            put(COL_USERNAME, user.username)
            put(COL_PASSWORD, user.password)
        }
        return writableDatabase.insert(TABLA_USUARIOS, null, valores) != -1L
    }

    // Login: devuelve el usuario si el nombre y la contraseña coinciden, o null si no
    fun login(username: String, password: String): User? {
        readableDatabase.query(
            TABLA_USUARIOS,
            arrayOf(COL_ID, COL_USERNAME, COL_PASSWORD),
            "$COL_USERNAME = ? AND $COL_PASSWORD = ?",
            arrayOf(username, password),
            null, null, null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return User(
                id = cursor.getInt(0),
                username = cursor.getString(1),
                password = cursor.getString(2)
            )
        }
    }

    companion object {
        private const val NOMBRE_BD = "soundrank.db"
        private const val VERSION_BD = 1

        const val TABLA_USUARIOS = "usuarios"
        const val COL_ID = "id"
        const val COL_USERNAME = "username"
        const val COL_PASSWORD = "password"
    }
}

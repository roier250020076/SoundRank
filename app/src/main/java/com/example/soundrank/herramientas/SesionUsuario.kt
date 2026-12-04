package com.example.soundrank.herramientas

/**
 * SharedPreferences sesion_usuario: identidad autenticada por BaseDatos.login.
 * iniciar guarda ID del login, nombre, username y correo; no persiste la contraseña en preferencias.
 * cerrar limpia esta identidad, no borra bases ni perfil. SesionRepository enlaza después con Usuario de Room.
 */

import android.content.Context
import com.example.soundrank.modelo.entity.User

/** Identidad autenticada; no guarda contraseñas. */
class SesionUsuario(context: Context) {
    private val preferencias = context.getSharedPreferences("sesion_usuario", Context.MODE_PRIVATE)
    val id: Int? get() = preferencias.getInt("id", 0).takeIf { it > 0 }
    val nombre get() = preferencias.getString("nombre", "").orEmpty()
    val username get() = preferencias.getString("username", "").orEmpty()

    val email get() = preferencias.getString("email", "").orEmpty()

    fun cerrar() {
        preferencias.edit().clear().apply()
    }

    fun iniciar(usuario: User) {
        preferencias.edit().clear().putInt("id", usuario.id)
            .putString("nombre", usuario.nombre).putString("username", usuario.username).putString("email", usuario.email).apply()
    }
}

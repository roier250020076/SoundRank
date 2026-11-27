package com.example.soundrank.herramientas

import android.content.Context

/** Preferencias por ID de cuenta. No modifica los datos registrados del login. */
class PerfilLocal(context: Context, val usuarioId: Int, private val nombreRegistrado: String) {
    init { require(usuarioId > 0) }
    // No importar las preferencias antiguas compartidas entre cuentas.
    private val preferencias = context.getSharedPreferences("perfil_usuario_$usuarioId", Context.MODE_PRIVATE)
    val nombre get() = preferencias.getString("nombre", nombreRegistrado).orEmpty()
    val biografia get() = preferencias.getString("biografia", "").orEmpty()

    fun guardar(nombre: String, biografia: String): Boolean =
        preferencias.edit().putString("nombre", nombre).putString("biografia", biografia)
            .commit()
}

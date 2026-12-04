package com.example.soundrank.modelo.entity

/**
 * Objeto del SQLite de autenticación soundrank.db, sin anotaciones Room. BaseDatos construye User al leer un cursor. Su ID no equivale al de Usuario; password solo se usa en autenticación local.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

// Entidad: representa una fila de la tabla "usuarios"
data class User(
    val id: Int = 0,
    val nombre: String,
    val username: String,
    val email: String,
    val password: String
)

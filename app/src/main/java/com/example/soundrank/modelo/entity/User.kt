package com.example.soundrank.modelo.entity

// Entidad: representa una fila de la tabla "usuarios"
data class User(
    val id: Int = 0,
    val nombre: String,
    val username: String,
    val email: String,
    val password: String
)

package com.example.soundrank.modelo.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Modelo futuro de la tabla usuarios. Todavía no participa en el login.
 * Al migrar se conservarán los ID de User y se definirá el almacenamiento
 * seguro de credenciales; esta clase no reemplaza el esquema SQLite actual.
 */
@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["username"], unique = true), Index(value = ["email"], unique = true)]
)
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val username: String,
    val email: String,
    val avatarUrl: String? = null,
    val biografia: String? = null,
    // No conocemos la fecha de creación de las cuentas anteriores.
    val creadoEn: Long? = null
)

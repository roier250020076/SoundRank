package com.example.soundrank.modelo.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "artistas")
data class Artista(
    @PrimaryKey val musicBrainzId: String,
    val nombre: String,
    val actualizadoEn: Long,
    val nombreOrdenacion: String? = null,
    val tipo: String? = null,
    val pais: String? = null,
    val imagenUrl: String? = null
)

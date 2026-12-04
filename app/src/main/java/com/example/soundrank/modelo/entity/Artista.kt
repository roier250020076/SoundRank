package com.example.soundrank.modelo.entity

/**
 * artistas: musicBrainzId identifica artist. AlbumArtista y CancionArtista conectan créditos. Los campos opcionales reflejan metadatos; no hay pantalla de artista ni editor de imagen.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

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

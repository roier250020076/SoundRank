package com.example.soundrank.modelo.entity

/**
 * albumes: musicBrainzId es release-group, releaseSeleccionadoId identifica una edición externa. portadaUrl guarda la URL resuelta; actualizadoEn controla frescura de metadatos.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.PrimaryKey

/** El identificador principal es de un release group, no de una edición. */
@Entity(tableName = "albumes")
data class Album(
    @PrimaryKey val musicBrainzId: String,
    val titulo: String,
    val actualizadoEn: Long,
    // MusicBrainz puede proporcionar solo YYYY o YYYY-MM.
    val fechaLanzamiento: String? = null,
    val tipo: String? = null,
    val portadaUrl: String? = null,
    // MBID externo de la edición; no hay tabla local de ediciones todavía.
    val releaseSeleccionadoId: String? = null
)

package com.example.soundrank.modelo.entity

/**
 * cancion_artista: crédito ordenado de recording. ordenCredito empieza en 0; nombreAcreditado/separador permiten representar colaboraciones sin perder el artist MBID.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Créditos ordenados; conserva el nombre acreditado y separadores como " feat. ". */
@Entity(
    tableName = "cancion_artista",
    primaryKeys = ["cancionId", "ordenCredito"],
    foreignKeys = [
        ForeignKey(entity = Cancion::class, parentColumns = ["musicBrainzId"], childColumns = ["cancionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Artista::class, parentColumns = ["musicBrainzId"], childColumns = ["artistaId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index(value = ["artistaId"])]
)
data class CancionArtista(
    val cancionId: String,
    val artistaId: String,
    val ordenCredito: Int,
    val nombreAcreditado: String,
    val separador: String = ""
) {
    init {
        require(ordenCredito >= 0) { "El orden del crédito no puede ser negativo" }
    }
}

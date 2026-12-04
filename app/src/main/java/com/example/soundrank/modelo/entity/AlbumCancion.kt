package com.example.soundrank.modelo.entity

/**
 * album_cancion: une release-group (albumId) con recording (cancionId) por edición, disco y posición reales. Disco/posición empiezan en 1; una grabación puede aparecer varias veces.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Pista de una edición; permite repetir una grabación en posiciones diferentes. */
@Entity(
    tableName = "album_cancion",
    primaryKeys = ["albumId", "releaseId", "numeroDisco", "posicion"],
    foreignKeys = [
        ForeignKey(entity = Album::class, parentColumns = ["musicBrainzId"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Cancion::class, parentColumns = ["musicBrainzId"], childColumns = ["cancionId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index(value = ["cancionId"])]
)
data class AlbumCancion(
    val albumId: String,
    val releaseId: String,
    val numeroDisco: Int,
    val posicion: Int,
    val cancionId: String,
    val tituloPista: String,
    val duracionMs: Int? = null
) {
    init {
        require(numeroDisco >= 1 && posicion >= 1) { "Disco y posición empiezan en 1" }
        require(duracionMs == null || duracionMs >= 0) { "La duración no puede ser negativa" }
    }
}

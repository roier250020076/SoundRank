package com.example.soundrank.modelo.entity

/**
 * resenas: una reseña editable por cuenta/contenido. puntuacion 0..100 se muestra como 0.0..10.0; texto/recomienda/quiereReescuchar vienen de Calificar. Fechas en milisegundos.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * ID estable para futuros comentarios y Me gusta.
 * Los índices únicos permiten una reseña editable por usuario y contenido.
 * La exclusión de destinos se valida al construir y mediante los triggers de
 * SoundRankDatabase (las anotaciones no expresan CHECK).
 * Las fechas internas son milisegundos desde Unix epoch, UTC.
 */
@Entity(
    tableName = "resenas",
    foreignKeys = [
        ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Cancion::class, parentColumns = ["musicBrainzId"], childColumns = ["cancionId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = Album::class, parentColumns = ["musicBrainzId"], childColumns = ["albumId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["usuarioId", "cancionId"], unique = true),
        Index(value = ["usuarioId", "albumId"], unique = true),
        Index(value = ["cancionId"]),
        Index(value = ["albumId"])
    ]
)
data class Resena(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Int,
    val puntuacion: Int,
    val creadaEn: Long,
    val actualizadaEn: Long = creadaEn,
    val cancionId: String? = null,
    val albumId: String? = null,
    val texto: String? = null,
    val recomienda: Boolean = false,
    val quiereReescuchar: Boolean = false
) {
    init {
        require((cancionId != null) xor (albumId != null)) { "La reseña debe apuntar a una canción o un álbum" }
        require(cancionId == null || cancionId.isNotBlank()) { "El ID de canción no puede estar vacío" }
        require(albumId == null || albumId.isNotBlank()) { "El ID de álbum no puede estar vacío" }
        require(puntuacion in 0..100) { "La puntuación debe estar entre 0 y 100" }
    }

    /** Por ejemplo, 85 se presenta como 8.5 sobre 10. */
    fun puntuacionSobreDiez(): Double = puntuacion / 10.0
}

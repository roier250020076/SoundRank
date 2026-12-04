package com.example.soundrank.modelo.entity

/**
 * favoritos: usuarioId es de Room y exactamente uno de cancionId/albumId define destino. Índices únicos impiden duplicados por cuenta; borrar favorito no borra música.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un favorito por usuario y contenido, independiente de tener una reseña.
 * SoundRankDatabase refuerza la exclusión de destinos mediante triggers SQL.
 */
@Entity(
    tableName = "favoritos",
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
data class Favorito(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Int,
    val creadoEn: Long,
    val cancionId: String? = null,
    val albumId: String? = null
) {
    init {
        require((cancionId != null) xor (albumId != null)) { "El favorito debe apuntar a una canción o un álbum" }
        require(cancionId == null || cancionId.isNotBlank()) { "El ID de canción no puede estar vacío" }
        require(albumId == null || albumId.isNotBlank()) { "El ID de álbum no puede estar vacío" }
    }
}

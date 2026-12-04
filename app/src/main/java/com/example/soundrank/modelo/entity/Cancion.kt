package com.example.soundrank.modelo.entity

/**
 * canciones: musicBrainzId es recording. No almacena portada propia: AlbumCancion enlaza al álbum y CoverResolucion reutiliza Album.portadaUrl. duracionMs es opcional.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Una grabación puede aparecer en varios álbumes y tener varios artistas. */
@Entity(tableName = "canciones")
data class Cancion(
    @PrimaryKey val musicBrainzId: String,
    val titulo: String,
    val actualizadoEn: Long,
    val duracionMs: Int? = null
) {
    init {
        require(duracionMs == null || duracionMs >= 0) { "La duración no puede ser negativa" }
    }
}

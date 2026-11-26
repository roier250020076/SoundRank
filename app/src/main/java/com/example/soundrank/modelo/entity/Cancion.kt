package com.example.soundrank.modelo.entity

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

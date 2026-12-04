package com.example.soundrank.modelo.database.relaciones

/**
 * Proyección Room de una pista AlbumCancion junto a su Cancion mediante @Relation.
 * AlbumCancionDao usa @Transaction para obtener asociación y grabación de manera consistente.
 * No crea tabla: conserva release/disco/posición y permite leer metadatos del recording asociado.
 */

import androidx.room.Embedded
import androidx.room.Relation
import com.example.soundrank.modelo.entity.AlbumCancion
import com.example.soundrank.modelo.entity.Cancion

/** Conserva disco, posición y título de la edición junto con su grabación. */
data class PistaConCancion(
    @Embedded val pista: AlbumCancion,
    @Relation(parentColumn = "cancionId", entityColumn = "musicBrainzId")
    val cancion: Cancion
)

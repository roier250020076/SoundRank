package com.example.soundrank.modelo.database.relaciones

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

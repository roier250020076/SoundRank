package com.example.soundrank.modelo.database.relaciones

import androidx.room.Embedded
import com.example.soundrank.modelo.entity.Album
import com.example.soundrank.modelo.entity.Cancion
import com.example.soundrank.modelo.entity.Lista
import com.example.soundrank.modelo.entity.Resena

// Resultados de consultas; no son tablas nuevas ni dependen de Android Views.
data class AlbumResumen(
    @Embedded val album: Album,
    val artistas: String?
)

data class CancionResumen(
    @Embedded val cancion: Cancion,
    val artistas: String?,
    val promedioSobreDiez: Double?
)

data class ResenaResumen(
    @Embedded val resena: Resena,
    val autor: String,
    val tituloContenido: String?
)

data class ListaResumen(
    @Embedded val lista: Lista,
    val cantidadCanciones: Int
)

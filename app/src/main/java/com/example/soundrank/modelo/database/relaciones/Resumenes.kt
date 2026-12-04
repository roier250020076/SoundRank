package com.example.soundrank.modelo.database.relaciones

/**
 * Proyecciones de consultas JOIN/subconsultas; @Embedded incorpora columnas de la entidad original.
 * AlbumResumen y CancionResumen alimentan Inicio y búsqueda local; incluyen créditos y promedio local.
 * ResenaResumen agrega autor/título para actividad reciente; ListaResumen incluye cantidad de canciones.
 * No son tablas ni modifican el esquema Room.
 */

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

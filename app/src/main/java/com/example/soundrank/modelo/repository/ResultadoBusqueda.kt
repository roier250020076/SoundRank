package com.example.soundrank.modelo.repository

/**
 * DTO para resultados de catálogo, no entidad Room.
 * id es MBID del tipo indicado (recording, release-group o artist); no es un ID de usuario.
 * releaseId/grupoId y ediciones conservan relaciones de MusicBrainz para resolver portadas sin perder candidatos.
 */

enum class TipoResultado { CANCION, ALBUM, ARTISTA }

/** Proyección de catálogo para una sola lista; no crea tablas nuevas. */
data class ResultadoBusqueda(
    val id: String,
    val titulo: String,
    val subtitulo: String?,
    val tipo: TipoResultado,
    val releaseId: String? = null,
    val grupoId: String? = null,
    val ediciones: List<com.google.gson.JsonObject> = emptyList()
)

package com.example.soundrank.modelo.repository

enum class TipoResultado { CANCION, ALBUM, ARTISTA }

/** Proyección de catálogo para una sola lista; no crea tablas nuevas. */
data class ResultadoBusqueda(
    val id: String,
    val titulo: String,
    val subtitulo: String?,
    val tipo: TipoResultado
)

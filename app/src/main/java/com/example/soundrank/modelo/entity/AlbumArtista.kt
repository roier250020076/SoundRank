package com.example.soundrank.modelo.entity

/**
 * album_artista: crédito ordenado de un álbum; clave álbum+ordenCredito, nombreAcreditado y separador preservan la presentación original. El artista referenciado no se elimina en cascada.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Créditos ordenados; conserva el nombre acreditado y separadores como " feat. ". */
@Entity(
    tableName = "album_artista",
    primaryKeys = ["albumId", "ordenCredito"],
    foreignKeys = [
        ForeignKey(entity = Album::class, parentColumns = ["musicBrainzId"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Artista::class, parentColumns = ["musicBrainzId"], childColumns = ["artistaId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index(value = ["artistaId"])]
)
data class AlbumArtista(
    val albumId: String,
    val artistaId: String,
    val ordenCredito: Int,
    val nombreAcreditado: String,
    val separador: String = ""
) {
    init {
        require(ordenCredito >= 0) { "El orden del crédito no puede ser negativo" }
    }
}

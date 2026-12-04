package com.example.soundrank.modelo.entity

/**
 * lista_cancion: asociación playlist/recording, única por lista+canción y lista+posición. Orden desde 0; eliminar lista borra asociaciones, no canciones del catálogo.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Posiciones desde 0. Borrar una lista elimina sus asociaciones, no las canciones. */
@Entity(
    tableName = "lista_cancion",
    primaryKeys = ["listaId", "cancionId"],
    foreignKeys = [
        ForeignKey(entity = Lista::class, parentColumns = ["id"], childColumns = ["listaId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Cancion::class, parentColumns = ["musicBrainzId"], childColumns = ["cancionId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["cancionId"]),
        Index(value = ["listaId", "posicion"], unique = true)
    ]
)
data class ListaCancion(
    val listaId: Long,
    val cancionId: String,
    val posicion: Int,
    val agregadaEn: Long
) {
    init {
        require(posicion >= 0) { "La posición no puede ser negativa" }
    }
}

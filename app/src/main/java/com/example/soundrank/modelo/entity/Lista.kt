package com.example.soundrank.modelo.entity

/**
 * listas: cabecera de playlist propiedad de Usuario Room; canciones están en ListaCancion. La UI deriva portada desde canciones, no usa portadaUrl de esta entidad. Se conserva el campo persistente sin migración.
 * Las anotaciones, claves y columnas permanecen sin cambios; estos comentarios describen su contrato actual.
 */

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "listas",
    foreignKeys = [ForeignKey(entity = Usuario::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["usuarioId"])]
)
data class Lista(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Int,
    val nombre: String,
    val creadaEn: Long,
    val actualizadaEn: Long = creadaEn,
    val descripcion: String? = null,
    val portadaUrl: String? = null
)

package com.example.soundrank.modelo.entity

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

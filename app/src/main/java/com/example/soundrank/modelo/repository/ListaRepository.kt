package com.example.soundrank.modelo.repository

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Lista
import kotlinx.coroutines.flow.distinctUntilChanged

class ListaRepository(private val db: SoundRankDatabase) {
    fun observarPorUsuario(usuarioId: Int) = db.listaDao().observarPorUsuario(usuarioId).distinctUntilChanged()
    fun observarCanciones(listaId: Long) = db.listaCancionDao().observarCancionesOrdenadas(listaId).distinctUntilChanged()
    suspend fun obtener(id: Long) = db.listaDao().porId(id)
    suspend fun porUsuario(usuarioId: Int) = db.listaDao().porUsuario(usuarioId)
    suspend fun cancionesOrdenadas(listaId: Long) = db.listaCancionDao().cancionesOrdenadas(listaId)

    suspend fun crear(usuarioId: Int, nombre: String, descripcion: String? = null,
                      fecha: Long = System.currentTimeMillis()): Long {
        require(nombre.isNotBlank()) { "La lista necesita un nombre" }
        return db.listaDao().insertar(Lista(
            usuarioId = usuarioId, nombre = nombre.trim(), descripcion = descripcion, creadaEn = fecha
        ))
    }

    suspend fun actualizar(lista: Lista): Boolean = db.withTransaction {
        require(lista.nombre.isNotBlank()) { "La lista necesita un nombre" }
        val anterior = requireNotNull(db.listaDao().porId(lista.id)) { "La lista no existe" }
        require(anterior.usuarioId == lista.usuarioId) { "No se puede cambiar el propietario de la lista" }
        db.listaDao().actualizar(lista.copy(nombre = lista.nombre.trim(), creadaEn = anterior.creadaEn)) > 0
    }

    suspend fun eliminar(id: Long, usuarioId: Int): Boolean = db.withTransaction {
        val lista = db.listaDao().porId(id) ?: return@withTransaction false
        require(lista.usuarioId == usuarioId) { "La lista pertenece a otro usuario" }
        db.listaDao().eliminar(lista) > 0
    }

    // El DAO mantiene la operación atómica, las posiciones y la ausencia de duplicados.
    suspend fun agregarCancion(listaId: Long, cancionId: String, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().agregarAlFinal(listaId, cancionId, fecha)

    suspend fun quitarCancion(listaId: Long, cancionId: String, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().quitarCancion(listaId, cancionId, fecha)

    suspend fun agregarFavoritas(usuarioId: Int, listaId: Long, seleccion: List<String>) = db.withTransaction {
        require(obtener(listaId)?.usuarioId == usuarioId) { "No se encontró la lista." }
        val existentes = db.listaCancionDao().entradas(listaId).map { it.cancionId }.toSet()
        val nuevas = seleccion.distinct().filterNot { it in existentes }
        val favoritas = db.favoritoDao().porUsuario(usuarioId).mapNotNull { it.cancionId }.toSet()
        require(nuevas.all { it in favoritas }) { "Tus favoritos cambiaron. Revisa la selección." }
        nuevas.forEach { agregarCancion(listaId, it) }
    }

    suspend fun reordenar(listaId: Long, cancionesEnOrden: List<String>, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().reordenar(listaId, cancionesEnOrden, fecha)
}

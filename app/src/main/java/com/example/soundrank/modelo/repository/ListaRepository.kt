package com.example.soundrank.modelo.repository

/**
 * Acceso a listas y asociaciones lista_cancion en Room; IDs de propietarios pertenecen a Usuario.
 * crear valida nombre; actualizar conserva dueño/creadaEn; eliminar exige el propietario.
 * agregarFavoritas valida dueño, favoritos actuales y duplicados dentro de una sola transacción.
 * ListaCancionDao asigna posiciones y actualiza fecha; reordenar/quitar conservan orden sin borrar canciones.
 * observarPorUsuario y observarCanciones alimentan Perfil, Biblioteca y ListaViewModel.
 */

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Lista
import kotlinx.coroutines.flow.distinctUntilChanged

class ListaRepository(private val db: SoundRankDatabase) {
    /** Expande álbumes favoritos a recordings y confirma toda la selección atómicamente. */
    suspend fun agregarContenidosFavoritos(usuarioId: Int, listaId: Long, seleccion: List<Contenido>) {
        require(obtener(listaId)?.usuarioId == usuarioId) { "No se encontró la lista." }
        fun coincide(f: com.example.soundrank.modelo.entity.Favorito, c: Contenido) =
            if (c.cancion) f.cancionId == c.id else f.albumId == c.id
        val favoritas = db.favoritoDao().porUsuario(usuarioId)
        require(seleccion.all { c -> favoritas.any { coincide(it, c) } }) { "Tus favoritos cambiaron." }
        // No se mantiene abierta una transacción Room durante peticiones MusicBrainz.
        val musica = MusicaRepository(db)
        val canciones = seleccion.flatMap { if (it.cancion) listOf(it.id) else musica.cancionesParaLista(it.id) }.distinct()
        require(canciones.isNotEmpty()) { "No se encontraron canciones para añadir." }
        db.withTransaction {
            require(obtener(listaId)?.usuarioId == usuarioId) { "No se encontró la lista." }
            val actuales = db.favoritoDao().porUsuario(usuarioId)
            require(seleccion.all { c -> actuales.any { coincide(it, c) } }) { "Tus favoritos cambiaron." }
            val existentes = db.listaCancionDao().entradas(listaId).map { it.cancionId }.toSet()
            canciones.filterNot { it in existentes }.forEach { agregarCancion(listaId, it) }
        }
    }
    /** Cabeceras y cantidad de canciones de las listas del propietario Room. */
    fun observarPorUsuario(usuarioId: Int) = db.listaDao().observarPorUsuario(usuarioId).distinctUntilChanged()
    /** Canciones de la playlist ordenadas por ListaCancion.posicion; actualiza Compose al añadir. */
    fun observarCanciones(listaId: Long) = db.listaCancionDao().observarCancionesOrdenadas(listaId).distinctUntilChanged()
    /** Lee cabecera por ID; no confundir con MBID musical. */
    suspend fun obtener(id: Long) = db.listaDao().porId(id)
    /** Lectura puntual de cabeceras del dueño, sin mantener observación. */
    suspend fun porUsuario(usuarioId: Int) = db.listaDao().porUsuario(usuarioId)
    /** Lectura puntual de canciones en orden para consumidores y pruebas de persistencia. */
    suspend fun cancionesOrdenadas(listaId: Long) = db.listaCancionDao().cancionesOrdenadas(listaId)

    /** Inserta cabecera con nombre no vacío; devuelve ID autogenerado que abre ListaViewModel. */
    suspend fun crear(usuarioId: Int, nombre: String, descripcion: String? = null,
                      fecha: Long = System.currentTimeMillis()): Long {
        require(nombre.isNotBlank()) { "La lista necesita un nombre" }
        return db.listaDao().insertar(Lista(
            usuarioId = usuarioId, nombre = nombre.trim(), descripcion = descripcion, creadaEn = fecha
        ))
    }

    /** Conserva propietario y fecha de creación al actualizar cabecera; devuelve si afectó una fila. */
    suspend fun actualizar(lista: Lista): Boolean = db.withTransaction {
        require(lista.nombre.isNotBlank()) { "La lista necesita un nombre" }
        val anterior = requireNotNull(db.listaDao().porId(lista.id)) { "La lista no existe" }
        require(anterior.usuarioId == lista.usuarioId) { "No se puede cambiar el propietario de la lista" }
        db.listaDao().actualizar(lista.copy(nombre = lista.nombre.trim(), creadaEn = anterior.creadaEn)) > 0
    }

    /** Verifica propietario antes de borrar; FK elimina asociaciones y conserva canciones. */
    suspend fun eliminar(id: Long, usuarioId: Int): Boolean = db.withTransaction {
        val lista = db.listaDao().porId(id) ?: return@withTransaction false
        require(lista.usuarioId == usuarioId) { "La lista pertenece a otro usuario" }
        db.listaDao().eliminar(lista) > 0
    }

    // El DAO mantiene la operación atómica, las posiciones y la ausencia de duplicados.
    /** Delega asignación de siguiente posición y actualización de fecha al DAO transaccional. */
    suspend fun agregarCancion(listaId: Long, cancionId: String, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().agregarAlFinal(listaId, cancionId, fecha)

    /** Elimina asociación y compacta posiciones; no elimina recording del catálogo. */
    suspend fun quitarCancion(listaId: Long, cancionId: String, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().quitarCancion(listaId, cancionId, fecha)

    /** Acción del selector: verifica dueño, elimina duplicados y valida favoritos actuales antes de insertar todo. */
    suspend fun agregarFavoritas(usuarioId: Int, listaId: Long, seleccion: List<String>) = db.withTransaction {
        require(obtener(listaId)?.usuarioId == usuarioId) { "No se encontró la lista." }
        val existentes = db.listaCancionDao().entradas(listaId).map { it.cancionId }.toSet()
        val nuevas = seleccion.distinct().filterNot { it in existentes }
        val favoritas = db.favoritoDao().porUsuario(usuarioId).mapNotNull { it.cancionId }.toSet()
        require(nuevas.all { it in favoritas }) { "Tus favoritos cambiaron. Revisa la selección." }
        nuevas.forEach { agregarCancion(listaId, it) }
    }

    /** Solicita permutación completa al DAO; conserva fecha de incorporación de cada canción. */
    suspend fun reordenar(listaId: Long, cancionesEnOrden: List<String>, fecha: Long = System.currentTimeMillis()) =
        db.listaCancionDao().reordenar(listaId, cancionesEnOrden, fecha)
}

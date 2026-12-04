package com.example.soundrank.modelo.repository

/**
 * Gestiona reseñas locales y sus promedios mediante ResenaDao.
 * paraEditar comprueba ID, autor y destino; guardar conserva ID/creadaEn y actualiza la reseña existente.
 * Se admite una reseña por usuario y canción/álbum; puntuación interna 0..100, promedio mostrado /10.
 * Los Flow alimentan Inicio, Feed y perfiles. eliminar exige dueño y no borra contenido musical.
 */

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Resena
import kotlinx.coroutines.flow.distinctUntilChanged

class ResenaRepository(private val db: SoundRankDatabase) {
    private val dao = db.resenaDao()

    /** Flow de reseñas con autor/título, limitado y ordenado por última actualización para Inicio/Feed. */
    fun observarRecientes(limite: Int = 20) =
        dao.observarRecientes(limite.also { require(it > 0) }).distinctUntilChanged()

    /** Flow de reseñas propias o de un perfil público, sin consultar servidor. */
    fun observarPorUsuario(usuarioId: Int) = dao.observarPorUsuario(usuarioId).distinctUntilChanged()
    /** Lee una reseña por ID, devuelve null si fue eliminada. */
    suspend fun obtener(id: Long) = dao.porId(id)
    /** Impide editar una reseña que pertenece a otro usuario o contenido. */
    suspend fun paraEditar(id: Long, usuarioId: Int, contenidoId: String, cancion: Boolean): Resena {
        val resena = requireNotNull(dao.porId(id)) { "La reseña ya no existe" }
        require(resena.usuarioId == usuarioId &&
            if(cancion) resena.cancionId == contenidoId && resena.albumId == null
            else resena.albumId == contenidoId && resena.cancionId == null) {
            "La reseña no corresponde al usuario o contenido seleccionado"
        }
        return resena
    }
    /** Lectura puntual de las reseñas del usuario Room. */
    suspend fun porUsuario(usuarioId: Int) = dao.porUsuario(usuarioId)
    /** Obtiene la reseña única de un usuario en una grabación. */
    suspend fun deCancion(usuarioId: Int, cancionId: String) = dao.deUsuarioEnCancion(usuarioId, cancionId)
    /** Obtiene la reseña única de un usuario en un release-group. */
    suspend fun deAlbum(usuarioId: Int, albumId: String) = dao.deUsuarioEnAlbum(usuarioId, albumId)
    /** AVG de puntuaciones de la grabación dividido entre diez; null si no hay reseñas. */
    suspend fun promedioCancion(id: String) = dao.promedioCancionSobreDiez(id)
    /** AVG de puntuaciones del álbum dividido entre diez; null si no hay reseñas. */
    suspend fun promedioAlbum(id: String) = dao.promedioAlbumSobreDiez(id)

    /**
     * Una reseña por usuario/contenido. Editar conserva su ID y fecha de creación,
     * de modo que las futuras relaciones de comentarios no pierdan su referencia.
     */
    /** Transacción de creación/edición: conserva ID y creadaEn; impide cambiar autor/destino. */
    suspend fun guardar(resena: Resena): Long = db.withTransaction {
        val anterior = if (resena.id != 0L) {
            requireNotNull(dao.porId(resena.id)) { "La reseña no existe" }
        } else if (resena.cancionId != null) {
            dao.deUsuarioEnCancion(resena.usuarioId, resena.cancionId)
        } else {
            dao.deUsuarioEnAlbum(resena.usuarioId, requireNotNull(resena.albumId))
        }
        if (anterior == null) {
            dao.insertar(resena)
        } else {
            require(anterior.usuarioId == resena.usuarioId &&
                anterior.cancionId == resena.cancionId && anterior.albumId == resena.albumId) {
                "No se puede cambiar el autor o destino de una reseña existente"
            }
            dao.actualizar(resena.copy(id = anterior.id, creadaEn = anterior.creadaEn))
            anterior.id
        }
    }

    /** Solo el autor puede borrar su reseña; devuelve false si ya no existía. */
    suspend fun eliminar(id: Long, usuarioId: Int): Boolean = db.withTransaction {
        val resena = dao.porId(id) ?: return@withTransaction false
        require(resena.usuarioId == usuarioId) { "La reseña pertenece a otro usuario" }
        dao.eliminar(resena) > 0
    }
}

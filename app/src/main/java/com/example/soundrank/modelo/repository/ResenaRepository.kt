package com.example.soundrank.modelo.repository

import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Resena
import kotlinx.coroutines.flow.distinctUntilChanged

class ResenaRepository(private val db: SoundRankDatabase) {
    private val dao = db.resenaDao()

    fun observarRecientes(limite: Int = 20) =
        dao.observarRecientes(limite.also { require(it > 0) }).distinctUntilChanged()

    fun observarPorUsuario(usuarioId: Int) = dao.observarPorUsuario(usuarioId).distinctUntilChanged()
    suspend fun obtener(id: Long) = dao.porId(id)
    suspend fun paraEditar(id: Long, usuarioId: Int, contenidoId: String, cancion: Boolean): Resena {
        val resena = requireNotNull(dao.porId(id)) { "La reseña ya no existe" }
        require(resena.usuarioId == usuarioId &&
            if(cancion) resena.cancionId == contenidoId && resena.albumId == null
            else resena.albumId == contenidoId && resena.cancionId == null) {
            "La reseña no corresponde al usuario o contenido seleccionado"
        }
        return resena
    }
    suspend fun porUsuario(usuarioId: Int) = dao.porUsuario(usuarioId)
    suspend fun deCancion(usuarioId: Int, cancionId: String) = dao.deUsuarioEnCancion(usuarioId, cancionId)
    suspend fun deAlbum(usuarioId: Int, albumId: String) = dao.deUsuarioEnAlbum(usuarioId, albumId)
    suspend fun promedioCancion(id: String) = dao.promedioCancionSobreDiez(id)
    suspend fun promedioAlbum(id: String) = dao.promedioAlbumSobreDiez(id)

    /**
     * Una reseña por usuario/contenido. Editar conserva su ID y fecha de creación,
     * de modo que las futuras relaciones de comentarios no pierdan su referencia.
     */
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

    suspend fun eliminar(id: Long, usuarioId: Int): Boolean = db.withTransaction {
        val resena = dao.porId(id) ?: return@withTransaction false
        require(resena.usuarioId == usuarioId) { "La reseña pertenece a otro usuario" }
        dao.eliminar(resena) > 0
    }
}

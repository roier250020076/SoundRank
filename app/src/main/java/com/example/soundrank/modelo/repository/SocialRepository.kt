package com.example.soundrank.modelo.repository

/**
 * Construye feed, reseña y perfil de las cuentas presentes en este dispositivo; no hay servidor social.
 * Combina ResenaRepository, ContenidoRepository, favoritos y ListaRepository en modelos públicos de UI.
 * autor convierte el ID de Room a ID de login mediante BaseDatos.idPorCuenta para leer PerfilLocal correcto.
 * feed usa reseñas por actualizadaEn descendente e incluye las propias; reutiliza autores en cada emisión.
 * perfil reúne nombre, avatar, biografía, favoritos, reseñas y listas; resena observa un ID concreto.
 */

import android.content.Context
import com.example.soundrank.herramientas.PerfilLocal
import com.example.soundrank.modelo.database.BaseDatos
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.database.relaciones.ListaResumen
import com.example.soundrank.modelo.entity.Resena
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class AutorPublico(val id: Int, val nombre: String, val username: String,
    val biografia: String, val foto: String?)
data class ResenaPublica(val resena: Resena, val autor: AutorPublico, val contenido: Contenido)
data class PerfilPublico(val autor: AutorPublico, val favoritos: List<Contenido>,
    val resenas: List<ResenaPublica>, val listas: List<ListaResumen>)

class SocialRepository(private val context: Context,
    private val db: SoundRankDatabase = SoundRankDatabase.obtenerInstancia(context.applicationContext)) {
    private val contenido = ContenidoRepository(context, db)
    private val resenas = ResenaRepository(db)
    private val listas = ListaRepository(db)

    /** Resuelve Usuario Room y perfil editable usando username/email; no confunde ID Room con ID de login. */
    suspend fun autor(id: Int): AutorPublico {
        val usuario = requireNotNull(db.usuarioDao().porId(id)) { "El usuario ya no existe." }
        // El ID del login anterior puede ser distinto del ID de Room.
        val local = withContext(Dispatchers.IO) {
            BaseDatos(context).use { it.idPorCuenta(usuario.username, usuario.email) }
                ?.let { PerfilLocal(context, it, usuario.nombre) }
        }
        return AutorPublico(usuario.id, local?.nombre ?: usuario.nombre, usuario.username,
            local?.biografia ?: usuario.biografia.orEmpty(), usuario.avatarUrl)
    }

    /** Une una Resena con su AutorPublico y Contenido; no realiza una publicación en internet. */
    private suspend fun publicar(resena: Resena, autor: AutorPublico) =
        ResenaPublica(resena, autor, contenido.contenido(
            resena.cancionId ?: requireNotNull(resena.albumId), resena.cancionId != null))

    /** Observa reseñas por fecha de actualización descendente; incluye cuentas locales y la sesión propia. */
    fun feed() = resenas.observarRecientes(Int.MAX_VALUE).map { recientes ->
        val autores = mutableMapOf<Int, AutorPublico>()
        recientes.map {
            val autor = autores[it.resena.usuarioId] ?: autor(it.resena.usuarioId).also { autor ->
                autores[it.resena.usuarioId] = autor
            }
            publicar(it.resena, autor)
        }
    }

    /** Observa una reseña concreta; emite null si ya no existe para mostrar estado de ausencia. */
    fun resena(id: Long) = db.resenaDao().observar(id).map {
        it?.let { resena -> publicar(resena, autor(resena.usuarioId)) }
    }

    /** Combina usuario, favoritos, reseñas y listas; recompone el perfil cuando cambia una tabla observada. */
    fun perfil(id: Int) = combine(db.usuarioDao().observar(id),
        db.favoritoDao().observarPorUsuario(id), resenas.observarPorUsuario(id),
        listas.observarPorUsuario(id)) { usuario, favoritos, reseñas, listasUsuario ->
        requireNotNull(usuario) { "El usuario ya no existe." }
        val autor = autor(id)
        PerfilPublico(autor, favoritos.map {
            contenido.contenido(it.cancionId ?: requireNotNull(it.albumId), it.cancionId != null)
        }, reseñas.map { publicar(it, autor) }, listasUsuario)
    }
}

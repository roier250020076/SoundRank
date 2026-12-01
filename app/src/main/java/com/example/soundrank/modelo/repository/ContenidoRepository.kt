package com.example.soundrank.modelo.repository
import android.content.Context
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Resena
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.text.DateFormat
import java.util.Date

 data class Contenido(val id: String, val cancion: Boolean, val titulo: String, val artista: String, val portada: String?, val metadata: String)
 data class FilaContenido(val contenido: Contenido, val detalle: String, val resenaId: Long? = null)
class ContenidoRepository(context: Context) {
    private val db = SoundRankDatabase.obtenerInstancia(context.applicationContext)
    val musica = MusicaRepository(db)
    val resenas = ResenaRepository(db)
    val favoritos = FavoritoRepository(db)
    private val sesion = SesionRepository(context.applicationContext, db)
    suspend fun usuario() = sesion.usuario()
    suspend fun contenido(id: String, cancion: Boolean): Contenido {
        val album = if (cancion) musica.relacionado(id) else musica.obtenerAlbum(id)
        val titulo = if (cancion) requireNotNull(musica.obtenerCancion(id)).titulo else requireNotNull(album).titulo
        val artistas = if (cancion) musica.artistasDeCancion(id) else musica.artistasDeAlbum(id)
        val duracion = if (cancion) musica.obtenerCancion(id)?.duracionMs?.let { "%d:%02d".format(it / 60000, it / 1000 % 60) } else null
        return Contenido(id, cancion, titulo, artistas.joinToString(", ") { it.nombre }, album?.portadaUrl,
            listOfNotNull(if(cancion) album?.titulo else album?.tipo, if(cancion) duracion else album?.fechaLanzamiento).joinToString(" · "))
    }
    suspend fun propia(id: String, cancion: Boolean, resenaId: Long? = null): Resena? {
        val u = usuario()
        if(resenaId != null) return resenas.paraEditar(resenaId,u,id,cancion)
        return if(cancion) resenas.deCancion(u,id) else resenas.deAlbum(u,id)
    }
    suspend fun promedio(id: String, cancion: Boolean) = if(cancion) resenas.promedioCancion(id) else resenas.promedioAlbum(id)
    suspend fun esFavorito(id: String, cancion: Boolean): Boolean {
        val u = usuario()
        return if(cancion) favoritos.esCancionFavorita(u,id) else favoritos.esAlbumFavorito(u,id)
    }
    suspend fun alternar(id: String, cancion: Boolean) {
        val u = usuario()
        if(esFavorito(id,cancion)) { if(cancion) favoritos.quitarCancion(u,id) else favoritos.quitarAlbum(u,id) }
        else { if(cancion) favoritos.marcarCancion(u,id) else favoritos.marcarAlbum(u,id) }
    }
    suspend fun guardar(id: String, cancion: Boolean, puntos: Int, texto: String, recomienda: Boolean, reescuchar: Boolean, resenaId: Long? = null) {
        val u = usuario()
        val anterior = propia(id,cancion,resenaId)
        val ahora = System.currentTimeMillis()
        resenas.guardar(Resena(id = anterior?.id ?: 0, usuarioId=u, puntuacion=puntos, creadaEn=anterior?.creadaEn ?: ahora,
            actualizadaEn=ahora, cancionId=if(cancion) id else null, albumId=if(cancion) null else id,
            texto=texto.trim().ifBlank { null }, recomienda=recomienda, quiereReescuchar=reescuchar))
    }
    suspend fun observarResenas() = resenas.observarPorUsuario(usuario()).map { lista -> lista.map { r ->
        val c = contenido(r.cancionId ?: r.albumId!!, r.cancionId != null)
        FilaContenido(c, "%s/10 · %s\n%s".format(r.puntuacion / 10.0, DateFormat.getDateInstance().format(Date(r.actualizadaEn)), r.texto.orEmpty()), r.id)
    } }
    suspend fun observarFavoritos() = favoritos.observarPorUsuario(usuario()).map { lista -> lista.map {
        FilaContenido(contenido(it.cancionId ?: it.albumId!!, it.cancionId != null), "")
    } }
}

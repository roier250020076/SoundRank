package com.example.soundrank.modelo.repository

/**
 * Fachada usada por Detalle, Calificar, Perfil, Biblioteca y repositorios sociales.
 * contenido une título/créditos/álbum relacionado en Contenido e incluye FuentePortada con recording MBID.
 * SesionRepository.usuario devuelve dueño Room; propia valida reseña, alternar marca/desmarca favorito.
 * guardar crea/actualiza Resena usando escala entera 0..100 y fechas en milisegundos.
 * observarResenas/observarFavoritos convierten filas Room a FilaContenido para los adaptadores XML.
 */
import android.content.Context
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Resena
import kotlinx.coroutines.flow.map
import java.text.DateFormat
import java.util.Date

 data class Contenido(val id: String, val cancion: Boolean, val titulo: String, val artista: String, val portada: String?, val metadata: String, val fuentePortada: FuentePortada = FuentePortada(url = portada))
 data class FilaContenido(val contenido: Contenido, val detalle: String, val resenaId: Long? = null)
class ContenidoRepository(context: Context,
    private val db: SoundRankDatabase = SoundRankDatabase.obtenerInstancia(context.applicationContext)) {
    val musica = MusicaRepository(db)
    val resenas = ResenaRepository(db)
    val favoritos = FavoritoRepository(db)
    private val sesion = SesionRepository(context.applicationContext ?: context, db)
    /** Obtiene ID social Room de la sesión autenticada; falla si no hay cuenta válida. */
    suspend fun usuario() = sesion.usuario()
    /** Prepara el DTO de UI: título, artistas, metadatos y FuentePortada con identificadores reutilizables. */
    suspend fun contenido(id: String, cancion: Boolean): Contenido {
        val album = if (cancion) musica.relacionado(id) else musica.obtenerAlbum(id)
        val titulo = if (cancion) requireNotNull(musica.obtenerCancion(id)).titulo else requireNotNull(album).titulo
        val artistas = if (cancion) musica.artistasDeCancion(id) else musica.artistasDeAlbum(id)
        val duracion = if (cancion) musica.obtenerCancion(id)?.duracionMs?.let { "%d:%02d".format(it / 60000, it / 1000 % 60) } else null
        return Contenido(id, cancion, titulo, artistas.joinToString(", ") { it.nombre }, album?.portadaUrl,
            listOfNotNull(if(cancion) album?.titulo else album?.tipo, if(cancion) duracion else album?.fechaLanzamiento).joinToString(" · "),
            album?.let { FuentePortada.deAlbum(it).copy(cancion = if (cancion) id else null, titulo = titulo) }
                ?: FuentePortada(cancion = if (cancion) id else null, titulo = titulo))
    }
    /** Busca reseña de la cuenta; si se recibió resenaId valida autor/contenido antes de permitir edición. */
    suspend fun propia(id: String, cancion: Boolean, resenaId: Long? = null): Resena? {
        val u = usuario()
        if(resenaId != null) return resenas.paraEditar(resenaId,u,id,cancion)
        return if(cancion) resenas.deCancion(u,id) else resenas.deAlbum(u,id)
    }
    /** Promedio de reseñas locales del destino, ya convertido a escala sobre diez. */
    suspend fun promedio(id: String, cancion: Boolean) = if(cancion) resenas.promedioCancion(id) else resenas.promedioAlbum(id)
    /** Lee estado del favorito para esta cuenta y este tipo de contenido. */
    suspend fun esFavorito(id: String, cancion: Boolean): Boolean {
        val u = usuario()
        return if(cancion) favoritos.esCancionFavorita(u,id) else favoritos.esAlbumFavorito(u,id)
    }
    /** Corazón de Detalle: elimina favorito existente o inserta uno nuevo, manteniendo música y reseñas. */
    suspend fun alternar(id: String, cancion: Boolean) {
        val u = usuario()
        if(esFavorito(id,cancion)) { if(cancion) favoritos.quitarCancion(u,id) else favoritos.quitarAlbum(u,id) }
        else { if(cancion) favoritos.marcarCancion(u,id) else favoritos.marcarAlbum(u,id) }
    }
    /** Publicar/Guardar cambios: conserva creación e ID de reseña previa y envía texto/opciones a ResenaRepository. */
    suspend fun guardar(id: String, cancion: Boolean, puntos: Int, texto: String, recomienda: Boolean, reescuchar: Boolean, resenaId: Long? = null) {
        val u = usuario()
        val anterior = propia(id,cancion,resenaId)
        val ahora = System.currentTimeMillis()
        resenas.guardar(Resena(id = anterior?.id ?: 0, usuarioId=u, puntuacion=puntos, creadaEn=anterior?.creadaEn ?: ahora,
            actualizadaEn=ahora, cancionId=if(cancion) id else null, albumId=if(cancion) null else id,
            texto=texto.trim().ifBlank { null }, recomienda=recomienda, quiereReescuchar=reescuchar))
    }
    /** Convierte reseñas propias en filas con puntuación, fecha, texto e ID para editar desde Perfil. */
    suspend fun observarResenas() = resenas.observarPorUsuario(usuario()).map { lista -> lista.map { r ->
        val c = contenido(r.cancionId ?: r.albumId!!, r.cancionId != null)
        FilaContenido(c, "%s/10 · %s\n%s".format(r.puntuacion / 10.0, DateFormat.getDateInstance().format(Date(r.actualizadaEn)), r.texto.orEmpty()), r.id)
    } }
    /** Convierte favoritos de la cuenta en filas musicales; también alimenta selector de playlist. */
    suspend fun observarFavoritos() = favoritos.observarPorUsuario(usuario()).map { lista -> lista.map {
        FilaContenido(contenido(it.cancionId ?: it.albumId!!, it.cancionId != null),
            if (it.cancionId != null) "Canción" else "Álbum")
    } }
}

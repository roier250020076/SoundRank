package com.example.soundrank.herramientas

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.repository.*

/** Datos sintéticos, bajo acción explícita, únicamente en APK depurable. */
object DatosPruebaInicio {
    fun disponibles(context: Context): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    suspend fun cargar(context: Context, db: SoundRankDatabase) {
        check(disponibles(context)) { "Las muestras solo están disponibles en depuración" }
        db.withTransaction {
            val musica = MusicaRepository(db)
            val resenas = ResenaRepository(db)
            val favoritos = FavoritoRepository(db)
            val listas = ListaRepository(db)
            val fecha = System.currentTimeMillis()
            val artistaId = "local:prueba:artista"
            val albumId = "local:prueba:album"
            val releaseId = "local:prueba:edicion"
            val canciones = listOf("local:prueba:cancion-1", "local:prueba:cancion-2")

            if (musica.obtenerArtista(artistaId) == null) {
                musica.guardarArtista(Artista(artistaId, "Artista de prueba local", fecha))
            }
            if (musica.obtenerAlbum(albumId) == null) {
                musica.guardarAlbum(
                    Album(albumId, "Álbum de prueba local", fecha, releaseSeleccionadoId = releaseId),
                    listOf(AlbumArtista(albumId, artistaId, 0, "Artista de prueba local"))
                )
            }
            canciones.forEachIndexed { indice, id ->
                if (musica.obtenerCancion(id) == null) {
                    musica.guardarCancion(
                        Cancion(id, "Canción de prueba ${indice + 1}", fecha, 180000 + indice * 30000),
                        listOf(CancionArtista(id, artistaId, 0, "Artista de prueba local"))
                    )
                }
            }
            if (db.albumCancionDao().porEdicion(albumId, releaseId).isEmpty()) {
                musica.guardarPistas(albumId, releaseId, canciones.mapIndexed { indice, id ->
                    AlbumCancion(albumId, releaseId, 1, indice + 1, id, "Pista local ${indice + 1}")
                })
            }

            // Cuenta sintética solo en Room. No se lee ni modifica soundrank.db.
            val username = "__soundrank_prueba_local__"
            val usuarioId = db.usuarioDao().porUsername(username)?.id
                ?: db.usuarioDao().insertar(Usuario(
                    nombre = "Usuario de prueba local", username = username,
                    email = "prueba-local@soundrank.invalid"
                )).toInt()
            canciones.forEachIndexed { indice, id ->
                if (resenas.deCancion(usuarioId, id) == null) {
                    resenas.guardar(Resena(
                        usuarioId = usuarioId, puntuacion = 85 + indice * 5, creadaEn = fecha,
                        cancionId = id, texto = "Reseña sintética para comprobar persistencia local."
                    ))
                }
            }
            favoritos.marcarAlbum(usuarioId, albumId, fecha)
            favoritos.marcarCancion(usuarioId, canciones.first(), fecha)
            val nombreLista = "Lista de prueba local"
            val listaId = listas.porUsuario(usuarioId).firstOrNull { it.nombre == nombreLista }?.id
                ?: listas.crear(usuarioId, nombreLista, fecha = fecha)
            val actuales = listas.cancionesOrdenadas(listaId).map { it.musicBrainzId }.toSet()
            for (id in canciones) {
                if (id !in actuales) listas.agregarCancion(listaId, id, fecha)
            }
        }
    }
}

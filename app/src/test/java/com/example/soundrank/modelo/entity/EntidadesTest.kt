package com.example.soundrank.modelo.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EntidadesTest {
    @Test
    fun puntuacionConservaDecimalesYLimites() {
        for ((almacenada, visible) in listOf(0 to 0.0, 85 to 8.5, 90 to 9.0, 100 to 10.0)) {
            val resena = Resena(usuarioId = 1, puntuacion = almacenada, creadaEn = 0, cancionId = "cancion")
            assertEquals(visible, resena.puntuacionSobreDiez(), 0.0)
        }
    }

    @Test
    fun resenaRechazaPuntuacionFueraDeEscalaInclusoAlCopiar() {
        val resena = Resena(usuarioId = 1, puntuacion = 85, creadaEn = 0, albumId = "album")
        for (puntuacion in listOf(-1, 101)) {
            assertThrows(IllegalArgumentException::class.java) { resena.copy(puntuacion = puntuacion) }
        }
    }

    @Test
    fun resenasYFavoritosExigenUnSoloDestinoValido() {
        val destinos = listOf(null to null, "cancion" to "album", "" to null, null to " ")
        for ((cancion, album) in destinos) {
            assertThrows(IllegalArgumentException::class.java) {
                Resena(usuarioId = 1, puntuacion = 85, creadaEn = 0, cancionId = cancion, albumId = album)
            }
            assertThrows(IllegalArgumentException::class.java) {
                Favorito(usuarioId = 1, creadoEn = 0, cancionId = cancion, albumId = album)
            }
        }
        Favorito(usuarioId = 1, creadoEn = 0, cancionId = "cancion")
        Favorito(usuarioId = 1, creadoEn = 0, albumId = "album")
        Resena(usuarioId = 1, puntuacion = 90, creadaEn = 0, albumId = "album")
    }

    @Test
    fun posicionesDeListaEmpiezanEnCeroYPistasEnUno() {
        ListaCancion(listaId = 1, cancionId = "cancion", posicion = 0, agregadaEn = 0)
        val pista = AlbumCancion("album", "release", 1, 1, "cancion", "Título")
        assertThrows(IllegalArgumentException::class.java) { pista.copy(numeroDisco = 0) }
        assertThrows(IllegalArgumentException::class.java) { pista.copy(posicion = 0) }
        assertThrows(IllegalArgumentException::class.java) {
            ListaCancion(listaId = 1, cancionId = "cancion", posicion = -1, agregadaEn = 0)
        }
    }
}

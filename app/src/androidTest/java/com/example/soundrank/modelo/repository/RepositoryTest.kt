package com.example.soundrank.modelo.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.soundrank.herramientas.DatosPruebaInicio
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: SoundRankDatabase
    private lateinit var musica: MusicaRepository
    private lateinit var resenas: ResenaRepository
    private lateinit var favoritos: FavoritoRepository
    private lateinit var listas: ListaRepository
    private val context get() = InstrumentationRegistry.getInstrumentation().context

    @Before
    fun preparar() {
        db = SoundRankDatabase.crearEnMemoria(context)
        musica = MusicaRepository(db)
        resenas = ResenaRepository(db)
        favoritos = FavoritoRepository(db)
        listas = ListaRepository(db)
    }

    @After
    fun cerrar() = db.close()

    private suspend fun catalogo() {
        db.usuarioDao().insertar(Usuario(id = 7, nombre = "Autor local", username = "autor", email = "autor@example.invalid"))
        musica.guardarArtista(Artista("a1", "Primero", 1))
        musica.guardarArtista(Artista("a2", "Segundo", 1))
        musica.guardarAlbum(Album("album", "Disco local", 1, releaseSeleccionadoId = "edicion"), listOf(
            AlbumArtista("album", "a2", 1, "Segundo"), AlbumArtista("album", "a1", 0, "Primero")
        ))
        for (id in listOf("c1", "c2", "c3")) {
            musica.guardarCancion(Cancion(id, "Tema $id", 1), listOf(
                CancionArtista(id, "a2", 1, "Segundo"), CancionArtista(id, "a1", 0, "Primero")
            ))
        }
    }

    @Test
    fun seleccionMixtaExpandeAlbumYEvitaCancionesDuplicadas() = runBlocking {
        catalogo()
        musica.guardarPistas("album", "edicion", listOf(
            AlbumCancion("album", "edicion", 1, 1, "c1", "Primera"),
            AlbumCancion("album", "edicion", 1, 2, "c2", "Segunda")))
        favoritos.marcarAlbum(7, "album")
        favoritos.marcarCancion(7, "c1")
        val lista = listas.crear(7, "Mezcla")
        val seleccion = listOf(Contenido("album", false, "Disco", "", null, ""),
            Contenido("c1", true, "Tema", "", null, ""))
        listas.agregarContenidosFavoritos(7, lista, seleccion)
        listas.agregarContenidosFavoritos(7, lista, seleccion)
        assertEquals(listOf("c1", "c2"), listas.cancionesOrdenadas(lista).map { it.musicBrainzId })
    }

    @Test
    fun selectorLeeTodasLasCancionesFavoritasSinPortadaNiRelacionDeAlbum() = runBlocking {
        catalogo()
        db.usuarioDao().insertar(Usuario(id = 8, nombre = "Otra", username = "otra", email = "otra@example.invalid"))
        favoritos.marcarCancion(7, "c1", 10)
        favoritos.marcarCancion(7, "c2", 20)
        favoritos.marcarCancion(7, "c3", 30)
        favoritos.marcarCancion(8, "c1")
        favoritos.marcarAlbum(7, "album")
        assertEquals(listOf("c3", "c2", "c1"), favoritos.observarCanciones(7).first().map { it.musicBrainzId })
        val lista = listas.crear(7, "Favoritas")
        listas.agregarFavoritas(7, lista, listOf("c3", "c1"))
        assertEquals(listOf("c3", "c1"), listas.cancionesOrdenadas(lista).map { it.musicBrainzId })
    }

    @Test
    fun agregarFavoritasRespetaCuentaOrdenYSeleccionCompleta() = runBlocking {
        catalogo()
        val id = listas.crear(7, "Para el viaje", "De mis favoritos")
        favoritos.marcarCancion(7, "c1")
        favoritos.marcarCancion(7, "c2")
        for ((usuario, seleccion) in listOf(8 to listOf("c1"), 7 to listOf("c1", "c3"))) {
            try {
                listas.agregarFavoritas(usuario, id, seleccion)
                fail("La selección no es válida")
            } catch (_: IllegalArgumentException) {
                assertTrue(listas.cancionesOrdenadas(id).isEmpty())
            }
        }
        listas.agregarFavoritas(7, id, listOf("c2", "c1", "c2"))
        listas.agregarFavoritas(7, id, listOf("c1"))
        assertEquals(listOf("c2", "c1"), listas.cancionesOrdenadas(id).map { it.musicBrainzId })
    }

    @Test
    fun feedIncluyeTodosLosAutoresYPerfilMuestraSoloSusColecciones() = runBlocking {
        catalogo()
        db.usuarioDao().insertar(Usuario(id = 8, nombre = "Otra persona", username = "otra", email = "otra@example.invalid"))
        val propia = resenas.guardar(Resena(usuarioId = 7, puntuacion = 85, creadaEn = 10,
            actualizadaEn = 30, cancionId = "c1", texto = "Reseña completa"))
        val ajena = resenas.guardar(Resena(usuarioId = 8, puntuacion = 90, creadaEn = 20, albumId = "album"))
        favoritos.marcarCancion(7, "c2")
        favoritos.marcarCancion(8, "c3")
        val lista = listas.crear(7, "Lista del autor")
        listas.crear(8, "Lista ajena")
        val social = SocialRepository(context, db)
        val feed = withTimeout(10000) { social.feed().first() }
        assertEquals(listOf(propia, ajena), feed.map { it.resena.id })
        assertEquals(listOf(7, 8), feed.map { it.autor.id })
        assertEquals("Reseña completa", social.resena(propia).first()!!.resena.texto)
        val perfil = withTimeout(10000) { social.perfil(7).first() }
        assertEquals(listOf("c2"), perfil.favoritos.map { it.id })
        assertEquals(listOf(propia), perfil.resenas.map { it.resena.id })
        assertEquals(listOf(lista), perfil.listas.map { it.lista.id })
        assertNull(social.resena(Long.MAX_VALUE).first())
        resenas.eliminar(propia, 7)
        assertNull(social.resena(propia).first())
    }

    private suspend fun debeRechazar(accion: suspend () -> Unit) {
        try {
            accion()
            fail("Se esperaba una restricción de SQLite")
        } catch (_: SQLiteConstraintException) {
            // La transacción debe conservar los datos anteriores.
        }
    }

    @Test
    fun roomNotificaCatalogoYCreditosOrdenadosAlRepository() = runBlocking {
        assertTrue(withTimeout(10000) { musica.observarAlbumes().first() }.isEmpty())
        val esperando = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(10000) { musica.observarCanciones().first { it.size == 3 } }
        }
        catalogo()
        val canciones = esperando.await()
        assertTrue(canciones.all { it.artistas == "Primero, Segundo" })
        assertTrue(canciones.all { it.promedioSobreDiez == null })
        val album = withTimeout(10000) { musica.observarAlbumes().first { it.isNotEmpty() } }.single()
        assertEquals("Disco local", album.album.titulo)
        assertEquals("Primero, Segundo", album.artistas)
    }

    @Test
    fun guardarResenaConservaIdYNotificaPromedioDeCancion() = runBlocking {
        catalogo()
        val original = Resena(usuarioId = 7, puntuacion = 85, creadaEn = 10, cancionId = "c1")
        val id = resenas.guardar(original)
        val esperando = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(10000) {
                musica.observarCanciones().first {
                    it.first { c -> c.cancion.musicBrainzId == "c1" }.promedioSobreDiez == 9.0
                }
            }
        }
        // Volver a guardar por usuario/contenido edita la misma fila.
        assertEquals(id, resenas.guardar(original.copy(puntuacion = 90, creadaEn = 99, actualizadaEn = 100)))
        esperando.await()
        assertEquals(1, resenas.porUsuario(7).size)
        assertEquals(10L, resenas.obtener(id)!!.creadaEn)
        val actividad = withTimeout(10000) { resenas.observarRecientes().first { it.isNotEmpty() } }.single()
        assertEquals("Autor local", actividad.autor)
        assertEquals("Tema c1", actividad.tituloContenido)
        assertEquals(9.0, actividad.resena.puntuacionSobreDiez(), 0.0)
        assertTrue(resenas.eliminar(id, 7))
        assertNull(resenas.promedioCancion("c1"))
    }

    @Test
    fun editarResenaPorIdMantieneAutorYFila() = runBlocking {
        catalogo()
        val id=resenas.guardar(Resena(usuarioId=7,puntuacion=40,creadaEn=10,albumId="album",texto="Original"))
        val anterior=resenas.paraEditar(id,7,"album",false)
        assertEquals(id,resenas.guardar(anterior.copy(puntuacion=95,texto="Editada",actualizadaEn=20)))
        val propias=withTimeout(10000) { resenas.observarPorUsuario(7).first() }
        assertEquals(1,propias.size); assertEquals(id,propias.single().id); assertEquals("Editada",propias.single().texto)
        try { resenas.paraEditar(id,8,"album",false); fail("Debe rechazar otro autor") } catch(_: IllegalArgumentException) { }
        try { resenas.paraEditar(id,7,"c1",true); fail("Debe rechazar otro contenido") } catch(_: IllegalArgumentException) { }
    }

    @Test
    fun favoritosSonIdempotentesYSePuedenQuitar() = runBlocking {
        catalogo()
        assertTrue(favoritos.marcarAlbum(7, "album", 1))
        assertTrue(favoritos.marcarCancion(7, "c1", 2))
        assertFalse(favoritos.marcarCancion(7, "c1", 999))
        val guardados = withTimeout(10000) { favoritos.observarPorUsuario(7).first { it.size == 2 } }
        assertEquals(2L, guardados.first { it.cancionId == "c1" }.creadoEn)
        assertEquals(1, favoritos.quitarAlbum(7, "album"))
        assertEquals(1, favoritos.quitarCancion(7, "c1"))
        assertTrue(favoritos.porUsuario(7).isEmpty())
    }

    @Test
    fun listasMantienenOrdenCantidadYRechazanDuplicados() = runBlocking {
        catalogo()
        val id = listas.crear(7, "  Lista local  ", fecha = 1)
        listas.agregarCancion(id, "c1", 2)
        listas.agregarCancion(id, "c2", 3)
        listas.agregarCancion(id, "c3", 4)
        debeRechazar { listas.agregarCancion(id, "c1", 5) }
        listas.reordenar(id, listOf("c3", "c1", "c2"), 6)
        assertEquals(listOf("c3", "c1", "c2"), listas.cancionesOrdenadas(id).map { it.musicBrainzId })
        assertEquals("Lista local", listas.obtener(id)!!.nombre)
        assertEquals(3, withTimeout(10000) { listas.observarPorUsuario(7).first() }.single().cantidadCanciones)
        assertTrue(listas.quitarCancion(id, "c1", 7))
        assertEquals(listOf("c3", "c2"), withTimeout(10000) { listas.observarCanciones(id).first() }.map { it.musicBrainzId })
        assertEquals(listOf(0, 1), db.listaCancionDao().entradas(id).map { it.posicion })
        assertTrue(listas.eliminar(id, 7))
        assertNotNull(musica.obtenerCancion("c3"))
    }

    @Test
    fun falloAlGuardarCreditosRevierteMetadatosYRelaciones() = runBlocking {
        catalogo()
        val anterior = musica.obtenerAlbum("album")!!
        debeRechazar {
            musica.guardarAlbum(anterior.copy(titulo = "No debe persistir"), listOf(
                AlbumArtista("album", "no-existe", 0, "Inválido")
            ))
        }
        assertEquals(anterior, musica.obtenerAlbum("album"))
        assertEquals(listOf("a1", "a2"), musica.artistasDeAlbum("album").map { it.musicBrainzId })
    }

    @Test
    fun actualizarCatalogoNoEliminaResenasFavoritosOPistas() = runBlocking {
        catalogo()
        val resenaId = resenas.guardar(Resena(usuarioId = 7, puntuacion = 0, creadaEn = 1, albumId = "album"))
        favoritos.marcarAlbum(7, "album", 1)
        musica.guardarPistas("album", "edicion", listOf(AlbumCancion("album", "edicion", 1, 1, "c1", "Primera")))
        musica.guardarAlbum(musica.obtenerAlbum("album")!!.copy(titulo = "Actualizado"))
        assertNotNull(resenas.obtener(resenaId))
        assertTrue(favoritos.esAlbumFavorito(7, "album"))
        assertEquals("c1", musica.pistasDeAlbum("album").single().cancion.musicBrainzId)
        assertEquals(2, musica.artistasDeAlbum("album").size)
    }

    @Test
    fun muestrasExplicitasSonIdempotentesYRecorrenLosCuatroRepositorios() = runBlocking {
        DatosPruebaInicio.cargar(context, db)
        DatosPruebaInicio.cargar(context, db)
        assertEquals(1, db.albumDao().todos().size)
        assertEquals(2, db.cancionDao().todos().size)
        assertEquals(2, db.resenaDao().todos().size)
        assertEquals(1, db.usuarioDao().todos().size)
        val usuarioId = db.usuarioDao().todos().single().id
        assertEquals(2, favoritos.porUsuario(usuarioId).size)
        val lista = listas.porUsuario(usuarioId).single()
        assertEquals(2, listas.cancionesOrdenadas(lista.id).size)
        val canciones = withTimeout(10000) { musica.observarCanciones().first() }
        assertEquals(setOf(8.5, 9.0), canciones.map { it.promedioSobreDiez }.toSet())
    }
}

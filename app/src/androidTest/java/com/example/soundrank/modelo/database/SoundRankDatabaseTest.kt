package com.example.soundrank.modelo.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Ejecuta el código generado por Room y las restricciones reales de SQLite. */
@RunWith(AndroidJUnit4::class)
class SoundRankDatabaseTest {
    private lateinit var db: SoundRankDatabase
    private val context: Context get() = com.example.soundrank.herramientas.contextoPruebas()
    private val usuarioId = 42

    @Before
    fun preparar(): Unit = runBlocking {
        db = SoundRankDatabase.crearEnMemoria(context)
        db.usuarioDao().insertar(Usuario(id = usuarioId, nombre = "Prueba", username = "prueba", email = "prueba@example.com"))
    }

    @After
    fun cerrar() {
        db.close()
    }

    private suspend fun catalogo() {
        db.artistaDao().insertarTodos(listOf(Artista("artista1", "Artista uno", 1), Artista("artista2", "Artista dos", 1)))
        db.albumDao().insertar(Album("album", "Álbum", 1, releaseSeleccionadoId = "edicion1"))
        db.cancionDao().insertarTodos(listOf(
            Cancion("c1", "Canción uno", 1, 180000),
            Cancion("c2", "Canción dos", 1),
            Cancion("c3", "Canción tres", 1)
        ))
    }

    private suspend fun debeRechazar(accion: suspend () -> Unit) {
        try {
            accion()
            fail("Se esperaba una restricción de SQLite")
        } catch (_: SQLiteConstraintException) {
            // Conflicto esperado: el registro previo debe permanecer intacto.
        }
    }

    private suspend fun nuevaLista(): Long =
        db.listaDao().insertar(Lista(usuarioId = usuarioId, nombre = "Mi lista", creadaEn = 1))

    @Test
    fun guardarConsultarActualizarYEliminarCatalogo() = runBlocking {
        val artista = Artista("artista", "Nombre", 1)
        val album = Album("album", "Disco", 1)
        val cancion = Cancion("cancion", "Tema", 1)
        db.artistaDao().insertar(artista)
        db.albumDao().insertar(album)
        db.cancionDao().insertar(cancion)
        assertEquals(artista, db.artistaDao().porId("artista"))
        assertEquals(album, db.albumDao().porId("album"))
        assertEquals(cancion, db.cancionDao().porId("cancion"))
        assertEquals(1, db.albumDao().actualizar(album.copy(titulo = "Disco nuevo")))
        assertEquals(1, db.cancionDao().actualizar(cancion.copy(titulo = "Tema nuevo")))
        assertEquals(1, db.artistaDao().actualizar(artista.copy(nombre = "Nombre nuevo")))
        assertEquals("Disco nuevo", db.albumDao().buscar("nuevo").single().titulo)
        assertEquals("Tema nuevo", db.cancionDao().buscar("nuevo").single().titulo)
        assertEquals("Nombre nuevo", db.artistaDao().buscar("nuevo").single().nombre)
        assertEquals(1, db.albumDao().eliminar(album))
        assertEquals(1, db.cancionDao().eliminar(cancion))
        assertEquals(1, db.artistaDao().eliminar(artista))
        assertNull(db.albumDao().porId("album"))
        assertNull(db.cancionDao().porId("cancion"))
        assertNull(db.artistaDao().porId("artista"))
    }

    @Test
    fun pistasRespetanDiscoPosicionYEdicionSeleccionada() = runBlocking {
        catalogo()
        db.albumCancionDao().insertarTodos(listOf(
            AlbumCancion("album", "edicion1", 2, 1, "c3", "Tercera"),
            AlbumCancion("album", "edicion1", 1, 2, "c2", "Segunda"),
            AlbumCancion("album", "edicion1", 1, 1, "c1", "Primera"),
            AlbumCancion("album", "edicion2", 1, 1, "c2", "Otra edición")
        ))
        val pistas = db.albumCancionDao().pistasDeEdicionSeleccionada("album")
        assertEquals(listOf("c1", "c2", "c3"), pistas.map { it.cancion.musicBrainzId })
        assertEquals(listOf("Primera", "Segunda", "Tercera"), pistas.map { it.pista.tituloPista })
        assertEquals(1, db.albumCancionDao().pistasConCanciones("album", "edicion2").size)
        assertEquals("album", db.albumCancionDao().albumesDeCancion("c2").single().musicBrainzId)
    }

    @Test
    fun creditosDeAlbumYCancionConservanOrdenYArtistas() = runBlocking {
        catalogo()
        db.albumArtistaDao().insertarTodos(listOf(
            AlbumArtista("album", "artista2", 1, "Invitado"),
            AlbumArtista("album", "artista1", 0, "Principal", " feat. ")
        ))
        db.cancionArtistaDao().insertarTodos(listOf(
            CancionArtista("c1", "artista2", 1, "Invitado"),
            CancionArtista("c1", "artista1", 0, "Principal", " feat. ")
        ))
        assertEquals(listOf("artista1", "artista2"), db.albumArtistaDao().artistas("album").map { it.musicBrainzId })
        assertEquals(listOf("artista1", "artista2"), db.cancionArtistaDao().artistas("c1").map { it.musicBrainzId })
        assertEquals(" feat. ", db.albumArtistaDao().creditos("album").first().separador)
        assertEquals("Invitado", db.cancionArtistaDao().creditos("c1").last().nombreAcreditado)
        assertEquals("album", db.albumDao().porArtista("artista1").single().musicBrainzId)
        assertEquals("c1", db.cancionDao().porArtista("artista2").single().musicBrainzId)
    }

    @Test
    fun crearResenasConLimitesYDecimales() = runBlocking {
        catalogo()
        for (puntuacion in listOf(0, 85, 90, 100)) {
            val id = db.resenaDao().insertar(Resena(usuarioId = usuarioId, puntuacion = puntuacion, creadaEn = 1, cancionId = "c1"))
            val guardada = db.resenaDao().porId(id)!!
            assertEquals(puntuacion, guardada.puntuacion)
            assertEquals(puntuacion / 10.0, db.resenaDao().promedioCancionSobreDiez("c1")!!, 0.0)
            db.resenaDao().eliminar(guardada)
        }
        assertNull(db.resenaDao().promedioCancionSobreDiez("c1"))
    }

    @Test
    fun resenasDuplicadasSeRechazanYSeEditanSinCambiarId() = runBlocking {
        catalogo()
        val cancion = Resena(usuarioId = usuarioId, puntuacion = 85, creadaEn = 1, cancionId = "c1")
        val album = Resena(usuarioId = usuarioId, puntuacion = 90, creadaEn = 1, albumId = "album")
        val id = db.resenaDao().insertar(cancion)
        db.resenaDao().insertar(album)
        debeRechazar { db.resenaDao().insertar(cancion.copy(puntuacion = 100)) }
        debeRechazar { db.resenaDao().insertar(album.copy(puntuacion = 0)) }
        val editada = db.resenaDao().porId(id)!!.copy(puntuacion = 95, texto = "Actualizada", actualizadaEn = 2)
        assertEquals(1, db.resenaDao().actualizar(editada))
        assertEquals(editada, db.resenaDao().deUsuarioEnCancion(usuarioId, "c1"))
        assertEquals(2, db.resenaDao().porUsuario(usuarioId).size)
        assertEquals(9.0, db.resenaDao().promedioAlbumSobreDiez("album")!!, 0.0)
        assertEquals(1, db.resenaDao().porAlbum("album").size)
    }

    @Test
    fun usuariosDiferentesPuedenResenarElMismoContenido() = runBlocking {
        catalogo()
        val otro = db.usuarioDao().insertar(Usuario(nombre = "Otro", username = "otro", email = "otro@example.com")).toInt()
        db.resenaDao().insertar(Resena(usuarioId = usuarioId, puntuacion = 80, creadaEn = 1, cancionId = "c1"))
        db.resenaDao().insertar(Resena(usuarioId = otro, puntuacion = 90, creadaEn = 1, cancionId = "c1"))
        assertEquals(2, db.resenaDao().porCancion("c1").size)
        assertEquals(8.5, db.resenaDao().promedioCancionSobreDiez("c1")!!, 0.0)
    }

    @Test
    fun sqlDirectoNoPermitePuntuacionesODestinosInvalidos() = runBlocking {
        catalogo()
        val sqlite = db.openHelper.writableDatabase
        val insert = """INSERT INTO resenas
            (usuarioId, puntuacion, creadaEn, actualizadaEn, cancionId, albumId, recomienda, quiereReescuchar)
            VALUES (?, ?, 1, 1, ?, ?, 0, 0)"""
        for (puntuacion in listOf(-1, 101)) {
            debeRechazar { sqlite.execSQL(insert, arrayOf<Any?>(usuarioId, puntuacion, "c1", null)) }
        }
        debeRechazar { sqlite.execSQL(insert, arrayOf<Any?>(usuarioId, 85, null, null)) }
        debeRechazar { sqlite.execSQL(insert, arrayOf<Any?>(usuarioId, 85, "c1", "album")) }
        val id = db.resenaDao().insertar(Resena(usuarioId = usuarioId, puntuacion = 85, creadaEn = 1, cancionId = "c1"))
        debeRechazar { sqlite.execSQL("UPDATE resenas SET puntuacion = 101 WHERE id = ?", arrayOf(id)) }
        debeRechazar { sqlite.execSQL("UPDATE resenas SET albumId = 'album' WHERE id = ?", arrayOf(id)) }
        assertEquals(85, db.resenaDao().porId(id)!!.puntuacion)
        assertNull(db.resenaDao().porId(id)!!.albumId)
    }

    @Test
    fun agregarYEliminarFavoritosDeAmbosTipos() = runBlocking {
        catalogo()
        val cancion = Favorito(usuarioId = usuarioId, creadoEn = 1, cancionId = "c1")
        val album = Favorito(usuarioId = usuarioId, creadoEn = 2, albumId = "album")
        db.favoritoDao().insertar(cancion)
        db.favoritoDao().insertar(album)
        assertTrue(db.favoritoDao().esCancionFavorita(usuarioId, "c1"))
        assertTrue(db.favoritoDao().esAlbumFavorito(usuarioId, "album"))
        debeRechazar { db.favoritoDao().insertar(cancion) }
        debeRechazar { db.favoritoDao().insertar(album) }
        assertEquals(listOf("album", null), db.favoritoDao().porUsuario(usuarioId).map { it.albumId })
        assertEquals(1, db.favoritoDao().quitarCancion(usuarioId, "c1"))
        assertEquals(1, db.favoritoDao().quitarAlbum(usuarioId, "album"))
        assertTrue(db.favoritoDao().porUsuario(usuarioId).isEmpty())
    }

    @Test
    fun sqlDirectoValidaDestinoDeFavoritosEnInsertYUpdate() = runBlocking {
        catalogo()
        val sqlite = db.openHelper.writableDatabase
        debeRechazar { sqlite.execSQL("INSERT INTO favoritos (usuarioId, creadoEn) VALUES (?, 1)", arrayOf(usuarioId)) }
        debeRechazar {
            sqlite.execSQL("INSERT INTO favoritos (usuarioId, creadoEn, cancionId, albumId) VALUES (?, 1, 'c1', 'album')", arrayOf(usuarioId))
        }
        val id = db.favoritoDao().insertar(Favorito(usuarioId = usuarioId, creadoEn = 1, cancionId = "c1"))
        debeRechazar { sqlite.execSQL("UPDATE favoritos SET cancionId = NULL WHERE id = ?", arrayOf(id)) }
        assertTrue(db.favoritoDao().esCancionFavorita(usuarioId, "c1"))
    }

    @Test
    fun listasMantienenOrdenAlAgregarReordenarYEliminar() = runBlocking {
        catalogo()
        val id = nuevaLista()
        val dao = db.listaCancionDao()
        dao.agregarAlFinal(id, "c1", 1)
        dao.agregarAlFinal(id, "c2", 2)
        dao.agregarAlFinal(id, "c3", 3)
        assertEquals(listOf("c1", "c2", "c3"), dao.cancionesOrdenadas(id).map { it.musicBrainzId })
        dao.reordenar(id, listOf("c3", "c1", "c2"), 4)
        assertEquals(listOf("c3", "c1", "c2"), dao.cancionesOrdenadas(id).map { it.musicBrainzId })
        assertEquals(listOf(3L, 1L, 2L), dao.entradas(id).map { it.agregadaEn })
        assertTrue(dao.quitarCancion(id, "c1", 5))
        assertEquals(listOf("c3", "c2"), dao.cancionesOrdenadas(id).map { it.musicBrainzId })
        assertEquals(listOf(0, 1), dao.entradas(id).map { it.posicion })
        assertEquals(5L, db.listaDao().porId(id)!!.actualizadaEn)
        assertEquals(id, db.listaDao().porUsuario(usuarioId).single().id)
        assertFalse(dao.quitarCancion(id, "no-existe", 6))
    }

    @Test
    fun listasRechazanCancionYPosicionDuplicadasSinPerderDatos() = runBlocking {
        catalogo()
        val id = nuevaLista()
        val dao = db.listaCancionDao()
        dao.agregarAlFinal(id, "c1", 1)
        debeRechazar { dao.agregarAlFinal(id, "c1", 2) }
        debeRechazar { dao.insertar(ListaCancion(id, "c2", 0, 2)) }
        assertEquals(listOf("c1"), dao.cancionesOrdenadas(id).map { it.musicBrainzId })
        // La misma canción sí puede estar en otra lista.
        dao.agregarAlFinal(nuevaLista(), "c1", 2)
    }

    @Test
    fun reordenarRechazaOmisionesYDuplicadosSinAlterarLaLista() = runBlocking {
        catalogo()
        val id = nuevaLista()
        val dao = db.listaCancionDao()
        dao.agregarAlFinal(id, "c1", 1)
        dao.agregarAlFinal(id, "c2", 2)
        val antes = dao.entradas(id)
        for (orden in listOf(listOf("c1"), listOf("c1", "c1"), listOf("c1", "c3"))) {
            try {
                dao.reordenar(id, orden, 3)
                fail("Se esperaba rechazar el orden")
            } catch (_: IllegalArgumentException) {
                assertEquals(antes, dao.entradas(id))
            }
        }
    }

    @Test
    fun clavesForaneasProtegenCatalogoYBorrarListaSoloQuitaAsociaciones() = runBlocking {
        catalogo()
        val id = nuevaLista()
        db.listaCancionDao().agregarAlFinal(id, "c1", 1)
        debeRechazar { db.cancionDao().eliminar(db.cancionDao().porId("c1")!!) }
        debeRechazar { db.listaCancionDao().agregarAlFinal(id, "no-existe", 2) }
        db.listaDao().eliminar(db.listaDao().porId(id)!!)
        assertTrue(db.listaCancionDao().entradas(id).isEmpty())
        assertNotNull(db.cancionDao().porId("c1"))
    }

    @Test
    fun insercionEnLoteEsAtomicaYActualizarCatalogoConservaRelaciones() = runBlocking {
        catalogo()
        val credito = AlbumArtista("album", "artista1", 0, "Principal")
        db.albumArtistaDao().insertar(credito)
        db.albumDao().actualizar(db.albumDao().porId("album")!!.copy(titulo = "Nuevo título"))
        assertEquals(listOf(credito), db.albumArtistaDao().creditos("album"))
        debeRechazar {
            db.cancionDao().insertarTodos(listOf(Cancion("nueva", "Nueva", 1), Cancion("c1", "Duplicada", 1)))
        }
        assertNull(db.cancionDao().porId("nueva"))
        assertEquals("Canción uno", db.cancionDao().porId("c1")!!.titulo)
    }

    @Test
    fun roomPersisteAlReabrirYSigueSeparadoDelLogin() = runBlocking {
        // Se trabaja exclusivamente en el almacenamiento del APK de pruebas.
        check(context.packageName.endsWith(".test"))
        // El APK de pruebas puede no tener aún el directorio databases en un dispositivo real.
        requireNotNull(context.getDatabasePath("soundrank.db").parentFile).mkdirs()
        val username = "compat_${System.nanoTime()}"
        val legacy = BaseDatos(context)
        var archivoRoom: SoundRankDatabase? = null
        try {
            assertTrue(legacy.insertarUsuario(User(
                nombre = "Cuenta existente", username = username,
                email = "$username@example.com", password = "clave-de-prueba"
            )))
            val cuentaAntes = legacy.login(username, "clave-de-prueba")!!
            archivoRoom = SoundRankDatabase.crear(context)
            assertNull(archivoRoom.usuarioDao().porUsername(username))
            val id = archivoRoom.usuarioDao().insertar(Usuario(
                nombre = "Prueba Room", username = username, email = "$username@example.com"
            )).toInt()
            archivoRoom.close()
            archivoRoom = SoundRankDatabase.crear(context)
            assertEquals(id, archivoRoom.usuarioDao().porUsername(username)!!.id)
            assertEquals(cuentaAntes, legacy.login(username, "clave-de-prueba"))
        } finally {
            // Solo quitar nuestras filas, nunca borrar archivos o tablas del login.
            archivoRoom?.let { room ->
                try {
                    room.usuarioDao().porUsername(username)?.let { room.usuarioDao().eliminar(it) }
                } finally {
                    room.close()
                }
            }
            legacy.writableDatabase.delete(BaseDatos.TABLA_USUARIOS, "username = ?", arrayOf(username))
            legacy.close()
        }
    }
}

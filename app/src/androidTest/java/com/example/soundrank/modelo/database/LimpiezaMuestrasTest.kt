package com.example.soundrank.modelo.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.soundrank.herramientas.LimpiezaMuestras
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LimpiezaMuestrasTest {
    @Test
    fun eliminaMuestrasConRelacionesSinTocarOtrosUsuarios() = runBlocking {
        val db = SoundRankDatabase.crearEnMemoria(InstrumentationRegistry.getInstrumentation().context)
        try {
            db.usuarioDao().insertar(Usuario(1, "Cuenta conservada", "cuenta", "cuenta@test.invalid"))
            db.usuarioDao().insertar(Usuario(2, "Muestra", "__soundrank_prueba_local__", "prueba-local@soundrank.invalid"))
            db.cancionDao().insertar(Cancion("local:prueba:cancion-1", "Muestra", 1))
            db.cancionDao().insertar(Cancion("contenido-conservado", "Contenido conservado", 1))
            db.albumDao().insertar(Album("local:prueba:album", "Muestra", 1))
            db.albumCancionDao().insertar(AlbumCancion("local:prueba:album", "edicion", 1, 1, "local:prueba:cancion-1", "Muestra"))
            db.resenaDao().insertar(Resena(usuarioId = 2, puntuacion = 50, creadaEn = 1, cancionId = "local:prueba:cancion-1"))
            db.resenaDao().insertar(Resena(usuarioId = 1, puntuacion = 50, creadaEn = 1, cancionId = "contenido-conservado"))
            repeat(2) { LimpiezaMuestras.ejecutar(db.openHelper.writableDatabase) }
            assertNull(db.usuarioDao().porId(2))
            assertNull(db.cancionDao().porId("local:prueba:cancion-1"))
            assertNull(db.albumDao().porId("local:prueba:album"))
            assertEquals("cuenta", db.usuarioDao().porId(1)?.username)
            assertNotNull(db.cancionDao().porId("contenido-conservado"))
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM resenas WHERE usuarioId = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
        } finally { db.close() }
    }

    @Test
    fun conservaReferenciasDeCuentasNoSinteticas() = runBlocking {
        val db = SoundRankDatabase.crearEnMemoria(InstrumentationRegistry.getInstrumentation().context)
        try {
            db.usuarioDao().insertar(Usuario(1, "Cuenta conservada", "cuenta", "cuenta@test.invalid"))
            db.cancionDao().insertar(Cancion("local:prueba:cancion-1", "Muestra", 1))
            db.resenaDao().insertar(Resena(usuarioId = 1, puntuacion = 50, creadaEn = 1, cancionId = "local:prueba:cancion-1"))
            LimpiezaMuestras.ejecutar(db.openHelper.writableDatabase)
            assertNotNull(db.usuarioDao().porId(1))
            assertNotNull(db.cancionDao().porId("local:prueba:cancion-1"))
        } finally { db.close() }
    }
}

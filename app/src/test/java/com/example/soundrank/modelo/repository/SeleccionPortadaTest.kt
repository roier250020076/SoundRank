package com.example.soundrank.modelo.repository

import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SeleccionPortadaTest {
    private fun objeto(s: String) = JsonParser.parseString(s).asJsonObject
    private val frontal = objeto("""{"images":[{"front":true,"thumbnails":{"500":"http://example.org/front-500.jpg"}}]}""")

    @Test fun grupoSinImagenPruebaEdicionesOficialesAntesDeBootlegs() = runBlocking {
        val llamadas = mutableListOf<String>()
        val selector = SeleccionPortada { tipo, id ->
            llamadas.add("$tipo/$id")
            if (tipo == "release" && id == "oficial") frontal else null
        }
        val resultado = selector.elegir(listOf(
            objeto("""{"id":"bootleg","status":"Bootleg","release-group":{"id":"grupo"}}"""),
            objeto("""{"id":"oficial","status":"Official","release-group":{"id":"grupo"}}""")))
        assertEquals(listOf("release-group/grupo", "release/oficial"), llamadas)
        assertEquals("oficial", resultado!!.release)
        assertEquals("https://example.org/front-500.jpg", resultado.url)
        assertTrue(resultado.fallback)
    }

    @Test fun falloTemporalDeUnGrupoPermiteProbarOtroConPortada() = runBlocking {
        val selector = SeleccionPortada { _, id ->
            if (id == "temporal") throw java.io.IOException("HTTP 503")
            frontal
        }
        val resultado = selector.elegir(listOf(
            objeto("""{"id":"edicion","release-group":{"id":"bueno"}}""")), "temporal")
        assertEquals("bueno", resultado!!.grupo)
        assertFalse(resultado.fallback)
    }

    @Test fun erroresTemporalesNoSeConfundenConAusenciaDeImagen() = runBlocking {
        val selector = SeleccionPortada { _, _ -> throw java.io.IOException("HTTP 503") }
        try {
            selector.elegir(emptyList(), "grupo")
            fail("Debe conservar el error temporal para reintentar pronto")
        } catch (_: java.io.IOException) { }
    }

    @Test fun usaFormatoAntiguoDeMiniaturasYContinuaSiOtraEdicionNoTieneImagen() = runBlocking {
        val selector = SeleccionPortada { tipo, id ->
            if (tipo == "release" && id == "b") objeto(
                """{"images":[{"front":true,"thumbnails":{"large":"http://example.org/cover-500.jpg"}}]}""")
            else null
        }
        val resultado = selector.elegir(listOf(
            objeto("""{"id":"a","status":"Official","release-group":{"id":"grupo"}}"""),
            objeto("""{"id":"b","status":"Official","release-group":{"id":"grupo"}}""")))
        assertEquals("b", resultado!!.release)
        assertEquals("https://example.org/cover-500.jpg", resultado.url)
        assertTrue(resultado.fallback)
    }

    @Test fun unaPortadaAnunciadaQueFallaNoImpideUsarOtraEdicion() = runBlocking {
        val rota = objeto("""{"images":[{"front":true,"image":"http://example.org/rota.jpg"}]}""")
        val selector = SeleccionPortada(imagenDisponible = { !it.endsWith("rota.jpg") }) { tipo, id ->
            if (tipo == "release-group" || id == "a") rota else frontal
        }
        val resultado = selector.elegir(listOf(
            objeto("""{"id":"a","release-group":{"id":"grupo"}}"""),
            objeto("""{"id":"b","release-group":{"id":"grupo"}}""")))
        assertEquals("b", resultado!!.release)
        assertTrue(resultado.fallback)
    }

    @Test fun grupoConocidoNoAsignaUnaEdicionDeOtroGrupo() = runBlocking {
        val selector = SeleccionPortada { _, _ -> frontal }
        val resultado = selector.elegir(listOf(
            objeto("""{"id":"edicion-ajena","release-group":{"id":"otro-grupo"}}""")), "grupo")
        assertEquals("grupo", resultado!!.grupo)
        assertNull(resultado.release)
    }
}

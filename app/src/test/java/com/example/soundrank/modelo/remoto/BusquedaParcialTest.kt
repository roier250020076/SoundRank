package com.example.soundrank.modelo.remoto
import com.google.gson.JsonParser
import com.example.soundrank.modelo.repository.TipoResultado
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.toList
import org.junit.Test
import org.junit.Assert.*
class BusquedaParcialTest {
    private fun respuesta(endpoint: String) = JsonParser.parseString(when(endpoint) {
        "recording" -> """{"recordings":[{"id":"c","title":"Cancion"}]}"""
        "release-group" -> """{"release-groups":[{"id":"a","title":"Album"}]}"""
        else -> """{"artists":[{"id":"r","name":"Artista"}]}"""
    }).asJsonObject
    @Test fun conservaCancionesYAlbumesSiArtistasFallaYReintentaSoloArtistas() = runBlocking {
        val llamadas=mutableListOf<String>(); var falla=true
        val b=BusquedaParcial { endpoint,_ -> llamadas.add(endpoint); if(endpoint=="artist" && falla) throw java.io.IOException("503"); respuesta(endpoint) }
        val estados=b.observar("Daft Punk").toList()
        assertEquals(1,estados.first().resultados.size)
        assertEquals(2,estados.last().resultados.size)
        assertEquals(setOf(TipoResultado.ARTISTA),estados.last().fallos)
        assertTrue(estados.last().completada)
        falla=false
        val final=b.observar("Daft Punk").toList().last()
        assertEquals(3,final.resultados.size); assertTrue(final.fallos.isEmpty())
        assertEquals(listOf("recording","release-group","artist","artist"),llamadas)
    }
    @Test fun falloDeAlbumNoImpideConsultarArtistas() = runBlocking {
        val b=BusquedaParcial { endpoint,_ -> if(endpoint=="release-group") throw java.io.IOException("503"); respuesta(endpoint) }
        val estado=b.observar("Nombre").toList().last()
        assertEquals(listOf(TipoResultado.CANCION,TipoResultado.ARTISTA),estado.resultados.map { it.tipo })
        assertEquals(setOf(TipoResultado.ALBUM),estado.fallos)
    }
    @Test fun erroresDeParseoNoSeConfundenConCeroResultados() = runBlocking {
        val b=BusquedaParcial { _,_ -> JsonParser.parseString("{}").asJsonObject }
        val estado=b.observar("Nombre").toList().last()
        assertTrue(estado.resultados.isEmpty()); assertEquals(3,estado.fallos.size)
    }
}

package com.example.soundrank.modelo.remoto
import com.google.gson.JsonParser
import com.google.gson.JsonParseException
import com.example.soundrank.modelo.repository.TipoResultado
import org.junit.Test
import org.junit.Assert.*
class BusquedaRespuestaTest {
    @Test fun listaAusenteEsErrorNoCero() {
        try { BusquedaRespuesta.leer(JsonParser.parseString("{}").asJsonObject,"recordings",TipoResultado.CANCION); fail() }
        catch(e: JsonParseException) { assertTrue(e.message!!.contains("recordings")) }
    }
    @Test fun listaVaciaValidaEsCero() { assertTrue(BusquedaRespuesta.leer(JsonParser.parseString("{\"artists\":[]}").asJsonObject,"artists",TipoResultado.ARTISTA).isEmpty()) }
    @Test fun mapeaTiposSinPerderMbid() {
        for((key,tipo,nombre) in listOf(Triple("recordings",TipoResultado.CANCION,"title"),Triple("release-groups",TipoResultado.ALBUM,"title"),Triple("artists",TipoResultado.ARTISTA,"name"))) {
            val o=JsonParser.parseString("""{"$key":[{"id":"mbid","$nombre":"Nombre"}]}""").asJsonObject
            val item=BusquedaRespuesta.leer(o,key,tipo).single(); assertEquals("mbid",item.id); assertEquals(tipo,item.tipo)
        }
    }
    @Test fun queryNoEnviaBarrasAntesDeLasComillas() { assertEquals("artist:\"Daft Punk\"",BusquedaRespuesta.query("Daft Punk","artist")) }
}

package com.example.soundrank.modelo.repository

import com.example.soundrank.modelo.remoto.BusquedaRespuesta
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class PortadasRepositoryTest {
    @Test fun busquedaConservaLaEdicionYElGrupoDeUnaGrabacion() {
        val datos = JsonParser.parseString("""{"recordings":[{"id":"grabacion","title":"Tema",
            "releases":[{"id":"edicion","release-group":{"id":"grupo"}}]}]}""").asJsonObject
        val fila = BusquedaRespuesta.leer(datos, "recordings", TipoResultado.CANCION).single()
        assertEquals("grabacion", fila.id)
        assertEquals("edicion", fila.releaseId)
        assertEquals("grupo", fila.grupoId)
    }
}

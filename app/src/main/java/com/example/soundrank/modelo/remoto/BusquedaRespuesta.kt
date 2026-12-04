package com.example.soundrank.modelo.remoto

/**
 * Traduce JSON MusicBrainz en ResultadoBusqueda; rechaza respuestas sin array, MBID o título.
 * query escapa barras/comillas y busca una frase en título o artista (solo nombre para artistas).
 * leer conserva todos los releases de un recording, además del primer releaseId/grupoId orientativo.
 * La selección definitiva de portada corresponde a SeleccionPortada, no a ese primer release.
 */
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.example.soundrank.modelo.repository.*
object BusquedaRespuesta {
    /** Escapa texto como frase para que la entrada no altere la estructura del query MusicBrainz. */
    fun query(texto: String, campo: String): String {
        val literal=texto.trim().replace("\\","\\\\").replace("\"","\\\"")
        val frase="\"$literal\""
        return if(campo=="artist") "artist:$frase" else "$campo:$frase OR artist:$frase"
    }
    /** Valida respuesta y conserva las ediciones del recording, además de los créditos legibles. */
    fun leer(o: JsonObject, key: String, tipo: TipoResultado): List<ResultadoBusqueda> {
        val array=o.get(key)
        if(array == null || !array.isJsonArray) throw JsonParseException("Falta la lista $key en MusicBrainz")
        return array.asJsonArray.map { element ->
            if(!element.isJsonObject) throw JsonParseException("Elemento inválido en $key")
            val item=element.asJsonObject
            val id=item.texto("id") ?: throw JsonParseException("Resultado sin MBID")
            val titulo=item.texto(if(tipo==TipoResultado.ARTISTA) "name" else "title") ?: throw JsonParseException("Resultado sin título")
            val creditos=item.lista("artist-credit").joinToString("") { (it.texto("name") ?: it.obj("artist")?.texto("name")).orEmpty()+it.texto("joinphrase").orEmpty() }
            val edicion = item.lista("releases").firstOrNull { it.texto("id") != null }
            ResultadoBusqueda(id,titulo,if(tipo==TipoResultado.ARTISTA) item.texto("country") else creditos, tipo,
                edicion?.texto("id"), edicion?.obj("release-group")?.texto("id"), item.lista("releases"))
        }
    }
}

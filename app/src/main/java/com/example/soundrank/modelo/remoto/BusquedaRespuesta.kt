package com.example.soundrank.modelo.remoto
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.example.soundrank.modelo.repository.*
object BusquedaRespuesta {
    fun query(texto: String, campo: String): String {
        val literal=texto.trim().replace("\\","\\\\").replace("\"","\\\"")
        val frase="\"$literal\""
        return if(campo=="artist") "artist:$frase" else "$campo:$frase OR artist:$frase"
    }
    fun leer(o: JsonObject, key: String, tipo: TipoResultado): List<ResultadoBusqueda> {
        val array=o.get(key)
        if(array == null || !array.isJsonArray) throw JsonParseException("Falta la lista $key en MusicBrainz")
        return array.asJsonArray.map { element ->
            if(!element.isJsonObject) throw JsonParseException("Elemento inválido en $key")
            val item=element.asJsonObject
            val id=item.texto("id") ?: throw JsonParseException("Resultado sin MBID")
            val titulo=item.texto(if(tipo==TipoResultado.ARTISTA) "name" else "title") ?: throw JsonParseException("Resultado sin título")
            val creditos=item.lista("artist-credit").joinToString("") { (it.texto("name") ?: it.obj("artist")?.texto("name")).orEmpty()+it.texto("joinphrase").orEmpty() }
            ResultadoBusqueda(id,titulo,if(tipo==TipoResultado.ARTISTA) item.texto("country") else creditos,tipo)
        }
    }
}

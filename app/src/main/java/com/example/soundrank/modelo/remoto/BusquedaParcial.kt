package com.example.soundrank.modelo.remoto
import com.example.soundrank.modelo.repository.*
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow

data class EstadoBusquedaRemota(val resultados: List<ResultadoBusqueda>, val fallos: Set<TipoResultado>, val completada: Boolean)
/** Un fallo de una categoría no elimina las respuestas de las demás. */
class BusquedaParcial(private val consultar: suspend (String,String)->JsonObject) {
    private val cache=linkedMapOf<Pair<String,String>,Pair<Long,List<ResultadoBusqueda>>>()
    fun observar(texto: String)=flow {
        val acumulados=mutableListOf<ResultadoBusqueda>()
        val fallos=mutableSetOf<TipoResultado>()
        val tipos=listOf(Triple("recording","recordings",TipoResultado.CANCION),Triple("release-group","release-groups",TipoResultado.ALBUM),Triple("artist","artists",TipoResultado.ARTISTA))
        for((index,t) in tipos.withIndex()) {
            val (endpoint,key,tipo)=t
            try {
                val clave=texto to endpoint
                val guardado=cache[clave]?.takeIf { System.currentTimeMillis()-it.first<300000 }?.second
                val filas=guardado ?: BusquedaRespuesta.leer(consultar(endpoint,BusquedaRespuesta.query(texto,if(endpoint=="release-group") "releasegroup" else endpoint)),key,tipo).also {
                    if(cache.size>=60) cache.remove(cache.keys.first())
                    cache[clave]=System.currentTimeMillis() to it
                }
                acumulados.addAll(filas)
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { fallos.add(tipo) }
            emit(EstadoBusquedaRemota(acumulados.toList(),fallos.toSet(),index==tipos.lastIndex))
        }
    }
}

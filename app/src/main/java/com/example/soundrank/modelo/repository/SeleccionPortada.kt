package com.example.soundrank.modelo.repository

/**
 * Selector de portada frontal independiente de Android y Room, probado con consultas inyectadas.
 * Ordena ediciones: Official primero, grupos sin secondary-types, fecha ascendente e ID como desempate.
 * Primero comprueba grupos distintos (incluye el conocido); después prueba releases concretos.
 * frontal exige front=true y elige thumbnail 500, large heredado o image, normalizado a HTTPS.
 * imagenDisponible descarta imágenes fallidas; un error temporal de un candidato permite probar los demás.
 * Si ninguno funciona y hubo IO, propaga el fallo para no cachearlo como ausencia definitiva.
 */

import com.example.soundrank.modelo.remoto.*
import com.google.gson.JsonObject

data class PortadaElegida(val grupo: String?, val release: String?, val url: String,
    val titulo: String, val fallback: Boolean)

class SeleccionPortada(
    private val imagenDisponible: (String) -> Boolean = { true },
    private val consultar: suspend (String, String) -> JsonObject?
) {
    /** Extrae únicamente imagen front=true; soporta miniaturas numéricas y el campo antiguo large. */
    suspend fun frontal(tipo: String, id: String): String? {
        val imagen = consultar(tipo, id)?.lista("images")?.firstOrNull { it.get("front")?.asBoolean == true }
        return (imagen?.obj("thumbnails")?.texto("500") ?: imagen?.obj("thumbnails")?.texto("large") ?: imagen?.texto("image"))
            ?.replace("http://", "https://")?.takeIf(imagenDisponible)
    }

    /** Orden determinista de ediciones para no depender del primer release recibido del servidor. */
    fun ordenar(ediciones: List<JsonObject>): List<JsonObject> = ediciones
        .filter { it.texto("id") != null }.distinctBy { it.texto("id") }
        .sortedWith(compareBy<JsonObject> { if (it.texto("status") == "Official") 0 else 1 }
            .thenBy { if ((it.obj("release-group")?.getAsJsonArray("secondary-types")?.size() ?: 0) == 0) 0 else 1 }
            .thenBy { it.texto("date").orEmpty().ifEmpty { "9999" } }
            .thenBy { it.texto("id") })

    /** Devuelve PortadaElegida con IDs y fallback; null significa que ningún candidato dio frente sin errores temporales. */
    suspend fun elegir(ediciones: List<JsonObject>, grupoConocido: String? = null): PortadaElegida? {
        var temporal: java.io.IOException? = null
        suspend fun disponible(tipo: String, id: String): String? = try { frontal(tipo, id) }
            catch (e: java.io.IOException) { temporal = e; null }
        val ordenadas = ordenar(ediciones)
        val grupos = (listOfNotNull(grupoConocido) + ordenadas.mapNotNull { it.obj("release-group")?.texto("id") }).distinct()
        for (grupo in grupos) {
            val url = disponible("release-group", grupo) ?: continue
            val release = ordenadas.firstOrNull { it.obj("release-group")?.texto("id") == grupo }
            return PortadaElegida(grupo, release?.texto("id"), url,
                release?.obj("release-group")?.texto("title") ?: release?.texto("title").orEmpty(), false)
        }
        for (release in ordenadas) {
            val id = requireNotNull(release.texto("id"))
            val url = disponible("release", id) ?: continue
            return PortadaElegida(release.obj("release-group")?.texto("id") ?: grupoConocido,
                id, url, release.obj("release-group")?.texto("title") ?: release.texto("title").orEmpty(), true)
        }
        temporal?.let { throw it }
        return null
    }
}

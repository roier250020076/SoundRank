package com.example.soundrank.modelo.repository

/**
 * Motor compartido: recording -> álbum local o releases MusicBrainz -> release-group -> CAA -> URL.
 * Primero reutiliza AlbumCancion y Album.portadaUrl; conserva releases recibidos para evitar consultas repetidas.
 * SeleccionPortada prueba frentes de grupos y luego ediciones. Una URL válida se guarda en AlbumDao.
 * Si la canción existe, guarda AlbumCancion con disco/posición reales consultados en la edición elegida.
 * Caché persistente cover_json_v3 y cover_selected_v3: éxito 7 días, ausencia/404 6 h, fallo temporal 60 s.
 * cover_image_errors_v3 evita imágenes que Coil no pudo descargar; cover_trace_v3 conserva contexto del log.
 * Mutex por URL y Deferred por contenido comparten solicitudes; Semaphore limita a 4 llamadas simultáneas.
 * SupervisorJob/IO separa resolución del ciclo de vida de una fila. SoundRankCover registra decisiones y HTTP.
 * La URL canónica se adapta a 250/500 al entregarla; los bytes pertenecen a la caché de Coil.
 */

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.*
import com.example.soundrank.modelo.remoto.*
import com.google.gson.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

internal object CoverResolucion {
    private val grabaciones = java.util.concurrent.ConcurrentHashMap<String, JsonObject>()
    /** Retiene una copia de los releases ya descargados por CatalogoRemoto; no solicita red. */
    fun conservarRecording(datos: JsonObject) {
        val id = datos.texto("id") ?: return
        if (datos.lista("releases").isNotEmpty()) grabaciones[id] = datos.deepCopy()
    }
    private val mutex = Mutex()
    private val red = kotlinx.coroutines.sync.Semaphore(4)
    private val httpLocks = java.util.concurrent.ConcurrentHashMap<String, Mutex>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendientes = mutableMapOf<String, Deferred<String?>>()

    /** Une solicitudes de la misma grabación entre pantallas y tamaños; álbumes usan grupo/release/URL. */
    private fun clave(fuente: FuentePortada) = fuente.cancion?.let { "recording:$it" }
        ?: listOf(fuente.grupo, fuente.release, fuente.url).joinToString("|")

    /** Agrupa variantes 250/500/1200 de una imagen para compartir fallos entre tamaños. */
    private fun imagenCanonica(url: String) =
        url.replace("http://", "https://").replace(Regex("-(250|500|1200)(?=\\.jpg|\\.png|$)"), "-500")

    /** Consulta caducidad de errores de descarga; true no garantiza que el servidor responda ahora. */
    private fun imagenDisponible(context: Context, url: String): Boolean =
        context.getSharedPreferences("cover_image_errors_v3", Context.MODE_PRIVATE)
            .getLong(imagenCanonica(url), 0L) <= System.currentTimeMillis()

    /** 404 permite descartar ese frente; un fallo temporal se propaga para aplicar TTL corto. */
    private fun validarImagen(context: Context, url: String): Boolean {
        if (imagenDisponible(context, url)) return true
        val estado = context.getSharedPreferences("cover_image_errors_v3", Context.MODE_PRIVATE)
            .getInt(imagenCanonica(url) + ":estado", 503)
        if (estado != 404) throw java.io.IOException("Imagen temporal HTTP $estado")
        return false
    }

    /** Coil llama por imagen fallida: registra estado y caducidad e invalida selección para probar alternativas. */
    suspend fun falloImagen(context: Context, fuente: FuentePortada, url: String, estado: Int?) {
        val app = context.applicationContext
        val plazo = if (estado == 404) 6 * 3600000L else 60000L
        app.getSharedPreferences("cover_image_errors_v3", Context.MODE_PRIVATE).edit()
            .putLong(imagenCanonica(url), System.currentTimeMillis() + plazo)
            .putInt(imagenCanonica(url) + ":estado", estado ?: 503).apply()
        mutex.withLock {
            pendientes.remove(clave(fuente))
            app.getSharedPreferences("cover_selected_v3", Context.MODE_PRIVATE).edit()
                .remove(clave(fuente)).apply()
        }
    }

    /** Obtiene JSON CAA o MusicBrainz bajo bloqueo por URL; cachea también 404 y fallos, evitando repetir HTTP al desplazar. */
    private suspend fun json(context: Context, tipo: String, id: String): JsonObject? {
        val caa = !tipo.startsWith("mb-")
        val endpoint = tipo.removePrefix("mb-")
        val url = if (caa) "https://coverartarchive.org/$endpoint/$id"
            else "https://musicbrainz.org/ws/2/$endpoint/$id?fmt=json&inc=" +
                if (endpoint == "recording") "releases+release-groups+artist-credits"
                else "recordings+release-groups+artist-credits"
        return httpLocks.getOrPut(url) { Mutex() }.withLock { withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("cover_json_v3", Context.MODE_PRIVATE)
            val cached = prefs.getString(url, null)?.let { JsonParser.parseString(it).asJsonObject }
            if (cached != null && cached.get("hasta").asLong > System.currentTimeMillis()) {
                if (cached.get("estado").asInt >= 500) throw java.io.IOException("Cover temporal")
                return@withContext cached.obj("datos")
            }
            /** Ejecuta OkHttp, cierra response con use y almacena JSON/estado/hasta; 404 devuelve null, otros errores lanzan IO. */
            suspend fun pedir(): JsonObject? {
                MusicBrainz.cliente.newCall(okhttp3.Request.Builder().url(url).build()).execute().use {
                    Log.d("SoundRankCover", "HTTP " + it.code + " " + url)
                    val datos = if (it.isSuccessful) JsonParser.parseString(it.body!!.string()).asJsonObject else null
                    val ttl = if (it.isSuccessful) 7 * 86400000L else if (it.code == 404) 6 * 3600000L else 60000L
                    prefs.edit().putString(url, JsonObject().apply {
                        addProperty("hasta", System.currentTimeMillis() + ttl)
                        addProperty("estado", if (it.isSuccessful || it.code == 404) it.code else 503)
                        if (datos != null) add("datos", datos)
                    }.toString()).apply()
                    if (!it.isSuccessful && it.code != 404) throw java.io.IOException("HTTP " + it.code)
                    return datos
                }
            }
            try {
                red.withPermit { if (caa) pedir() else MusicBrainz.solicitar { pedir() } }
            } catch (e: java.io.IOException) {
                prefs.edit().putString(url, JsonObject().apply {
                    addProperty("hasta", System.currentTimeMillis() + 60000L)
                    addProperty("estado", 503)
                }.toString()).apply()
                throw e
            }
        } }
    }

    /** Entrada compartida: prioriza portada Room, consulta caché y comparte Deferred; devuelve URL al tamaño solicitado. */
    suspend fun resolver(context: Context, fuente: FuentePortada, px: Int): String? {
        val app = context.applicationContext
        val key = clave(fuente)
        val prefs = app.getSharedPreferences("cover_selected_v3", Context.MODE_PRIVATE)
        val task = mutex.withLock {
            pendientes[key]?.takeUnless { it.isCompleted } ?: scope.async {
                val musica = MusicaRepository(SoundRankDatabase.obtenerInstancia(app))
                val local = fuente.cancion?.let { musica.relacionado(it) }
                    ?: fuente.grupo?.let { musica.obtenerAlbum(it) }
                val guardada = local?.portadaUrl
                if (guardada != null && !guardada.contains("/front") && imagenDisponible(app, guardada))
                    return@async resolverContenido(app, fuente)
                val cached = prefs.getString(key, null)?.let { JsonParser.parseString(it).asJsonObject }
                if (cached != null && cached.get("hasta").asLong > System.currentTimeMillis() &&
                    (cached.texto("url") == null || imagenDisponible(app, requireNotNull(cached.texto("url"))))) {
                    val traza = app.getSharedPreferences("cover_trace_v3", Context.MODE_PRIVATE)
                        .getString(key, "recording=" + fuente.cancion + " url=" + cached.texto("url"))
                    Log.d("SoundRankCover", traza + " cache=true")
                    return@async cached.texto("url")
                }
                var ttl = 7 * 86400000L
                val result = try { resolverContenido(app, fuente) }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        ttl = 60000L
                        Log.d("SoundRankCover", "Temporal recording=" + fuente.cancion, e)
                        null
                    }
                if (result == null && ttl != 60000L) ttl = 6 * 3600000L
                prefs.edit().putString(key, JsonObject().apply {
                    addProperty("hasta", System.currentTimeMillis() + ttl)
                    if (result != null) addProperty("url", result)
                }.toString()).apply()
                result
            }.also { tarea ->
                pendientes[key] = tarea
                tarea.invokeOnCompletion {
                    scope.launch {
                        mutex.withLock {
                            if (pendientes[key] === tarea) pendientes.remove(key)
                        }
                    }
                }
            }
        }
        return task.await()?.replace(Regex("-(250|500|1200)(?=\\.jpg|\\.png|$)"), "-$px")
    }

    /** Reconstruye relación desde Room/releases conocidos; prueba CAA y persiste solo una portada real y pistas verificadas. */
    private suspend fun resolverContenido(context: Context, fuente: FuentePortada): String? {
        val db = SoundRankDatabase.obtenerInstancia(context)
        val musica = MusicaRepository(db)
        val album = fuente.cancion?.let { musica.relacionado(it) }
            ?: fuente.grupo?.let { musica.obtenerAlbum(it) }
        val titulo = fuente.titulo ?: fuente.cancion?.let { musica.obtenerCancion(it)?.titulo } ?: album?.titulo.orEmpty()
        val directa = album?.portadaUrl ?: fuente.url
        if (directa != null && !directa.contains("/front") && imagenDisponible(context, directa)) {
            Log.d("SoundRankCover", "titulo=" + titulo + " recording=" + fuente.cancion + " grupo=" +
                (album?.musicBrainzId ?: fuente.grupo) + " release=" + (album?.releaseSeleccionadoId ?: fuente.release) +
                " url=" + directa + " fallback=Room")
            return directa.replace("http://", "https://")
        }
        val selector = SeleccionPortada(imagenDisponible = { validarImagen(context, it) }) { tipo, id ->
            json(context, tipo, id)
        }
        val grupo = album?.musicBrainzId ?: fuente.grupo
        val releaseId = album?.releaseSeleccionadoId ?: fuente.release
        val ediciones = fuente.ediciones.toMutableList()
        if (releaseId != null) ediciones.add(JsonObject().apply {
            addProperty("id", releaseId)
            if (grupo != null) add("release-group", JsonObject().apply { addProperty("id", grupo) })
        })
        if (grupo == null && releaseId != null) {
            json(context, "mb-release", releaseId)?.let { ediciones.add(0, it) }
        }
        var elegida = selector.elegir(ediciones, grupo)
        if (elegida == null) {
            if (fuente.cancion != null)
                ediciones.addAll((grabaciones[fuente.cancion] ?: json(context, "mb-recording", fuente.cancion))?.lista("releases").orEmpty())
            else if (grupo != null) {
                val datos = MusicBrainz.solicitar {
                    MusicBrainz.api.obtener("release-group", grupo, mapOf("fmt" to "json", "inc" to "releases"))
                }
                ediciones.addAll(datos.lista("releases"))
            }
            elegida = selector.elegir(ediciones, grupo)
        }
        if (elegida != null && elegida.grupo == null && elegida.release != null) {
            val detalle = json(context, "mb-release", requireNotNull(elegida.release))
            val rg = detalle?.obj("release-group")?.texto("id")
            if (rg != null)
                elegida = selector.elegir(listOf(requireNotNull(detalle)), rg) ?: elegida.copy(grupo = rg)
        }
        val encontrada = elegida
        try {
            if (encontrada != null && encontrada.grupo != null) {
                val rg = encontrada.grupo
                if (musica.obtenerAlbum(rg) == null) musica.guardarAlbum(Album(rg, encontrada.titulo.ifBlank { titulo },
                    System.currentTimeMillis(), portadaUrl = encontrada.url, releaseSeleccionadoId = encontrada.release))
                else db.albumDao().guardarPortada(rg, encontrada.url, encontrada.release)
                val recording = fuente.cancion
                val release = encontrada.release
                if (recording != null && release != null && musica.obtenerCancion(recording) != null &&
                    db.albumCancionDao().albumesDeCancion(recording).none { it.musicBrainzId == rg }) {
                    val detalle = json(context, "mb-release", release)
                    val pistas = detalle?.lista("media").orEmpty().flatMap { medio ->
                        medio.lista("tracks").filter { it.obj("recording")?.texto("id") == recording }.mapNotNull { pista ->
                            val posicion = pista.texto("position")?.toIntOrNull() ?: return@mapNotNull null
                            AlbumCancion(rg, release, medio.texto("position")?.toIntOrNull() ?: 1,
                                posicion, recording, pista.texto("title") ?: titulo)
                        }
                    }
                    db.withTransaction {
                        val existentes = db.albumCancionDao().porEdicion(rg, release)
                        db.albumCancionDao().insertarTodos(pistas.filter { pista ->
                            existentes.none { it.numeroDisco == pista.numeroDisco && it.posicion == pista.posicion }
                        })
                    }
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Log.d("SoundRankCover", "No se pudo guardar relación recording=" + fuente.cancion, e) }
        val traza = "titulo=" + titulo + " recording=" + fuente.cancion +
            " grupo=" + (elegida?.grupo ?: grupo) + " release=" + (elegida?.release ?: releaseId) +
            " url=" + elegida?.url + " fallback=" + elegida?.fallback
        context.getSharedPreferences("cover_trace_v3", Context.MODE_PRIVATE).edit()
            .putString(clave(fuente), traza).apply()
        Log.d("SoundRankCover", traza)
        return elegida?.url
    }
}

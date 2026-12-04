package com.example.soundrank.modelo.remoto

/**
 * Frontera HTTP de metadatos: Retrofit usa https://musicbrainz.org/ws/2/ y Gson devuelve JsonObject.
 * buscar GET {entity}?query=...; obtener GET {entity}/{id}?inc=...; params incluye fmt=json.
 * OkHttp añade User-Agent y Accept; registra URL/estado, con timeout conexión 15 s y lectura 25 s.
 * solicitar serializa peticiones MusicBrainz con Mutex y separación mínima de 1100 ms entre inicios.
 * CoverResolucion reutiliza cliente para JSON de Cover Art Archive; Coil descarga las imágenes por separado.
 * texto/obj/lista extraen valores opcionales del JSON. No se envían cuentas ni reseñas a esta API.
 */

import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.QueryMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay

interface MusicBrainzApi {
    @GET("{entity}") suspend fun buscar(@Path("entity") entity: String, @QueryMap params: Map<String, String>): JsonObject
    @GET("{entity}/{id}") suspend fun obtener(@Path("entity") entity: String, @Path("id") id: String, @QueryMap params: Map<String, String>): JsonObject
}
object MusicBrainz {
    const val USER_AGENT = "SoundRank/1.0 (https://github.com/roier250020076/SoundRank)"
    val cliente = OkHttpClient.Builder().addInterceptor { chain ->
        val request=chain.request().newBuilder().header("User-Agent", USER_AGENT).header("Accept","application/json").build()
        android.util.Log.d("SoundRankMB", "GET " + request.url)
        try { chain.proceed(request).also { android.util.Log.d("SoundRankMB", "HTTP " + it.code + " " + request.url) } }
        catch(e: java.io.IOException) { android.util.Log.e("SoundRankMB", "Conexión: " + request.url,e); throw e }
    }.connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build()
    val api: MusicBrainzApi = Retrofit.Builder().baseUrl("https://musicbrainz.org/ws/2/")
        .client(cliente).addConverterFactory(GsonConverterFactory.create()).build().create(MusicBrainzApi::class.java)
    private val mutex = Mutex()
    private var ultima = 0L
    suspend fun <T> solicitar(bloque: suspend () -> T): T = mutex.withLock {
        val espera = 1100 - (android.os.SystemClock.elapsedRealtime() - ultima)
        if (espera > 0) delay(espera)
        ultima = android.os.SystemClock.elapsedRealtime()
        bloque()
    }
}
fun JsonObject.texto(key: String): String? = get(key)?.takeUnless { it.isJsonNull }?.asString
fun JsonObject.obj(key: String): JsonObject? = get(key)?.takeIf { it.isJsonObject }?.asJsonObject
fun JsonObject.lista(key: String): List<JsonObject> = getAsJsonArray(key)?.mapNotNull { it.takeIf { it.isJsonObject }?.asJsonObject }.orEmpty()

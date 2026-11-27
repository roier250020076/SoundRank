package com.example.soundrank.modelo.repository
import com.example.soundrank.modelo.remoto.*
import com.google.gson.JsonParser
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
object PortadasRepository {
    private val cache=java.util.concurrent.ConcurrentHashMap<String,Pair<Long,String?>>()
    suspend fun resolver(url: String?): String? {
        if(url==null) return null
        val id=Regex("/release-group/([0-9a-fA-F-]{36})(?:/|$)").find(url)?.groupValues?.get(1) ?: return url.replace("http://","https://")
        cache[id]?.takeIf { System.currentTimeMillis()-it.first < 300000 }?.let { return it.second }
        return withContext(Dispatchers.IO) {
            try {
                MusicBrainz.cliente.newCall(Request.Builder().url("https://coverartarchive.org/release-group/$id").build()).execute().use { response ->
                    if(!response.isSuccessful) {
                        android.util.Log.d("SoundRankMB","Portada $id HTTP "+response.code)
                        if(response.code==404) cache[id]=System.currentTimeMillis() to null
                        return@withContext null
                    }
                    val body=JsonParser.parseString(response.body!!.string()).asJsonObject
                    val front=body.lista("images").firstOrNull { it.get("front")?.asBoolean==true }
                    val image=(front?.obj("thumbnails")?.texto("250") ?: front?.texto("image"))?.replace("http://","https://")
                    cache[id]=System.currentTimeMillis() to image
                    image
                }
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { android.util.Log.w("SoundRankMB","Portada no disponible $id",e); null }
        }
    }
}

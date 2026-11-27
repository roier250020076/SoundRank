package com.example.soundrank.modelo.remoto
import com.example.soundrank.modelo.repository.TipoResultado
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import retrofit2.Retrofit
import retrofit2.HttpException
import retrofit2.converter.gson.GsonConverterFactory
class BusquedaLiveTest {
    @Test fun busquedasConocidas(): Unit = runBlocking {
        assumeTrue(System.getenv("SOUNDRANK_LIVE")=="1")
        val client=OkHttpClient.Builder().addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent","SoundRank/1.0 (https://github.com/roier250020076/SoundRank)").build()) }.build()
        val api=Retrofit.Builder().baseUrl("https://musicbrainz.org/ws/2/").client(client).addConverterFactory(GsonConverterFactory.create()).build().create(MusicBrainzApi::class.java)
        for(nombre in listOf("Kendrick Lamar","Billie Eilish","Daft Punk")) {
            for((endpoint,key,tipo) in listOf(Triple("recording","recordings",TipoResultado.CANCION),Triple("release-group","release-groups",TipoResultado.ALBUM),Triple("artist","artists",TipoResultado.ARTISTA))) {
                Thread.sleep(1500)
                val params=mapOf("query" to BusquedaRespuesta.query(nombre,if(endpoint=="release-group") "releasegroup" else endpoint),"fmt" to "json","limit" to "3")
                try {
                    val rows=BusquedaRespuesta.leer(api.buscar(endpoint,params),key,tipo)
                    println("LIVE $nombre $endpoint HTTP 200 cantidad="+rows.size)
                    assertTrue("$nombre $endpoint",rows.isNotEmpty())
                } catch(e: HttpException) {
                    println("LIVE $nombre $endpoint HTTP "+e.code())
                    throw e
                }
            }
        }
    }
}

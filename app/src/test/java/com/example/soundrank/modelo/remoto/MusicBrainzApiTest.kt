package com.example.soundrank.modelo.remoto
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.MockResponse
import org.junit.Test
import org.junit.Assert.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.HttpException
class MusicBrainzApiTest {
    @Test fun consultaCodificaQueryYConservaMbid() = runBlocking {
        val server=MockWebServer()
        server.enqueue(MockResponse().setBody("""{"recordings":[{"id":"recording-id","title":"Fixture","length":123000,"artist-credit":[{"name":"Fixture artist","artist":{"id":"artist-id","name":"Fixture artist"}}]}]}"""))
        server.start()
        try {
            val api=Retrofit.Builder().baseUrl(server.url("/ws/2/")).addConverterFactory(GsonConverterFactory.create()).build().create(MusicBrainzApi::class.java)
            val response=api.buscar("recording",mapOf("query" to "artist:\"Fixture artist\"","fmt" to "json"))
            assertEquals("recording-id",response.lista("recordings").single().texto("id"))
            assertEquals("123000",response.lista("recordings").single().texto("length"))
            val request=server.takeRequest()
            assertEquals("artist:\"Fixture artist\"",request.requestUrl!!.queryParameter("query"))
            assertEquals("/ws/2/recording",request.requestUrl!!.encodedPath)
        } finally { server.shutdown() }
    }
    @Test fun errorDeServidorNoSeConvierteEnResultadosVacios() = runBlocking {
        val server=MockWebServer(); server.enqueue(MockResponse().setResponseCode(503)); server.start()
        try {
            val api=Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create()).build().create(MusicBrainzApi::class.java)
            try { api.buscar("artist",mapOf("query" to "Fixture")); fail("Debe propagar error") }
            catch(e: HttpException) { assertEquals(503,e.code()) }
        } finally { server.shutdown() }
    }
}

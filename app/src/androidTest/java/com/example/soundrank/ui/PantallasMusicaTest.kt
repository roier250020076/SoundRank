package com.example.soundrank.ui
import android.view.LayoutInflater
import android.view.ContextThemeWrapper
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.soundrank.R
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class PantallasMusicaTest {
    @Test fun layoutsContienenLosControlesDelFlujo() {
        val inst=InstrumentationRegistry.getInstrumentation()
        inst.runOnMainSync {
            val ctx=ContextThemeWrapper(inst.targetContext,R.style.Theme_SoundRank_Login)
            for((layout,ids) in listOf(
                R.layout.activity_perfil to listOf(R.id.rvResenasPerfil,R.id.rvFavoritosPerfil,R.id.tvConteoResenas),
                R.layout.activity_detalle_album to listOf(R.id.btnCalificarAlbum,R.id.btnFavorito,R.id.tvDetalleTitulo),
                R.layout.activity_calificar to listOf(R.id.tvCalificarContenido,R.id.tvCalificarArtista,R.id.btnPublicarResena),
                R.layout.activity_biblioteca to listOf(R.id.rvFavoritosBiblioteca,R.id.tvEstadoFavoritos))) {
                val view=LayoutInflater.from(ctx).inflate(layout,null)
                for(id in ids) assertNotNull(view.findViewById<android.view.View>(id))
            }
        }
    }
}

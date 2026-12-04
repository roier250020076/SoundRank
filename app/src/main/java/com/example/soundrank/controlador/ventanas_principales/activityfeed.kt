package com.example.soundrank.controlador.ventanas_principales

/**
 * Host XML activity_feed.xml con ComposeView feedContenido y barra inferior compartida.
 * SocialViewModel carga reseñas de todas las cuentas locales en onStart y detiene observación en onStop.
 * FeedSocial recibe callbacks: avatar/nombre -> abrirPerfilPublico(usuarioId); tarjeta -> abrirResena(id).
 * Ambos destinos son SocialActivity. La portada musical no representa al autor.
 */

import com.example.soundrank.controlador.viewmodel.SocialViewModel
import com.example.soundrank.ui.theme.TemaMusical
import com.example.soundrank.ui.social.FeedSocial
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.soundrank.R

class activityfeed : AppCompatActivity() {
    private val modelo: SocialViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feed)
        val root = findViewById<View>(R.id.feedRoot)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = barras.left, top = barras.top, right = barras.right, bottom = barras.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.FEED)
        findViewById<ComposeView>(R.id.feedContenido).setContent {
            TemaMusical {
                FeedSocial(modelo, abrirPerfil = { abrirPerfilPublico(it) },
                    abrirResena = { abrirResena(it) })
            }
        }
    }

    override fun onStart() { super.onStart(); modelo.cargar() }
    override fun onStop() { modelo.detener(); super.onStop() }
}

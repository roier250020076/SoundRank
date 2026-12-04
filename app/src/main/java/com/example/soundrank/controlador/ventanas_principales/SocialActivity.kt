package com.example.soundrank.controlador.ventanas_principales

/**
 * Host Compose para perfil público y detalle de reseña, con SocialViewModel.
 * abrirPerfilPublico envía usuarioId de Room; abrirResena envía resenaId (Long).
 * Callbacks conectan perfil/reseña a esta Activity, música a ContenidoNavegacion y listas a ListaActivity.
 * Editar transmite el ID de la reseña propia a Calificar; volver cierra la Activity.
 * onStart/onStop controlan la suscripción a datos locales.
 */

import com.example.soundrank.controlador.viewmodel.SocialViewModel
import com.example.soundrank.ui.theme.TemaMusical
import com.example.soundrank.ui.social.PantallaSocial
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

internal fun Activity.abrirPerfilPublico(id: Int) {
    startActivity(Intent(this, SocialActivity::class.java).putExtra("usuarioId", id))
}

internal fun Activity.abrirResena(id: Long) {
    startActivity(Intent(this, SocialActivity::class.java).putExtra("resenaId", id))
}

class SocialActivity : ComponentActivity() {
    private val modelo: SocialViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaMusical {
                PantallaSocial(modelo, volver = { finish() },
                    abrirPerfil = { abrirPerfilPublico(it) },
                    abrirResena = { abrirResena(it) },
                    abrirContenido = { ContenidoNavegacion.abrir(this, it.id, it.cancion) },
                    abrirLista = {
                        startActivity(Intent(this, ListaActivity::class.java).putExtra(ListaActivity.LISTA_ID, it))
                    },
                    editar = {
                        ContenidoNavegacion.abrir(this, it.contenido.id, it.contenido.cancion, true, it.resena.id)
                    })
            }
        }
    }

    override fun onStart() { super.onStart(); modelo.cargar() }
    override fun onStop() { modelo.detener(); super.onStop() }
}

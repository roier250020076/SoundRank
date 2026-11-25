package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R

// Controlador de la pantalla de Perfil de usuario
class activityperfil : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)

        // Configurar la barra de navegación marcando "Perfil" como pestaña activa
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.PERFIL)

        // Abrir Detalle del Álbum al presionar el álbum DAMN.
        findViewById<View>(R.id.albumDamn).setOnClickListener {
            val intent = android.content.Intent(this, activitydetallealbum::class.java)
            startActivity(intent)
        }

        // Elementos interactivos que mostrarán aviso hasta implementar edición/listas completas
        val pendientes = listOf(
            R.id.btnEditarPerfil, R.id.ivAvatarPerfil,
            R.id.statResenas, R.id.statListas, R.id.statSeguidores, R.id.statSiguiendo,
            R.id.tvVerListaFavoritos, R.id.tvVerTodasListas,
            R.id.albumSos, R.id.albumIgor, R.id.albumBlonde,
            R.id.cardLista1, R.id.cardLista2
        )

        for (id in pendientes) {
            findViewById<View>(id).setOnClickListener { proximamente() }
        }
    }

    private fun proximamente() {
        Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
    }
}

package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.soundrank.R

// Controlador de la pantalla de Inicio (la primera que se ve después de iniciar sesión)
class activityinicio : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)

        // Barra de abajo: marca "Inicio" como pestaña activa
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        // Por ahora estas pantallas todavía no existen:
        // muestran "Próximamente" hasta que se creen sus activities
        val pendientes = listOf(
            R.id.btnBuscar, R.id.barraBusqueda,
            R.id.tvVerTodo, R.id.tvSegunPuntuaciones, R.id.tvAmigos,
            // Álbumes, canciones y actividad de ejemplo
            R.id.albumGnx, R.id.albumHitMeHard, R.id.albumSos,
            R.id.cancionNotLikeUs, R.id.cancionBirds, R.id.actividadSimone
        )

        for (id in pendientes) {
            findViewById<View>(id).setOnClickListener { proximamente() }
        }
    }

    private fun proximamente() {
        Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
    }
}

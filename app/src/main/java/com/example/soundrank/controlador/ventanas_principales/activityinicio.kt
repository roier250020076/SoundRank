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

        // Enlazar componentes de la interfaz XML
        val btnBuscar = findViewById<View>(R.id.btnBuscar)
        val barraBusqueda = findViewById<View>(R.id.barraBusqueda)
        val tvVerTodo = findViewById<View>(R.id.tvVerTodo)
        val tvSegunPuntuaciones = findViewById<View>(R.id.tvSegunPuntuaciones)
        val tvAmigos = findViewById<View>(R.id.tvAmigos)
        val btnCalificar = findViewById<View>(R.id.btnCalificar)
        val navFeed = findViewById<View>(R.id.navFeed)
        val navListas = findViewById<View>(R.id.navListas)
        val navPerfil = findViewById<View>(R.id.navPerfil)

        // Álbumes y canciones de ejemplo
        val albumes = listOf(
            findViewById<View>(R.id.albumGnx),
            findViewById<View>(R.id.albumHitMeHard),
            findViewById<View>(R.id.albumSos),
            findViewById<View>(R.id.cancionNotLikeUs),
            findViewById<View>(R.id.cancionBirds),
            findViewById<View>(R.id.actividadSimone)
        )

        // Por ahora todas estas pantallas todavía no existen:
        // muestran "Próximamente" hasta que se creen sus activities
        val pendientes = listOf(
            btnBuscar, barraBusqueda, tvVerTodo, tvSegunPuntuaciones, tvAmigos,
            btnCalificar, navFeed, navListas, navPerfil
        ) + albumes

        for (vista in pendientes) {
            vista.setOnClickListener { proximamente() }
        }

        // "Inicio" no hace nada porque ya estamos en esta pantalla
    }

    private fun proximamente() {
        Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
    }
}

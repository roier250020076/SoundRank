package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R

// Controlador de la pantalla de Inicio (la primera que se ve después de iniciar sesión)
class activityinicio : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)

        // Barra de abajo: marca "Inicio" como pestaña activa
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        // Abrir Detalle del Álbum al presionar el álbum GNX
        findViewById<View>(R.id.albumGnx).setOnClickListener {
            val intent = android.content.Intent(this, activitydetallealbum::class.java)
            startActivity(intent)
        }

        // Por ahora estas pantallas todavía no existen:
        // muestran "Próximamente" hasta que se creen sus activities
        val pendientes = listOf(
            R.id.btnBuscar, R.id.barraBusqueda,
            R.id.tvVerTodo, R.id.tvSegunPuntuaciones, R.id.tvAmigos,
            R.id.albumHitMeHard, R.id.albumSos,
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

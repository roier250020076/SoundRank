package com.example.soundrank.controlador.ventanas_principales

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R

// Controlador de la pantalla de Detalle del Álbum
class activitydetallealbum : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_album)

        // Configurar la barra de navegación inferior
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        // Botón regresar (vuelve a la pantalla anterior)
        findViewById<View>(R.id.btnRegresar).setOnClickListener {
            finish()
        }

        // Botón de favorito / corazón
        val btnFavorito = findViewById<ImageView>(R.id.btnFavorito)
        var esFavorito = false

        btnFavorito.setOnClickListener {
            esFavorito = !esFavorito
            val color = getColor(if (esFavorito) R.color.sr_accent else R.color.sr_text_primary)
            val icono = if (esFavorito) R.drawable.ic_heart_filled else R.drawable.ic_heart

            btnFavorito.setImageResource(icono)
            btnFavorito.imageTintList = ColorStateList.valueOf(color)

            val mensaje = if (esFavorito) "Álbum guardado en favoritos" else "Álbum eliminado de favoritos"
            Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
        }

        // Botón "Calificar este álbum" -> abre la ventana Calificar
        findViewById<View>(R.id.btnCalificarAlbum).setOnClickListener {
            val intent = android.content.Intent(this, activitycalificar::class.java)
            startActivity(intent)
        }

        // Click listeners en canciones
        val canciones = listOf(
            R.id.cancion1, R.id.cancion2, R.id.cancion3, R.id.cancion4
        )
        for (id in canciones) {
            findViewById<View>(id).setOnClickListener {
                Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

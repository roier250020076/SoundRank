package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View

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

    }
}

package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View

import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R

// Controlador de la pantalla de Feed (reseñas de las personas que sigues)
class activityfeed : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feed)

        // Barra de abajo: marca "Feed" como pestaña activa
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.FEED)

        // ===== Filtros: solo uno puede estar seleccionado a la vez =====
        val filtros = listOf(
            findViewById<View>(R.id.chipTodo),
            findViewById<View>(R.id.chipResenas),
            findViewById<View>(R.id.chipListas)
        )
        filtros[0].isSelected = true // "Todo" seleccionado al abrir

        for (filtro in filtros) {
            filtro.setOnClickListener {
                for (otro in filtros) otro.isSelected = (otro == filtro)
                // TODO: filtrar las publicaciones cuando vengan de la base de datos
            }
        }

        findViewById<View>(R.id.tvSiguiendo).setOnClickListener {
            Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
        }
    }
}
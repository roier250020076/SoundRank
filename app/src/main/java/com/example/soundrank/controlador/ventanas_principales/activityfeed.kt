package com.example.soundrank.controlador.ventanas_principales

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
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

        // ===== Me gusta =====
        configurarLike(R.id.btnLikeSimone, R.id.ivLikeSimone, R.id.tvLikesSimone, 24)
        configurarLike(R.id.btnLikeManuel, R.id.ivLikeManuel, R.id.tvLikesManuel, 12)

        // ===== Pantallas que todavía no existen =====
        val pendientes = listOf(
            R.id.tvSiguiendo,
            R.id.albumChromakopia, R.id.albumBrat,
            R.id.btnComentariosSimone, R.id.btnComentariosManuel
        )
        for (id in pendientes) {
            findViewById<View>(id).setOnClickListener {
                Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Al tocar el corazón: se pinta de verde y suma 1; al tocarlo otra vez se quita
    private fun configurarLike(botonId: Int, iconoId: Int, contadorId: Int, likesIniciales: Int) {
        val boton = findViewById<View>(botonId)
        val icono = findViewById<ImageView>(iconoId)
        val contador = findViewById<TextView>(contadorId)

        var meGusta = false
        contador.text = likesIniciales.toString()

        boton.setOnClickListener {
            meGusta = !meGusta

            val likes = if (meGusta) likesIniciales + 1 else likesIniciales
            val color = getColor(if (meGusta) R.color.sr_accent else R.color.sr_text_primary)

            contador.text = likes.toString()
            icono.setImageResource(if (meGusta) R.drawable.ic_heart_filled else R.drawable.ic_heart)
            icono.imageTintList = ColorStateList.valueOf(color)
        }
    }
}

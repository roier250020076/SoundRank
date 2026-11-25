package com.example.soundrank.controlador.ventanas_principales

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.soundrank.R

// Barra de navegación inferior compartida por las ventanas principales.
// Cada activity llama a BarraNavegacion.configurar(this, Pestana.X) en su onCreate.
object BarraNavegacion {

    enum class Pestana { INICIO, FEED, LISTAS, PERFIL }

    fun configurar(activity: Activity, actual: Pestana) {
        // 1. Pintar de verde la pestaña de la pantalla actual
        val (iconoId, textoId) = when (actual) {
            Pestana.INICIO -> R.id.navInicioIcono to R.id.navInicioTexto
            Pestana.FEED -> R.id.navFeedIcono to R.id.navFeedTexto
            Pestana.LISTAS -> R.id.navListasIcono to R.id.navListasTexto
            Pestana.PERFIL -> R.id.navPerfilIcono to R.id.navPerfilTexto
        }
        val verde = activity.getColor(R.color.sr_accent)
        activity.findViewById<ImageView>(iconoId).imageTintList = ColorStateList.valueOf(verde)
        activity.findViewById<TextView>(textoId).setTextColor(verde)

        // 2. Qué hace cada botón
        activity.findViewById<View>(R.id.navInicio).setOnClickListener {
            abrir(activity, actual, Pestana.INICIO, activityinicio::class.java)
        }
        activity.findViewById<View>(R.id.navFeed).setOnClickListener {
            abrir(activity, actual, Pestana.FEED, activityfeed::class.java)
        }
        activity.findViewById<View>(R.id.navPerfil).setOnClickListener {
            abrir(activity, actual, Pestana.PERFIL, activityperfil::class.java)
        }
        activity.findViewById<View>(R.id.btnCalificar).setOnClickListener {
            val intent = Intent(activity, activitycalificar::class.java)
            activity.startActivity(intent)
        }

        // Estas pantallas todavía no existen
        val pendientes = listOf(R.id.navListas)
        for (id in pendientes) {
            activity.findViewById<View>(id).setOnClickListener {
                Toast.makeText(activity, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun abrir(
        activity: Activity,
        actual: Pestana,
        destino: Pestana,
        pantalla: Class<out Activity>
    ) {
        if (actual == destino) return // ya estamos en esa pantalla

        // REORDER_TO_FRONT: si la pantalla ya estaba abierta la reutiliza
        // en lugar de crear otra encima (así "atrás" no se llena de copias)
        val intent = Intent(activity, pantalla)
            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        activity.startActivity(intent)
    }
}

package com.example.soundrank.controlador.ventanas_principales

/**
 * Conecta los IDs del include_barra_navegacion.xml en cada pantalla XML.
 * navInicio -> activityinicio; navFeed -> activityfeed; navListas -> activitybiblioteca; navPerfil -> activityperfil.
 * btnCalificar (+) abre activitycalificar sin contenido seleccionado. La pestaña actual no vuelve a abrirse.
 * REORDER_TO_FRONT reutiliza una Activity existente; icono/texto activos toman sr_accent.
 */

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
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
        // Navega a Inicio, reutilizando instancia existente si corresponde.
        activity.findViewById<View>(R.id.navInicio).setOnClickListener {
            abrir(activity, actual, Pestana.INICIO, activityinicio::class.java)
        }
        // Navega al feed de reseñas de las cuentas del dispositivo.
        activity.findViewById<View>(R.id.navFeed).setOnClickListener {
            abrir(activity, actual, Pestana.FEED, activityfeed::class.java)
        }
        // Navega al perfil de la sesión actual.
        activity.findViewById<View>(R.id.navPerfil).setOnClickListener {
            abrir(activity, actual, Pestana.PERFIL, activityperfil::class.java)
        }
        // Navega a Biblioteca, donde se ven favoritos y playlists.
        activity.findViewById<View>(R.id.navListas).setOnClickListener {
            abrir(activity, actual, Pestana.LISTAS, activitybiblioteca::class.java)
        }
        // Abre Calificar sin MBID; el formulario necesita contenido seleccionado para publicar.
        activity.findViewById<View>(R.id.btnCalificar).setOnClickListener {
            val intent = Intent(activity, activitycalificar::class.java)
            activity.startActivity(intent)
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

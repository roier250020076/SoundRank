package com.example.soundrank.controlador.ventanas_principales

/**
 * Contrato único de navegación musical: recibe MBID y si corresponde a recording (cancion=true).
 * calificar=false abre activitydetallealbum; true abre activitycalificar.
 * Transmite extras mbid/cancion y resenaId opcional; no consulta HTTP ni escribe en Room.
 */
import android.app.Activity
import android.content.Intent
object ContenidoNavegacion {
    fun abrir(a: Activity, id: String, cancion: Boolean, calificar: Boolean = false, resenaId: Long? = null) {
        a.startActivity(Intent(a, if(calificar) activitycalificar::class.java else activitydetallealbum::class.java)
            .putExtra("mbid",id).putExtra("cancion",cancion).apply { resenaId?.let { putExtra("resenaId",it) } })
    }
}

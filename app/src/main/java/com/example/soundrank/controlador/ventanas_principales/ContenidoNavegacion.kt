package com.example.soundrank.controlador.ventanas_principales
import android.app.Activity
import android.content.Intent
object ContenidoNavegacion {
    fun abrir(a: Activity, id: String, cancion: Boolean, calificar: Boolean = false, resenaId: Long? = null) {
        a.startActivity(Intent(a, if(calificar) activitycalificar::class.java else activitydetallealbum::class.java)
            .putExtra("mbid",id).putExtra("cancion",cancion).apply { resenaId?.let { putExtra("resenaId",it) } })
    }
}

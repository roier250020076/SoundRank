package com.example.soundrank.controlador.ventanas_principales

/**
 * Puente XML/Compose de MisListas en Perfil y Biblioteca.
 * SesionRepository resuelve el ID de Room; ListaRepository.observarPorUsuario entrega resumen y contador.
 * Pulsar fila abre ListaActivity con extra listaId. Sin filas muestra el mensaje de estado vacío.
 * La colección se cancela al dejar STARTED y vuelve a suscribirse cuando la Activity regresa.
 */

import android.content.Intent
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.soundrank.R
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.database.relaciones.ListaResumen
import com.example.soundrank.modelo.repository.ListaRepository
import com.example.soundrank.modelo.repository.SesionRepository
import com.example.soundrank.ui.listas.MisListas
import com.example.soundrank.ui.theme.TemaMusical
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun conectarMisListas(activity: AppCompatActivity) {
    val db = SoundRankDatabase.obtenerInstancia(activity.applicationContext)
    var listas by mutableStateOf(emptyList<ListaResumen>())
    var estado by mutableStateOf("")
    activity.findViewById<ComposeView>(R.id.misListas).setContent {
        TemaMusical {
            MisListas(listas, estado) { id ->
                activity.startActivity(Intent(activity, ListaActivity::class.java)
                    .putExtra(ListaActivity.LISTA_ID, id))
            }
        }
    }
    activity.lifecycleScope.launch {
        activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                val usuario = SesionRepository(activity.applicationContext, db).usuario()
                ListaRepository(db).observarPorUsuario(usuario).collect {
                    listas = it
                    estado = if (it.isEmpty()) activity.getString(R.string.perfil_listas_vacias) else ""
                    activity.findViewById<TextView>(R.id.tvConteoListas)?.text = it.size.toString()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { estado = "No se pudieron cargar tus listas." }
        }
    }
}

package com.example.soundrank.controlador.viewmodel

/**
 * Estado observado por FeedSocial y PantallaSocial: carga, error, feed, perfil o detalle.
 * cargar cancela la suscripción anterior y resuelve la cuenta actual mediante ContenidoRepository.
 * Prioridad de extras: usuarioId -> perfil; resenaId -> reseña; ninguno -> feed local completo.
 * detener cancela trabajo al salir de la pantalla. La cancelación se propaga, no se muestra como error.
 */

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soundrank.modelo.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class SocialViewModel(app: Application, private val estado: SavedStateHandle) : AndroidViewModel(app) {
    private val repo = SocialRepository(app)
    private val contenido = ContenidoRepository(app)
    val usuarioId: Int? get() = estado["usuarioId"]
    val resenaId: Long? get() = estado["resenaId"]
    var usuarioActual by mutableStateOf<Int?>(null)
        private set
    var feed by mutableStateOf(emptyList<ResenaPublica>())
        private set
    var perfil by mutableStateOf<PerfilPublico?>(null)
        private set
    var detalle by mutableStateOf<ResenaPublica?>(null)
        private set
    var cargando by mutableStateOf(true)
        private set
    var error by mutableStateOf("")
        private set
    private var trabajo: Job? = null

    /** Inicia o reintenta la observación según extras; cancela el trabajo anterior para no duplicar suscripciones. */
    fun cargar() {
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            cargando = true
            error = ""
            try {
                usuarioActual = contenido.usuario()
                val perfilId = usuarioId
                val detalleId = resenaId
                when {
                    perfilId != null -> repo.perfil(perfilId).collect { perfil = it; cargando = false }
                    detalleId != null -> repo.resena(detalleId).collect {
                        detalle = it
                        error = if (it == null) "Esta reseña ya no está disponible." else ""
                        cargando = false
                    }
                    else -> repo.feed().collect { feed = it; cargando = false }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                error = "No se pudo cargar el contenido. Intenta de nuevo."
                cargando = false
            }
        }
    }

    /** Cancela la observación del host al pasar a onStop; no elimina estado ni datos persistentes. */
    fun detener() { trabajo?.cancel() }
}

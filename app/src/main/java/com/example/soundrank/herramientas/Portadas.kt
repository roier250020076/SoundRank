package com.example.soundrank.herramientas

/**
 * Cargador compartido de imágenes: ImageView -> PortadasRepository -> CoverResolucion -> URL -> Coil.
 * Cada vista conserva Solicitud en R.id.portadaSolicitud para no reiniciar la misma fuente al redibujar.
 * Al reciclar/detachar se cancela el trabajo de UI; la resolución compartida de CoverResolucion continúa.
 * Coil descarga/decodifica con sus cachés; al fallar informa el HTTP a alternativa y prueba otra edición.
 * Solo la solicitud vigente puede pintar la vista, evitando portadas cruzadas durante scroll.
 * 250 px por defecto en filas/tarjetas; Detalle y Calificar pasan 500. Sin éxito conserva placeholder.
 */

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.FuentePortada
import com.example.soundrank.modelo.repository.PortadasRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

object Portadas {
    private class Solicitud(val fuente: FuentePortada, val pixeles: Int,
        val placeholder: Int, var trabajo: Job? = null, var escucha: View.OnAttachStateChangeListener? = null)

    /** Enlaza una fuente a una ImageView, controla reciclaje/cancelación y aplica placeholder hasta obtener imagen. */
    fun cargar(view: ImageView, fuente: FuentePortada, pixeles: Int = 250,
        placeholder: Int = R.drawable.ic_music_placeholder) {
        val previa = view.getTag(R.id.portadaSolicitud) as? Solicitud
        if (previa?.fuente == fuente && previa.pixeles == pixeles && previa.placeholder == placeholder) return
        previa?.escucha?.let(view::removeOnAttachStateChangeListener)
        previa?.trabajo?.cancel()
        val actual = Solicitud(fuente, pixeles, placeholder)
        view.setTag(R.id.portadaSolicitud, actual)
        view.setImageResource(placeholder)
        /** Lanza colección en lifecycleScope de la vista; solo la solicitud todavía vigente puede pintar el resultado. */
        fun iniciar() {
            val owner = view.findViewTreeLifecycleOwner() ?: return
            actual.trabajo = owner.lifecycleScope.launch {
                try {
                    PortadasRepository.candidatas(view.context, fuente, pixeles).distinctUntilChanged().collectLatest { urls ->
                        var imagen: Drawable? = null
                        val pendientes = java.util.ArrayDeque(urls)
                        val intentadas = mutableSetOf<String>()
                        while (pendientes.isNotEmpty()) {
                            val url = pendientes.removeFirst()
                            if (!intentadas.add(url)) continue
                            val request = ImageRequest.Builder(view.context).data(url).size(pixeles).build()
                            val resultado = view.context.imageLoader.execute(request)
                            if (resultado is coil.request.ErrorResult) {
                                val http = resultado.throwable as? coil.network.HttpException
                                android.util.Log.d("SoundRankCover", "Imagen HTTP " + http?.response?.code +
                                    " recording=" + fuente.cancion + " url=" + url, resultado.throwable)
                                PortadasRepository.alternativa(view.context, fuente, url, pixeles, http?.response?.code)
                                    ?.let(pendientes::addLast)
                            }
                            if (resultado is SuccessResult) {
                                imagen = resultado.drawable
                                break
                            }
                        }
                        if (view.getTag(R.id.portadaSolicitud) === actual) {
                            if (imagen != null) view.setImageDrawable(imagen) else view.setImageResource(placeholder)
                        }
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { android.util.Log.d("SoundRankMB", "Portada no disponible", e) }
            }
        }
        val escucha = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = iniciar()
            override fun onViewDetachedFromWindow(v: View) { actual.trabajo?.cancel() }
        }
        actual.escucha = escucha
        view.addOnAttachStateChangeListener(escucha)
        if (view.isAttachedToWindow) iniciar()
    }
}

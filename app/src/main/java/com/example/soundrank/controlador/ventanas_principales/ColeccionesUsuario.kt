package com.example.soundrank.controlador.ventanas_principales

/**
 * Puente entre RecyclerView XML y ContenidoRepository, usado por Perfil y Biblioteca.
 * resenas=true observa las reseñas propias; false observa favoritos del usuario de SesionRepository.
 * Cada emisión reemplaza filas, actualiza estado vacío y contador. Se detiene fuera de STARTED.
 * Pulsar una reseña abre Calificar con resenaId; pulsar favorito abre Detalle musical.
 */
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.*
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.ContenidoRepository
import com.example.soundrank.controlador.ventanas_principales.adapter.ContenidoAdapter
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
object ColeccionesUsuario {
    fun conectar(a: AppCompatActivity, listaId: Int, estadoId: Int, resenas: Boolean) {
        val lista=a.findViewById<RecyclerView>(listaId)
        val estado=a.findViewById<TextView>(estadoId)
        val adapter=ContenidoAdapter { val c=it.contenido; ContenidoNavegacion.abrir(a,c.id,c.cancion,resenas,it.resenaId) }
        lista.adapter=adapter
        a.lifecycleScope.launch {
            a.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    val repo=ContenidoRepository(a.applicationContext)
                    val flow=if(resenas) repo.observarResenas() else repo.observarFavoritos()
                    flow.collect { filas ->
                        adapter.mostrar(filas); estado.isVisible=filas.isEmpty(); estado.setText(if(resenas) R.string.mb_resenas_vacias else R.string.mb_vacio)
                        if(resenas) a.findViewById<TextView>(R.id.tvConteoResenas)?.text=filas.size.toString()
                    }
                } catch(e: CancellationException) { throw e }
                catch(e: Exception) { estado.isVisible=true; estado.text=e.message ?: a.getString(R.string.mb_error) }
            }
        }
    }
}

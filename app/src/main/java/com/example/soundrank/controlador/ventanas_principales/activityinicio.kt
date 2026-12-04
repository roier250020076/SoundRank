package com.example.soundrank.controlador.ventanas_principales

/**
 * Pantalla activity_inicio.xml. Sus tres adaptadores reciben álbumes, canciones y actividad.
 * cargarTendencias solicita tres release-groups a MusicaRepository; no son rankings ni puntuaciones externas.
 * observarInicio combina Flow de Room y presenta canciones locales y reseñas recientes.
 * btnBuscar, barraBusqueda y tvVerTodo abren activitybusqueda. btnReintentarInicio recarga ambas fuentes.
 * Una tarjeta musical abre Detalle con MBID y tipo; una reseña propia abre Calificar para editar.
 * La barra inferior se conecta en BarraNavegacion. Las portadas se resuelven fuera de esta Activity.
 */

import android.os.Bundle
import android.content.Intent
import android.util.Log
import android.view.View

import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.controlador.ventanas_principales.adapter.*

import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.database.relaciones.*
import com.example.soundrank.modelo.repository.MusicaRepository
import com.example.soundrank.modelo.repository.ResenaRepository

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Primera pantalla conectada al catálogo local; no utiliza los usuarios del login. */
class activityinicio : AppCompatActivity() {
    private lateinit var db: SoundRankDatabase
    private lateinit var musica: MusicaRepository
    private lateinit var resenas: ResenaRepository
    private lateinit var albumAdapter: AlbumAdapter
    private lateinit var cancionAdapter: CancionAdapter
    private lateinit var actividadAdapter: ActividadRecienteAdapter
    private var observacion: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        db = SoundRankDatabase.obtenerInstancia(applicationContext)
        musica = MusicaRepository(db)
        resenas = ResenaRepository(db)
        albumAdapter = AlbumAdapter { ContenidoNavegacion.abrir(this,it.album.musicBrainzId,false) }
        cancionAdapter = CancionAdapter { ContenidoNavegacion.abrir(this,it.cancion.musicBrainzId,true) }
        actividadAdapter = ActividadRecienteAdapter {
            val resena=it.resena
            lifecycleScope.launch {
                try {
                    val usuario=com.example.soundrank.modelo.repository.SesionRepository(applicationContext,db).usuario()
                    val mbid=resena.cancionId ?: requireNotNull(resena.albumId)
                    val propia=resena.usuarioId == usuario
                    ContenidoNavegacion.abrir(this@activityinicio,mbid,resena.cancionId != null,propia,if(propia) resena.id else null)
                } catch(e: kotlinx.coroutines.CancellationException) { throw e }
                catch(e: Exception) { Toast.makeText(this@activityinicio,R.string.mb_abrir_resena_error,Toast.LENGTH_LONG).show() }
            }
        }
        configurarLista(R.id.rvAlbumesInicio, albumAdapter, horizontal = true)
        configurarLista(R.id.rvCancionesInicio, cancionAdapter)
        configurarLista(R.id.rvActividadInicio, actividadAdapter)

        for (id in listOf(R.id.btnBuscar, R.id.barraBusqueda, R.id.tvVerTodo)) {
            findViewById<View>(id).setOnClickListener {
                startActivity(Intent(this, activitybusqueda::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            }
        }
        // Reinicia carga de álbumes remotos y observación de canciones/reseñas locales.
        findViewById<View>(R.id.btnReintentarInicio).setOnClickListener { cargarTendencias(); observarInicio() }

        cargarTendencias()
        observarInicio()
    }

    /** Configura orientación del RecyclerView y desactiva scroll anidado dentro del contenedor principal. */
    private fun configurarLista(id: Int, adapter: RecyclerView.Adapter<*>, horizontal: Boolean = false) {
        findViewById<RecyclerView>(id).apply {
            layoutManager = LinearLayoutManager(
                this@activityinicio,
                if (horizontal) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL,
                false
            )
            this.adapter = adapter
            isNestedScrollingEnabled = false
            itemAnimator = null
        }
    }

    /** Reinicia observación ligada a STARTED; combina datos locales y actualiza secciones vacías. */
    private fun observarInicio() {
        observacion?.cancel()
        observacion = lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                findViewById<View>(R.id.progresoInicio).isVisible = true
                findViewById<View>(R.id.tvErrorInicio).isVisible = false
                findViewById<View>(R.id.btnReintentarInicio).isVisible = false
                // Previews acotadas dentro del scroll actual, no listas verticales ilimitadas.
                combine(
                    musica.observarAlbumes(limite = 12),
                    musica.observarCanciones(limite = 8),
                    resenas.observarRecientes(limite = 6)
                ) { albumes, canciones, actividad -> DatosInicio(albumes, canciones, actividad) }
                    .catch { error ->
                        Log.e("SoundRankInicio", "Error al observar Room", error)
                        findViewById<View>(R.id.progresoInicio).isVisible = false
                        findViewById<View>(R.id.tvErrorInicio).isVisible = true
                        findViewById<View>(R.id.btnReintentarInicio).isVisible = true
                    }
                    .collect { datos ->
                        findViewById<View>(R.id.progresoInicio).isVisible = false

                        cancionAdapter.submitList(datos.canciones)
                        actividadAdapter.submitList(datos.actividad)

                        mostrarSeccion(R.id.rvCancionesInicio, R.id.tvSinCancionesInicio, datos.canciones.isEmpty())
                        mostrarSeccion(R.id.rvActividadInicio, R.id.tvSinActividadInicio, datos.actividad.isEmpty())
                    }
            }
        }
    }

    /** Alterna lista/estado vacío según si el repositorio devolvió elementos. */
    private fun mostrarSeccion(listaId: Int, vacioId: Int, vacia: Boolean) {
        findViewById<View>(listaId).isVisible = !vacia
        findViewById<View>(vacioId).isVisible = vacia
    }

    /** Carga tarjetas de álbumes remotos; ofrece reintento si MusicBrainz falla. */
    private fun cargarTendencias() {
        findViewById<android.widget.TextView>(R.id.tvSinAlbumesInicio).setText(R.string.mb_cargando)
        mostrarSeccion(R.id.rvAlbumesInicio,R.id.tvSinAlbumesInicio,true)
        lifecycleScope.launch {
            try {
                val items=musica.tendencias().map { com.example.soundrank.modelo.database.relaciones.AlbumResumen(
                    com.example.soundrank.modelo.entity.Album(it.id,it.titulo,System.currentTimeMillis(),portadaUrl="https://coverartarchive.org/release-group/"+it.id+"/front-250"),it.subtitulo) }
                findViewById<android.widget.TextView>(R.id.tvSinAlbumesInicio).setText(R.string.inicio_sin_albumes)
                albumAdapter.submitList(items)
                mostrarSeccion(R.id.rvAlbumesInicio,R.id.tvSinAlbumesInicio,items.isEmpty())
            } catch(e: kotlinx.coroutines.CancellationException) { throw e }
            catch(e: Exception) { mostrarSeccion(R.id.rvAlbumesInicio,R.id.tvSinAlbumesInicio,true); findViewById<android.widget.TextView>(R.id.tvSinAlbumesInicio).setText(R.string.mb_error); findViewById<View>(R.id.btnReintentarInicio).isVisible=true }
        }
    }

    private data class DatosInicio(
        val albumes: List<AlbumResumen>,
        val canciones: List<CancionResumen>,
        val actividad: List<ResenaResumen>
    )
}

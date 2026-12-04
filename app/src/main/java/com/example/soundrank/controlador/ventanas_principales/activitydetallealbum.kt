package com.example.soundrank.controlador.ventanas_principales

/**
 * Detalle compartido de canción y álbum; infla activity_detalle_album.xml.
 * Lee extras mbid (String) y cancion (Boolean) enviados por ContenidoNavegacion.
 * cargar -> MusicaRepository.asegurar -> Room o MusicBrainz; pintar consulta contenido y reseñas locales.
 * btnFavorito alterna Favorito mediante ContenidoRepository, sin modificar la reseña.
 * btnCalificarAlbum abre Calificar con el mismo MBID/tipo; btnRegresar cierra; btnReintentarDetalle recarga.
 * onResume refresca puntuación/favorito al volver. Portadas.cargar pide 500 px para el encabezado.
 */
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ImageView
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.ContenidoRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class activitydetallealbum : AppCompatActivity() {
    private val repo by lazy { ContenidoRepository(applicationContext) }
    private val id get() = intent.getStringExtra("mbid")
    private val cancion get() = intent.getBooleanExtra("cancion",false)
    private var cargando = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_detalle_album)
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)
        // Cierra esta Activity sin guardar cambios pendientes del formulario.
        findViewById<View>(R.id.btnRegresar).setOnClickListener { finish() }
        // Vuelve a asegurar metadatos y pintar el contenido actual.
        findViewById<View>(R.id.btnReintentarDetalle).setOnClickListener { cargar() }
        // Abre Calificar enviando mbid y cancion del contenido mostrado.
        findViewById<View>(R.id.btnCalificarAlbum).setOnClickListener { id?.let { ContenidoNavegacion.abrir(this,it,cancion,true) } }
        // Alterna favorito de la cuenta en Room y refresca corazón/texto; deshabilita durante escritura.
        findViewById<View>(R.id.btnFavorito).setOnClickListener {
            lifecycleScope.launch {
                findViewById<View>(R.id.btnFavorito).isEnabled=false
                try { repo.alternar(requireNotNull(id),cancion); pintar() }
                catch(e: CancellationException) { throw e }
                catch(e: Exception) { estado(e.message ?: getString(R.string.mb_error)) }
                finally { findViewById<View>(R.id.btnFavorito).isEnabled=true }
            }
        }
    }
    override fun onResume() { super.onResume(); cargar() }
    /** Escribe mensaje de carga/error en tvDetalleEstado. */
    private fun estado(texto: String) { findViewById<TextView>(R.id.tvDetalleEstado).text=texto }
    /** Evita cargas simultáneas, exige mbid y asegura metadatos antes de pintar. */
    private fun cargar() {
        if(cargando) return
        val mbid=id ?: run { estado(getString(R.string.limpieza_seleccionar_contenido)); return }
        cargando=true
        lifecycleScope.launch {
            estado(getString(R.string.mb_cargando)); findViewById<View>(R.id.btnReintentarDetalle).isVisible=false
            try { repo.musica.asegurar(mbid,cancion); pintar(); estado("") }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) { estado(e.message ?: getString(R.string.mb_error)); findViewById<View>(R.id.btnReintentarDetalle).isVisible=true }
            finally { cargando=false }
        }
    }
    /** Lee datos locales, resuelve portada 500 px y actualiza promedio, reseña propia y corazón. */
    private suspend fun pintar() {
        val mbid=requireNotNull(id); val c=repo.contenido(mbid,cancion)
        findViewById<TextView>(R.id.tvDetalleTitulo).text=c.titulo
        findViewById<TextView>(R.id.tvDetalleArtista).text=c.artista
        findViewById<TextView>(R.id.tvDetalleMetadata).text=c.metadata
        com.example.soundrank.herramientas.Portadas.cargar(findViewById<ImageView>(R.id.ivDetallePortada), c.fuentePortada, 500)
        val promedio=repo.promedio(mbid,cancion)
        findViewById<TextView>(R.id.tvDetallePromedio).text=getString(R.string.mb_promedio,promedio?.let { "%.1f/10".format(it) } ?: getString(R.string.mb_sin_puntos))
        val propia=repo.propia(mbid,cancion)
        findViewById<TextView>(R.id.tvDetallePropia).text=getString(R.string.mb_propia,propia?.let { "%.1f/10".format(it.puntuacion/10.0) } ?: getString(R.string.mb_sin_puntos))
        findViewById<View>(R.id.btnCalificarAlbum).isEnabled=true
        val favorito = repo.esFavorito(mbid,cancion)
        findViewById<Button>(R.id.btnFavorito).apply {
            isEnabled = true
            isSelected = favorito
            setText(if (favorito) R.string.mb_quitar_favorito else R.string.mb_favorito)
            setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (favorito) R.drawable.ic_heart_filled else R.drawable.ic_heart, 0, 0, 0)
        }
    }
}

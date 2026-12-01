package com.example.soundrank.controlador.ventanas_principales
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ImageView
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import coil.load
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
        findViewById<View>(R.id.btnRegresar).setOnClickListener { finish() }
        findViewById<View>(R.id.btnReintentarDetalle).setOnClickListener { cargar() }
        findViewById<View>(R.id.btnCalificarAlbum).setOnClickListener { id?.let { ContenidoNavegacion.abrir(this,it,cancion,true) } }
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
    private fun estado(texto: String) { findViewById<TextView>(R.id.tvDetalleEstado).text=texto }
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
    private suspend fun pintar() {
        val mbid=requireNotNull(id); val c=repo.contenido(mbid,cancion)
        findViewById<TextView>(R.id.tvDetalleTitulo).text=c.titulo
        findViewById<TextView>(R.id.tvDetalleArtista).text=c.artista
        findViewById<TextView>(R.id.tvDetalleMetadata).text=c.metadata
        com.example.soundrank.herramientas.Portadas.cargar(findViewById<ImageView>(R.id.ivDetallePortada),c.portada)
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

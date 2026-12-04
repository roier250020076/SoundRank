package com.example.soundrank.controlador.ventanas_principales

/**
 * Biblioteca activity_biblioteca.xml, accesible desde Listas en la barra inferior.
 * ColeccionesUsuario presenta favoritos; conectarMisListas observa listas de la cuenta en Room.
 * Chips Favoritos/Listas/Guardado alternan secciones locales y conservan selección al recrear la pantalla.
 * Guardado muestra un estado vacío; no hay descarga de audio implementada.
 * btnCrearListaBiblioteca y btnNuevaListaBiblioteca abren ListaActivity sin listaId para crear.
 */

import android.graphics.Color
import android.os.Bundle
import android.view.View

import android.content.Intent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.example.soundrank.R

/** Biblioteca sin contenido de ejemplo. */
class activitybiblioteca : AppCompatActivity() {
    private var filtroActual = R.id.chipBibliotecaFavoritos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_biblioteca)

        // Respetar las barras del sistema y los recortes en Android moderno.
        val root = findViewById<View>(R.id.bibliotecaRoot)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val barras = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = barras.left, top = barras.top,
                right = barras.right, bottom = barras.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.LISTAS)
        findViewById<View>(R.id.barraNavegacion).setBackgroundResource(R.drawable.bg_library_nav)

        filtroActual = savedInstanceState?.getInt(CLAVE_FILTRO) ?: R.id.chipBibliotecaFavoritos
        for (id in filtros) {
            findViewById<View>(id).setOnClickListener { seleccionarFiltro(id) }
        }
        ColeccionesUsuario.conectar(this,R.id.rvFavoritosBiblioteca,R.id.tvEstadoFavoritos,false)
        seleccionarFiltro(filtroActual)
        conectarMisListas(this)

        for (id in listOf(R.id.btnCrearListaBiblioteca, R.id.btnNuevaListaBiblioteca)) {
            findViewById<View>(id).setOnClickListener {
                seleccionarFiltro(R.id.chipBibliotecaListas)
                startActivity(Intent(this, ListaActivity::class.java))
            }
        }
    }

    /** Alterna secciones sin peticiones remotas; Guardado es actualmente un mensaje vacío. */
    private fun seleccionarFiltro(id: Int) {
        filtroActual = if (id in filtros) id else R.id.chipBibliotecaFavoritos
        for (filtro in filtros) findViewById<View>(filtro).isSelected = filtro == filtroActual
        val favoritos = filtroActual == R.id.chipBibliotecaFavoritos
        findViewById<View>(R.id.seccionAlbumesBiblioteca).isVisible = favoritos
        findViewById<View>(R.id.seccionCancionesBiblioteca).isVisible = false
        findViewById<View>(R.id.seccionListasBiblioteca).isVisible =
            filtroActual != R.id.chipBibliotecaGuardado
        findViewById<View>(R.id.estadoGuardadoBiblioteca).isVisible =
            filtroActual == R.id.chipBibliotecaGuardado
    }

    /** Conserva el chip elegido al recrear la Activity. */
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(CLAVE_FILTRO, filtroActual)
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val CLAVE_FILTRO = "biblioteca_filtro"
        private val filtros = listOf(
            R.id.chipBibliotecaFavoritos, R.id.chipBibliotecaListas, R.id.chipBibliotecaGuardado
        )
    }
}

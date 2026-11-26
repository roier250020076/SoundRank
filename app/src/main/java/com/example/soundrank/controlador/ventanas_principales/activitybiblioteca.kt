package com.example.soundrank.controlador.ventanas_principales

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.example.soundrank.R

/**
 * Biblioteca de ejemplo basada en el diseño de referencia.
 * Los filtros y corazones solo cambian el estado visual de esta pantalla.
 * No accede a Room, a BaseDatos ni a la autenticación.
 */
class activitybiblioteca : AppCompatActivity() {
    private var filtroActual = R.id.chipBibliotecaFavoritos
    private var destacados = booleanArrayOf(false, false, false)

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
        destacados = savedInstanceState?.getBooleanArray(CLAVE_DESTACADOS)
            ?.takeIf { it.size == 3 } ?: booleanArrayOf(false, false, false)

        for (id in filtros) {
            findViewById<View>(id).setOnClickListener { seleccionarFiltro(id) }
        }
        seleccionarFiltro(filtroActual)

        val corazones = listOf(
            R.id.btnFavoritoBibliotecaLuther to R.string.library_song_luther,
            R.id.btnFavoritoBibliotecaNight to R.string.library_song_night,
            R.id.btnFavoritoBibliotecaBirds to R.string.library_song_birds
        )
        corazones.forEachIndexed { indice, (id, titulo) ->
            val boton = findViewById<ImageButton>(id)
            pintarCorazon(boton, indice, titulo)
            boton.setOnClickListener {
                destacados[indice] = !destacados[indice]
                pintarCorazon(boton, indice, titulo)
            }
        }

        for (id in listOf(R.id.btnCrearListaBiblioteca, R.id.btnNuevaListaBiblioteca)) {
            findViewById<View>(id).setOnClickListener {
                Toast.makeText(this, R.string.library_create_preview, Toast.LENGTH_SHORT).show()
            }
        }
        val vistasDeEjemplo = listOf(
            R.id.btnVerAlbumesBiblioteca,
            R.id.albumBibliotecaDamn, R.id.albumBibliotecaSos,
            R.id.albumBibliotecaBlonde, R.id.albumBibliotecaIgor,
            R.id.cancionBibliotecaLuther, R.id.cancionBibliotecaNight,
            R.id.cancionBibliotecaBirds, R.id.listaBibliotecaNoche, R.id.listaBibliotecaDiez
        )
        for (id in vistasDeEjemplo) {
            findViewById<View>(id).setOnClickListener {
                Toast.makeText(this, R.string.library_preview_message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun seleccionarFiltro(id: Int) {
        filtroActual = if (id in filtros) id else R.id.chipBibliotecaFavoritos
        for (filtro in filtros) findViewById<View>(filtro).isSelected = filtro == filtroActual
        val favoritos = filtroActual == R.id.chipBibliotecaFavoritos
        findViewById<View>(R.id.seccionAlbumesBiblioteca).isVisible = favoritos
        findViewById<View>(R.id.seccionCancionesBiblioteca).isVisible = favoritos
        findViewById<View>(R.id.seccionListasBiblioteca).isVisible =
            filtroActual != R.id.chipBibliotecaGuardado
        findViewById<View>(R.id.estadoGuardadoBiblioteca).isVisible =
            filtroActual == R.id.chipBibliotecaGuardado
    }

    private fun pintarCorazon(boton: ImageButton, indice: Int, titulo: Int) {
        val activo = destacados[indice]
        boton.isSelected = activo
        boton.setImageResource(if (activo) R.drawable.ic_heart_filled else R.drawable.ic_heart)
        boton.imageTintList = ColorStateList.valueOf(
            getColor(if (activo) R.color.sr_accent else R.color.sr_text_primary)
        )
        boton.contentDescription = getString(
            if (activo) R.string.library_unmark_favorite else R.string.library_mark_favorite,
            getString(titulo)
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(CLAVE_FILTRO, filtroActual)
        outState.putBooleanArray(CLAVE_DESTACADOS, destacados)
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val CLAVE_FILTRO = "biblioteca_filtro"
        private const val CLAVE_DESTACADOS = "biblioteca_destacados"
        private val filtros = listOf(
            R.id.chipBibliotecaFavoritos, R.id.chipBibliotecaListas, R.id.chipBibliotecaGuardado
        )
    }
}

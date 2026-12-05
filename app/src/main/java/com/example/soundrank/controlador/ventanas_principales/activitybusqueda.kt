package com.example.soundrank.controlador.ventanas_principales

/**
 * Pantalla activity_busqueda.xml: texto -> consulta StateFlow -> espera de 600 ms -> MusicaRepository.
 * flatMapLatest descarta la búsqueda anterior al escribir; repeatOnLifecycle observa solo estando STARTED.
 * BusquedaParcial entrega canciones, álbumes y artistas progresivamente, incluso si una categoría falla.
 * Los chips solo filtran resultados recibidos; no lanzan otra consulta HTTP.
 * btnVolverBusqueda cierra; btnLimpiarBusqueda borra el campo; ambos reintentos repiten la consulta.
 * BusquedaAdapter abre Detalle para canción/álbum. Los artistas son informativos y no navegan.
 * onSaveInstanceState conserva texto y filtro al recrear la Activity.
 */

import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.controlador.ventanas_principales.adapter.BusquedaAdapter
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.repository.MusicaRepository
import com.example.soundrank.modelo.repository.ResultadoBusqueda
import com.example.soundrank.modelo.repository.TipoResultado
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class activitybusqueda : AppCompatActivity() {
    private val consulta = MutableStateFlow("")
    private val adapter = BusquedaAdapter {
        if (it.tipo != TipoResultado.ARTISTA) {
            if (intent.getBooleanExtra("seleccionarParaResena", false)) {
                // Regresa al formulario que abrió el selector, sin crear otro detalle encima.
                setResult(android.app.Activity.RESULT_OK, android.content.Intent()
                    .putExtra("mbid", it.id)
                    .putExtra("cancion", it.tipo == TipoResultado.CANCION))
                finish()
            } else ContenidoNavegacion.abrir(this, it.id, it.tipo == TipoResultado.CANCION)
        }
    }
    private var filtro: TipoResultado? = null
    private var resultados = emptyList<ResultadoBusqueda>()
    private var fallos=emptySet<TipoResultado>()
    private var completada=false
    private var reintento = 0
    private val solicitudes = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_busqueda)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.busquedaRoot)) { view, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }
        filtro = savedInstanceState?.getString("filtro")?.let { TipoResultado.valueOf(it) }
        val campo = findViewById<EditText>(R.id.etBusqueda)
        campo.setText(savedInstanceState?.getString("consulta").orEmpty())
        consulta.value = campo.text.toString().trim()
        findViewById<RecyclerView>(R.id.rvBusqueda).adapter = adapter
        // Cierra búsqueda y vuelve a la Activity anterior; no modifica el catálogo.
        findViewById<View>(R.id.btnVolverBusqueda).setOnClickListener { finish() }
        findViewById<View>(R.id.btnLimpiarBusqueda).apply {
            isVisible = campo.text.isNotEmpty()
            setOnClickListener { campo.text.clear(); campo.requestFocus() }
        }
        campo.doAfterTextChanged {
            findViewById<View>(R.id.btnLimpiarBusqueda).isVisible = !it.isNullOrEmpty()
            consulta.value = it.toString().trim()
        }
        campo.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(campo.windowToken, 0)
                campo.clearFocus()
                true
            } else false
        }
        filtros().forEach { (id, tipo) ->
            findViewById<View>(id).setOnClickListener { filtro = tipo; pintarFiltros(); mostrarResultados() }
        }
        pintarFiltros()
        // Repite la consulta actual incrementando solicitudes; mantiene texto y filtro.
        findViewById<View>(R.id.btnReintentarBusqueda).setOnClickListener { solicitudes.value = ++reintento }
        // Reintenta categorías con la misma consulta; las respuestas válidas pueden venir de caché.
        findViewById<View>(R.id.btnReintentarParcial).setOnClickListener { solicitudes.value = ++reintento }
        val musica = MusicaRepository(SoundRankDatabase.obtenerInstancia(applicationContext))
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                solicitudes.collectLatest {
                    consulta.flatMapLatest { texto ->
                        flow {
                            resultados = emptyList()
                            fallos=emptySet()
                            completada=false
                            findViewById<View>(R.id.btnReintentarParcial).isVisible=false
                            if (texto.isBlank()) {
                                estado(R.string.busqueda_inicial_titulo, R.string.busqueda_inicial_descripcion)
                            } else {
                                estado(cargando = true)
                                delay(600)
                                musica.observarBusquedaRemota(texto).collect { emit(it) }
                            }
                        }.catch { error ->
                            Log.e("SoundRankBusqueda", "Error al consultar catálogo", error)
                            estado(R.string.busqueda_error_titulo, R.string.busqueda_error_descripcion, error = true)
                        }
                    }.collect {
                        estado(R.string.busqueda_vacia_titulo,R.string.busqueda_vacia_descripcion)
                        resultados = it.resultados
                        fallos=it.fallos
                        completada=it.completada
                        findViewById<View>(R.id.progresoBusqueda).isVisible = false
                        mostrarResultados()
                    }
                }
            }
        }
    }

    /** Mapea IDs XML a TipoResultado; null representa Todo. */
    private fun filtros() = listOf(
        R.id.chipBusquedaTodo to null,
        R.id.chipBusquedaCanciones to TipoResultado.CANCION,
        R.id.chipBusquedaAlbumes to TipoResultado.ALBUM,
        R.id.chipBusquedaArtistas to TipoResultado.ARTISTA
    )

    /** Marca chip activo y actualiza descripción de accesibilidad sin ejecutar red. */
    private fun pintarFiltros() = filtros().forEach { (id, tipo) ->
        findViewById<View>(id).apply {
            isSelected = filtro == tipo
            ViewCompat.setStateDescription(this, getString(
                if (isSelected) R.string.busqueda_filtro_seleccionado else R.string.busqueda_filtro_no_seleccionado
            ))
        }
    }

    /** Filtra en memoria, entrega filas al adaptador y distingue vacío, cargando y fallo parcial. */
    private fun mostrarResultados() {
        if (consulta.value.isBlank() || findViewById<View>(R.id.progresoBusqueda).isVisible ||
            findViewById<View>(R.id.btnReintentarBusqueda).isVisible) return
        if(resultados.isEmpty() && !completada) { estado(cargando=true); return }
        if(resultados.isEmpty() && fallos.isNotEmpty()) {
            estado(R.string.busqueda_error_titulo,R.string.busqueda_error_descripcion,error=true)
            return
        }
        val visibles = resultados.filter { filtro == null || it.tipo == filtro }
        estado(R.string.busqueda_vacia_titulo, R.string.busqueda_vacia_descripcion)
        adapter.submitList(visibles)
        findViewById<View>(R.id.rvBusqueda).isVisible = visibles.isNotEmpty()
        findViewById<View>(R.id.panelEstadoBusqueda).isVisible = visibles.isEmpty()
        if(visibles.isEmpty() && filtro in fallos) {
            findViewById<TextView>(R.id.tvEstadoBusquedaTitulo).setText(R.string.busqueda_error_titulo)
            findViewById<TextView>(R.id.tvEstadoBusquedaDescripcion).setText(R.string.busqueda_error_descripcion)
        }
        findViewById<TextView>(R.id.tvConteoBusqueda).text = resources.getQuantityString(
            R.plurals.busqueda_numero_resultados, visibles.size, visibles.size
        )
        findViewById<TextView>(R.id.tvLimiteBusqueda).apply {
            isVisible = resultados.groupingBy { it.tipo }.eachCount().values.any { it >= LIMITE }
            if(fallos.isNotEmpty()) {
                isVisible=true
                val nombres=fallos.joinToString(", ") { getString(when(it) {
                    TipoResultado.CANCION -> R.string.busqueda_canciones
                    TipoResultado.ALBUM -> R.string.busqueda_albumes
                    TipoResultado.ARTISTA -> R.string.busqueda_artistas
                }) }
                text=getString(R.string.busqueda_parcial,nombres)
            } else text = getString(R.string.busqueda_limite, LIMITE)
            this@activitybusqueda.findViewById<View>(R.id.btnReintentarParcial).isVisible=fallos.isNotEmpty() && completada
        }
    }

    /** Centraliza visibilidad de progreso/lista/error y los textos de estado. */
    private fun estado(titulo: Int = R.string.busqueda_resultados, descripcion: Int = R.string.busqueda_cargando,
                       cargando: Boolean = false, error: Boolean = false) {
        findViewById<View>(R.id.progresoBusqueda).isVisible = cargando
        findViewById<View>(R.id.panelEstadoBusqueda).isVisible = !cargando
        findViewById<View>(R.id.rvBusqueda).isVisible = false
        findViewById<View>(R.id.tvLimiteBusqueda).isVisible = false
        findViewById<View>(R.id.btnReintentarBusqueda).isVisible = error
        findViewById<TextView>(R.id.tvEstadoBusquedaTitulo).setText(titulo)
        findViewById<TextView>(R.id.tvEstadoBusquedaDescripcion).setText(descripcion)
        findViewById<TextView>(R.id.tvConteoBusqueda).setText(
            if (cargando) R.string.busqueda_cargando else R.string.busqueda_resultados
        )
    }

    /** Guarda consulta y filtro para recuperarlos tras recreación del sistema. */
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("consulta", findViewById<EditText>(R.id.etBusqueda).text.toString())
        outState.putString("filtro", filtro?.name)
        super.onSaveInstanceState(outState)
    }

    companion object { private const val LIMITE = 15 }
}

package com.example.soundrank.controlador.ventanas_principales

/**
 * Formulario activity_calificar.xml para crear o editar una reseña local.
 * Recibe mbid, cancion y resenaId opcional; ContenidoRepository.propia comprueba autor y destino.
 * SeekBar trabaja con enteros 0..100; actualizarPuntuacion muestra 0.0..10.0 y colorea diez estrellas.
 * etResena actualiza el contador; Recomiendo y Reescuchar son booleanos guardados en Resena.
 * btnPublicarResena llama repo.guardar -> ResenaRepository -> ResenaDao, conserva ID/fecha al editar.
 * guardando impide doble envío. btnRegresar termina sin guardar. Portada grande: 500 px.
 * Sin mbid no carga ni habilita el formulario; el botón + de la barra no aporta un MBID.
 */

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import android.widget.Toast
import com.example.soundrank.modelo.repository.ContenidoRepository
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R
import java.util.Locale

// Controlador para la pantalla de Calificar (Publicar Reseña)
class activitycalificar : AppCompatActivity() {

    // La búsqueda devuelve el contenido elegido a este mismo formulario.
    private val seleccionarContenido = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == android.app.Activity.RESULT_OK) {
            val datos = resultado.data ?: return@registerForActivityResult
            val mbid = datos.getStringExtra("mbid") ?: return@registerForActivityResult
            intent.putExtra("mbid", mbid)
            intent.putExtra("cancion", datos.getBooleanExtra("cancion", false))
            intent.removeExtra("resenaId")
            cargarContenido(null)
        }
    }

    private val repo by lazy { ContenidoRepository(applicationContext) }
    private var guardando = false
    private lateinit var tvRatingScore: TextView
    private lateinit var containerEstrellas: LinearLayout
    private lateinit var sbRating: SeekBar
    private lateinit var etResena: EditText
    private lateinit var tvContadorCaracteres: TextView
    private val listaEstrellas = mutableListOf<ImageView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calificar)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.calificarRoot)) { view,insets ->
            val areas=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.ime())
            view.setPadding(areas.left,areas.top,areas.right,areas.bottom)
            insets
        }
        // Configurar la barra de navegación inferior
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        // Resaltar el botón "+" en la barra de navegación
        val btnCalificarNav = findViewById<ImageView>(R.id.btnCalificar)
        btnCalificarNav?.imageTintList = ColorStateList.valueOf(getColor(R.color.sr_on_accent))
        findViewById<View>(R.id.tvCalificarContenido).setOnClickListener {
            if (!intent.hasExtra("mbid")) seleccionarContenido.launch(
                android.content.Intent(this, activitybusqueda::class.java)
                    .putExtra("seleccionarParaResena", true)
            )
        }

        // Referencias a los componentes de la vista
        tvRatingScore = findViewById(R.id.tvRatingScore)
        containerEstrellas = findViewById(R.id.containerEstrellas)
        sbRating = findViewById(R.id.sbRating)
        etResena = findViewById(R.id.etResena)
        tvContadorCaracteres = findViewById(R.id.tvContadorCaracteres)

        // 1. Botón Regresar
        // Cierra esta Activity sin guardar cambios pendientes del formulario.
        findViewById<View>(R.id.btnRegresar).setOnClickListener {
            finish()
        }

        // 2. Generar las 10 estrellas dinámicamente
        crearEstrellas()

        // 3. Configurar el SeekBar para actualizar la puntuación y las estrellas
        sbRating.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                actualizarPuntuacion(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        tvRatingScore.setText(R.string.inicio_puntuacion_vacia)

        // 4. Contador de caracteres para la reseña
        etResena.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val longitud = s?.length ?: 0
                tvContadorCaracteres.text = getString(R.string.rate_review_counter_format, longitud)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Favorito está deshabilitado en XML; se cambia desde btnFavorito de Detalle.
        // Solo estas dos etiquetas participan en la reseña guardada.
        val chips = listOf(
            findViewById<TextView>(R.id.chipRecomiendo),
            findViewById<TextView>(R.id.chipReescuchar)
        )
        for (chip in chips) {
            chip.setOnClickListener {
                chip.isSelected = !chip.isSelected
            }
        }

        cargarContenido(savedInstanceState)
    }

    /** Verifica cuenta/reseña, carga título y portada; conecta Publicar después de validar destino. */
    private fun cargarContenido(saved: Bundle?) {
        val id=intent.getStringExtra("mbid") ?: return
        val cancion=intent.getBooleanExtra("cancion",false)
        val resenaId=if(intent.hasExtra("resenaId")) intent.getLongExtra("resenaId",0) else null
        lifecycleScope.launch {
            try {
                repo.usuario()
                val propia=repo.propia(id,cancion,resenaId)
                repo.musica.asegurar(id,cancion)
                val c=repo.contenido(id,cancion)
                findViewById<TextView>(R.id.tvCalificarContenido).text=c.titulo
                findViewById<TextView>(R.id.tvCalificarArtista).text=c.artista
                findViewById<TextView>(R.id.tvCalificarTipo).setText(if(cancion) R.string.busqueda_tipo_cancion else R.string.busqueda_tipo_album)
                com.example.soundrank.herramientas.Portadas.cargar(findViewById<ImageView>(R.id.ivCalificarPortada), c.fuentePortada, 500)
                findViewById<android.widget.Button>(R.id.btnPublicarResena).setText(if(propia != null) R.string.mb_guardar_cambios else R.string.mb_guardar)
                if(saved == null) {
                    sbRating.progress=propia?.puntuacion ?: 0
                    etResena.setText(propia?.texto.orEmpty())
                    findViewById<View>(R.id.chipRecomiendo).isSelected=propia?.recomienda ?: false
                    findViewById<View>(R.id.chipReescuchar).isSelected=propia?.quiereReescuchar ?: false
                }
                actualizarPuntuacion(sbRating.progress)
                for(v in listOf<View>(sbRating,etResena,findViewById(R.id.btnPublicarResena),findViewById(R.id.chipRecomiendo),findViewById(R.id.chipReescuchar))) v.isEnabled=true
                // Envía puntuación, texto y opciones al repositorio; actualiza la reseña previa si existe.
                findViewById<View>(R.id.btnPublicarResena).setOnClickListener {
                    if(!guardando) lifecycleScope.launch {
                        guardando=true; it.isEnabled=false
                        try {
                            repo.guardar(id,cancion,sbRating.progress,etResena.text.toString(),findViewById<View>(R.id.chipRecomiendo).isSelected,findViewById<View>(R.id.chipReescuchar).isSelected,propia?.id)
                            Toast.makeText(this@activitycalificar,R.string.mb_guardada,Toast.LENGTH_SHORT).show(); finish()
                        } catch(e: CancellationException) { throw e }
                        catch(e: Exception) { Toast.makeText(this@activitycalificar,e.message ?: getString(R.string.mb_error),Toast.LENGTH_LONG).show() }
                        finally { guardando=false; it.isEnabled=true }
                    }
                }
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { Toast.makeText(this@activitycalificar,e.message ?: getString(R.string.mb_error),Toast.LENGTH_LONG).show() }
        }
    }

    /** Crea diez ImageView decorativos; su color representa la puntuación del SeekBar. */
    private fun crearEstrellas() {
        containerEstrellas.removeAllViews()
        listaEstrellas.clear()

        val tamanoPx = (20 * resources.displayMetrics.density).toInt()
        val margenPx = (2 * resources.displayMetrics.density).toInt()

        repeat(10) {
            val estrella = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(tamanoPx, tamanoPx).apply {
                    setMargins(margenPx, 0, margenPx, 0)
                }
                setImageResource(R.drawable.ic_star)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            containerEstrellas.addView(estrella)
            listaEstrellas.add(estrella)
        }
    }

    /** Convierte entero 0..100 a decimal sobre diez y redondea número de estrellas visibles. */
    private fun actualizarPuntuacion(progreso: Int) {
        val score = progreso / 10.0f
        tvRatingScore.text = String.format(Locale.US, "%.1f", score)

        val colorVerde = getColor(R.color.sr_accent)
        val colorInactivo = getColor(R.color.sr_surface_stroke)

        val estrellasLlenas = (score + 0.5f).toInt()
        for (i in 0 until 10) {
            val color = if (i < estrellasLlenas) colorVerde else colorInactivo
            listaEstrellas[i].imageTintList = ColorStateList.valueOf(color)
        }
    }
}

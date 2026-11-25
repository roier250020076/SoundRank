package com.example.soundrank.controlador.ventanas_principales

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R
import java.util.Locale

// Controlador para la pantalla de Calificar (Publicar Reseña)
class activitycalificar : AppCompatActivity() {

    private lateinit var tvRatingScore: TextView
    private lateinit var containerEstrellas: LinearLayout
    private lateinit var sbRating: SeekBar
    private lateinit var etResena: EditText
    private lateinit var tvContadorCaracteres: TextView
    private val listaEstrellas = mutableListOf<ImageView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calificar)

        // Configurar la barra de navegación inferior
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.INICIO)

        // Resaltar el botón "+" en la barra de navegación
        val btnCalificarNav = findViewById<ImageView>(R.id.btnCalificar)
        btnCalificarNav?.imageTintList = ColorStateList.valueOf(getColor(R.color.sr_accent))

        // Referencias a los componentes de la vista
        tvRatingScore = findViewById(R.id.tvRatingScore)
        containerEstrellas = findViewById(R.id.containerEstrellas)
        sbRating = findViewById(R.id.sbRating)
        etResena = findViewById(R.id.etResena)
        tvContadorCaracteres = findViewById(R.id.tvContadorCaracteres)

        // 1. Botón Regresar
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
        actualizarPuntuacion(sbRating.progress)

        // 4. Contador de caracteres para la reseña
        etResena.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val longitud = s?.length ?: 0
                tvContadorCaracteres.text = getString(R.string.rate_review_counter_format, longitud)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // 5. Chips / Etiquetas seleccionables
        val chips = listOf(
            findViewById<TextView>(R.id.chipFavorito),
            findViewById<TextView>(R.id.chipRecomiendo),
            findViewById<TextView>(R.id.chipReescuchar)
        )
        for (chip in chips) {
            chip.setOnClickListener {
                chip.isSelected = !chip.isSelected
            }
        }

        // 6. Botón "Publicar reseña"
        findViewById<View>(R.id.btnPublicarResena).setOnClickListener {
            Toast.makeText(this, R.string.rate_published_toast, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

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

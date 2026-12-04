package com.example.soundrank.controlador.ventanas_principales

/**
 * Formulario activity_editar_perfil.xml: edita nombre visible y biografía de la cuenta autenticada.
 * PerfilLocal usa el ID del login como clave; guardar no cambia username, correo ni contraseña.
 * btnGuardarPerfil valida nombre, escribe preferencias en Dispatchers.IO y vuelve si commit fue exitoso.
 * btnCancelarPerfil y Atrás llaman salir: si hay cambios preguntan si descartarlos.
 * El botón positivo del diálogo cierra; el negativo permite seguir editando.
 */

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.soundrank.R
import com.example.soundrank.herramientas.PerfilLocal
import com.example.soundrank.herramientas.SesionUsuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class activityeditarperfil : AppCompatActivity() {
    private lateinit var perfil: PerfilLocal
    private lateinit var nombre: EditText
    private lateinit var bio: EditText
    private var guardando = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar_perfil)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.editarPerfilRoot)) { view, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }
        val sesion = SesionUsuario(applicationContext)
        val id = sesion.id
        if (id == null) {
            startActivity(android.content.Intent(this,
                com.example.soundrank.controlador.autenticacion.activitylogin::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            return
        }
        perfil = PerfilLocal(applicationContext, id, sesion.nombre)
        nombre = findViewById(R.id.etNombrePerfil)
        bio = findViewById(R.id.etBiografiaPerfil)
        nombre.setText(perfil.nombre)
        bio.setText(perfil.biografia)
        // Comprueba cambios pendientes y ofrece descartarlos antes de volver.
        findViewById<View>(R.id.btnCancelarPerfil).setOnClickListener { salir() }
        // Valida formulario y persiste nombre/biografía de esta cuenta.
        findViewById<View>(R.id.btnGuardarPerfil).setOnClickListener { guardar() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = salir()
        })
    }

    /** Si hay cambios sin guardar muestra diálogo de descarte; bloquea salida mientras escribe. */
    private fun salir() {
        if (guardando) return
        if (nombre.text.toString() != perfil.nombre || bio.text.toString() != perfil.biografia) {
            AlertDialog.Builder(this).setMessage(R.string.editar_perfil_descartar)
                .setPositiveButton(R.string.editar_perfil_salir) { _, _ -> finish() }
                .setNegativeButton(R.string.editar_perfil_seguir, null).show()
        } else finish()
    }

    /** Valida nombre no vacío, guarda preferencias fuera del hilo principal y cierra solo con éxito. */
    private fun guardar() {
        if (guardando) return
        val nuevoNombre = nombre.text.toString().trim()
        if (nuevoNombre.isBlank()) {
            nombre.error = getString(R.string.editar_perfil_nombre_error)
            nombre.requestFocus()
            return
        }
        val nuevaBio = bio.text.toString().trim()
        guardando = true
        findViewById<View>(R.id.btnGuardarPerfil).isEnabled = false
        lifecycleScope.launch {
            val exito = withContext(Dispatchers.IO) { perfil.guardar(nuevoNombre, nuevaBio) }
            guardando = false
            findViewById<View>(R.id.btnGuardarPerfil).isEnabled = true
            Toast.makeText(this@activityeditarperfil,
                if (exito) R.string.editar_perfil_guardado else R.string.editar_perfil_error,
                Toast.LENGTH_SHORT).show()
            if (exito) finish()
        }
    }

}

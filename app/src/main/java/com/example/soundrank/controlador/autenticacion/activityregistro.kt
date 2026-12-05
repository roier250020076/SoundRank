package com.example.soundrank.controlador.autenticacion

/**
 * Formulario activity_register.xml, abierto por tvRegister del login.
 * btnRegister valida campos, correo, confirmación y duplicados; crea User y lo inserta en BaseDatos.
 * btnBack y tvLogin cierran esta Activity; un registro correcto también regresa al login.
 * Crear la cuenta no crea automáticamente favoritos ni filas de Usuario en Room.
 */

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R
import com.example.soundrank.modelo.database.BaseDatos
import com.example.soundrank.modelo.entity.User

// Controlador para gestionar la creación de nuevos usuarios
class activityregistro : AppCompatActivity() {

    private lateinit var db: BaseDatos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        db = BaseDatos(this)

        // Enlazar componentes de la interfaz XML
        val etNombre = findViewById<EditText>(R.id.etName)
        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val tvIrALogin = findViewById<TextView>(R.id.tvLogin)

        // Botón "Crear cuenta"
        btnRegister.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val username = etUsername.text.toString().trim().removePrefix("@")
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            // Limpia errores anteriores y enfoca el primer campo que necesita corregirse.
            val campos = listOf(etNombre, etUsername, etEmail, etPassword, etConfirmPassword)
            campos.forEach { it.error = null }
            fun error(campo: EditText, mensaje: String) {
                campo.error = mensaje
                campo.requestFocus()
            }

            // 1. Validar que los campos no estén vacíos
            val vacio = campos.zip(listOf(nombre, username, email, password, confirmPassword))
                .firstOrNull { it.second.isBlank() }?.first
            if (vacio != null) {
                error(vacio, "Completa este campo")
                return@setOnClickListener
            }

            // Letras Unicode admiten ñ y acentos; espacios separan nombres compuestos.
            if (!ValidacionRegistro.nombreValido(nombre)) {
                error(etNombre, "Usa solo letras y espacios, sin números ni símbolos")
                return@setOnClickListener
            }

            // Valida usuario@dominio.extensión; no restringe a un proveedor como Gmail.
            // Esta comprobación valida formato, no confirma que la cuenta de correo exista.
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() ||
                !email.substringAfter('@', "").contains('.')
            ) {
                error(etEmail, "Escribe un correo válido, por ejemplo nombre@gmail.com")
                return@setOnClickListener
            }

            // Más de ocho caracteres significa un mínimo de nueve, no solo dígitos numéricos.
            if (!ValidacionRegistro.passwordValido(password)) {
                error(etPassword, "La contraseña debe tener al menos 9 caracteres")
                return@setOnClickListener
            }

            // 3. Validar que las contraseñas sean iguales
            if (password != confirmPassword) {
                error(etConfirmPassword, "Las contraseñas no coinciden")
                return@setOnClickListener
            }

            // 4. Revisar que el usuario y el correo no estén ocupados
            if (db.existeUsername(username)) {
                error(etUsername, "Ese nombre de usuario ya existe")
                return@setOnClickListener
            }
            if (db.existeEmail(email)) {
                error(etEmail, "Ese correo ya está registrado")
                return@setOnClickListener
            }

            // 5. Guardar en la base de datos
            val nuevoUsuario = User(
                nombre = nombre,
                username = username,
                email = email,
                password = password
            )

            if (db.insertarUsuario(nuevoUsuario)) {
                Toast.makeText(this, "Cuenta creada, ya puedes iniciar sesión", Toast.LENGTH_SHORT).show()
                finish() // Regresa al login
            } else {
                Toast.makeText(this, "No se pudo crear la cuenta", Toast.LENGTH_SHORT).show()
            }
        }

        // Flecha de regresar y "Inicia sesión": vuelven al login
        btnBack.setOnClickListener { finish() }
        tvIrALogin.setOnClickListener { finish() }
    }
}

/** Reglas del registro que no dependen de Android; se validan también al pegar texto. */
internal object ValidacionRegistro {
    private val nombre = Regex("[\\p{L}][\\p{L}\\p{M}]*(?: +[\\p{L}][\\p{L}\\p{M}]*)*")
    fun nombreValido(valor: String) = nombre.matches(valor.trim())
    fun passwordValido(valor: String) = valor.isNotBlank() && valor.codePointCount(0, valor.length) > 8
}

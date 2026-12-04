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

            // 1. Validar que los campos no estén vacíos
            if (nombre.isEmpty() || username.isEmpty() || email.isEmpty() ||
                password.isEmpty() || confirmPassword.isEmpty()
            ) {
                Toast.makeText(this, "Llena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Validar el formato del correo
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "El correo no es válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Validar que las contraseñas sean iguales
            if (password != confirmPassword) {
                Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 4. Revisar que el usuario y el correo no estén ocupados
            if (db.existeUsername(username)) {
                Toast.makeText(this, "Ese nombre de usuario ya existe", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (db.existeEmail(email)) {
                Toast.makeText(this, "Ese correo ya está registrado", Toast.LENGTH_SHORT).show()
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

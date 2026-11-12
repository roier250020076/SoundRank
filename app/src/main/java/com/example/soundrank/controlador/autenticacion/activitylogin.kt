package com.example.soundrank.controlador.autenticacion

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.soundrank.R
import com.example.soundrank.controlador.ventanas_principales.activityinicio
import com.example.soundrank.modelo.database.BaseDatos

// Controlador para gestionar el inicio de sesión de usuarios
// ComponentActivity: pantalla base que ya viene en el proyecto (no requiere AppCompat)
class activitylogin : ComponentActivity() {

    private lateinit var db: BaseDatos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        db = BaseDatos(this)

        // Enlazar componentes de la interfaz XML
        val etUsername = findViewById<EditText>(R.id.etUser)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvIrARegistro = findViewById<TextView>(R.id.tvRegister)

        // Botón "Iniciar sesión"
        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString()

            // 1. Validar que los campos no estén vacíos
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Llena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Buscar al usuario en la base de datos
            val user = db.login(username, password)

            // 3. Si existe, entra a la app; si no, avisa
            if (user != null) {
                Toast.makeText(this, "Bienvenido ${user.username}", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, activityinicio::class.java))
                finish() // Cierra el login para que "atrás" no regrese aquí
            } else {
                Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show()
            }
        }

        // Texto "Regístrate": abre la pantalla de registro
        tvIrARegistro.setOnClickListener {
            startActivity(Intent(this, activityregistro::class.java))
        }
    }
}

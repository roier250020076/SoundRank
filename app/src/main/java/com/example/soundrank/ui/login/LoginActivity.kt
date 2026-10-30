package com.example.soundrank.ui.login

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.example.soundrank.MainActivity
import com.example.soundrank.R

class LoginActivity : ComponentActivity() {

    private lateinit var etUser: EditText
    private lateinit var etPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        // Fondo oscuro: íconos de la barra de estado en blanco
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etUser = findViewById(R.id.etUser)
        etPassword = findViewById(R.id.etPassword)

        findViewById<Button>(R.id.btnLogin).setOnClickListener { attemptLogin() }

        // "Listo" en el teclado también inicia sesión
        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        val comingSoon = View.OnClickListener {
            Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnGoogle).setOnClickListener(comingSoon)
        findViewById<View>(R.id.btnApple).setOnClickListener(comingSoon)
        findViewById<TextView>(R.id.tvRegister).setOnClickListener(comingSoon)
    }

    private fun attemptLogin() {
        val user = etUser.text.toString().trim()
        val password = etPassword.text.toString()

        etUser.error = null
        etPassword.error = null

        when {
            user.isEmpty() -> {
                etUser.error = getString(R.string.login_error_user_empty)
                etUser.requestFocus()
            }
            // Si escribió un "@" se trata como correo y se valida el formato
            user.contains("@") && !Patterns.EMAIL_ADDRESS.matcher(user).matches() -> {
                etUser.error = getString(R.string.login_error_email_invalid)
                etUser.requestFocus()
            }
            password.isEmpty() -> {
                etPassword.error = getString(R.string.login_error_password_empty)
                etPassword.requestFocus()
            }
            password.length < MIN_PASSWORD_LENGTH -> {
                etPassword.error = getString(R.string.login_error_password_short, MIN_PASSWORD_LENGTH)
                etPassword.requestFocus()
            }
            else -> goToHome()
        }
    }

    private fun goToHome() {
        startActivity(Intent(this, MainActivity::class.java))
        // Se cierra el login para que "atrás" no regrese a esta pantalla
        finish()
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}

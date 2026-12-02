package com.example.soundrank.controlador.ventanas_principales

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ImageView
import androidx.core.view.isVisible
import com.example.soundrank.herramientas.PerfilLocal
import com.example.soundrank.herramientas.SesionUsuario
import androidx.appcompat.app.AppCompatActivity
import com.example.soundrank.R

// Controlador de la pantalla de Perfil de usuario
class activityperfil : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)
        conectarMisListas(this)
        findViewById<View>(R.id.btnNuevaListaPerfil).setOnClickListener {
            startActivity(android.content.Intent(this, ListaActivity::class.java))
        }

        ColeccionesUsuario.conectar(this,R.id.rvFavoritosPerfil,R.id.tvEstadoFavoritosPerfil,false)
        ColeccionesUsuario.conectar(this,R.id.rvResenasPerfil,R.id.tvEstadoResenasPerfil,true)
        // Configurar la barra de navegación marcando "Perfil" como pestaña activa
        BarraNavegacion.configurar(this, BarraNavegacion.Pestana.PERFIL)
        findViewById<View>(R.id.btnCerrarSesion).setOnClickListener {
            SesionUsuario(applicationContext).cerrar()
            startActivity(android.content.Intent(this,
                com.example.soundrank.controlador.autenticacion.activitylogin::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
        }
        findViewById<View>(R.id.btnEditarPerfil).setOnClickListener {
            startActivity(android.content.Intent(this, activityeditarperfil::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val sesion = SesionUsuario(applicationContext)
        val id = sesion.id
        if (id == null) {
            startActivity(android.content.Intent(this,
                com.example.soundrank.controlador.autenticacion.activitylogin::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            return
        }
        val perfil = PerfilLocal(applicationContext, id, sesion.nombre)
        findViewById<TextView>(R.id.tvNombrePerfil).text = perfil.nombre
        findViewById<TextView>(R.id.tvTaglinePerfil).text = getString(R.string.perfil_usuario_formato, sesion.username)
        findViewById<TextView>(R.id.tvBioPerfil).apply {
            text = perfil.biografia
            isVisible = perfil.biografia.isNotBlank()
        }
        findViewById<ImageView>(R.id.ivAvatarPerfil).setImageResource(R.drawable.ic_person)
    }

}

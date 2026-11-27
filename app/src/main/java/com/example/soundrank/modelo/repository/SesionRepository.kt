package com.example.soundrank.modelo.repository
import android.content.Context
import androidx.room.withTransaction
import com.example.soundrank.herramientas.SesionUsuario
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Usuario

class SesionRepository(private val context: Context, private val db: SoundRankDatabase) {
    suspend fun usuario(): Int = db.withTransaction {
        val s = SesionUsuario(context)
        check(s.id != null && s.email.isNotBlank()) { "Inicia sesión nuevamente para conectar tu cuenta." }
        val existente = db.usuarioDao().porUsername(s.username)
        if (existente != null) {
            check(existente.email == s.email) { "La cuenta no coincide con Room." }
            existente.id
        } else {
            check(db.usuarioDao().porEmail(s.email) == null) { "El correo pertenece a otra cuenta local." }
            db.usuarioDao().insertar(Usuario(nombre = s.nombre, username = s.username, email = s.email)).toInt()
        }
    }
}

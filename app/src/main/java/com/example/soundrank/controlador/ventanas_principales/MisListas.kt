package com.example.soundrank.controlador.ventanas_principales

import android.content.Intent
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.soundrank.R
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.database.relaciones.ListaResumen
import com.example.soundrank.modelo.repository.ListaRepository
import com.example.soundrank.modelo.repository.SesionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun TemaListas(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = colorResource(R.color.sr_accent),
        onPrimary = colorResource(R.color.sr_on_accent),
        background = colorResource(R.color.sr_background),
        surface = colorResource(R.color.sr_background),
        surfaceVariant = colorResource(R.color.sr_card),
        onSurface = colorResource(R.color.sr_text_primary),
        onSurfaceVariant = colorResource(R.color.sr_text_secondary)
    ), content = content)
}

internal fun conectarMisListas(activity: AppCompatActivity) {
    val db = SoundRankDatabase.obtenerInstancia(activity.applicationContext)
    var listas by mutableStateOf(emptyList<ListaResumen>())
    var estado by mutableStateOf("")
    activity.findViewById<ComposeView>(R.id.misListas).setContent {
        TemaListas {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (estado.isNotBlank()) Text(estado, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listas.forEach { resumen ->
                    FilaMusical(resumen.lista.nombre, cantidadCanciones(resumen.cantidadCanciones)) {
                        activity.startActivity(Intent(activity, ListaActivity::class.java)
                            .putExtra(ListaActivity.LISTA_ID, resumen.lista.id))
                    }
                }
            }
        }
    }
    activity.lifecycleScope.launch {
        activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                val usuario = SesionRepository(activity.applicationContext, db).usuario()
                ListaRepository(db).observarPorUsuario(usuario).collect {
                    listas = it
                    estado = if (it.isEmpty()) activity.getString(R.string.perfil_listas_vacias) else ""
                    activity.findViewById<TextView>(R.id.tvConteoListas)?.text = it.size.toString()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { estado = "No se pudieron cargar tus listas." }
        }
    }
}

internal fun cantidadCanciones(n: Int) = if (n == 1) "1 canción" else "$n canciones"

@Composable
internal fun FilaMusical(titulo: String, detalle: String, abrir: () -> Unit) {
    Surface(onClick = abrir, shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(painterResource(R.drawable.ic_music_placeholder), null, Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface)
                if (detalle.isNotBlank()) Text(detalle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

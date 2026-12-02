package com.example.soundrank.controlador.ventanas_principales

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soundrank.modelo.database.SoundRankDatabase
import com.example.soundrank.modelo.entity.Cancion
import com.example.soundrank.modelo.entity.Lista
import com.example.soundrank.modelo.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ListaModelo(app: Application, private val estado: SavedStateHandle) : AndroidViewModel(app) {
    private val contenido = ContenidoRepository(app)
    private val listas = ListaRepository(SoundRankDatabase.obtenerInstancia(app))
    var lista by mutableStateOf<Lista?>(null)
        private set
    var canciones by mutableStateOf(emptyList<Cancion>())
        private set
    var disponibles by mutableStateOf(emptyList<Contenido>())
        private set
    var cargando by mutableStateOf(estado.contains(ListaActivity.LISTA_ID))
        private set
    var guardando by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var elegir by mutableStateOf(estado["elegir"] ?: false)
        private set

    init { estado.get<Long>(ListaActivity.LISTA_ID)?.let(::abrir) }

    fun mostrarSelector(valor: Boolean) {
        elegir = valor
        estado["elegir"] = valor
    }

    private fun abrir(id: Long) {
        viewModelScope.launch {
            try {
                val usuario = contenido.usuario()
                lista = requireNotNull(listas.obtener(id)?.takeIf { it.usuarioId == usuario })
                combine(listas.observarCanciones(id), contenido.observarFavoritos()) { actuales, favoritas ->
                    val ids = actuales.map { it.musicBrainzId }.toSet()
                    actuales to favoritas.map { it.contenido }.filter { it.cancion && it.id !in ids }
                }.collect { (actuales, favoritas) ->
                    canciones = actuales
                    disponibles = favoritas
                    cargando = false
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = "No se pudo cargar esta lista." }
        }
    }

    fun crear(nombre: String, descripcion: String) = guardar {
        val id = listas.crear(contenido.usuario(), nombre, descripcion.trim().ifEmpty { null })
        estado[ListaActivity.LISTA_ID] = id
        cargando = true
        mostrarSelector(true)
        abrir(id)
    }

    fun agregar(ids: List<String>) = guardar {
        listas.agregarFavoritas(contenido.usuario(), requireNotNull(lista).id, ids)
        mostrarSelector(false)
    }

    private fun guardar(accion: suspend () -> Unit) {
        if (guardando) return
        guardando = true
        error = ""
        viewModelScope.launch {
            try { accion() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = "No se pudo guardar. Revisa la selección e intenta de nuevo." }
            finally { guardando = false }
        }
    }
}

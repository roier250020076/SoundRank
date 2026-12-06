package com.example.soundrank.controlador.viewmodel

/**
 * Estado del formulario y detalle de playlist, consumido por PantallaLista.
 * SavedStateHandle conserva listaId y selector abierto; viewModelScope sobrevive a recreaciones.
 * abrir combina canciones de ListaRepository con favoritos de ContenidoRepository y excluye duplicados.
 * esPropia habilita edición solo al dueño; listas ajenas se muestran sin selector de favoritos.
 * crear inserta Lista; agregar llama agregarFavoritas dentro de transacción y vuelve al detalle.
 * guardar centraliza indicador, errores y prevención de doble pulsación.
 */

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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class ListaViewModel(app: Application, private val estado: SavedStateHandle) : AndroidViewModel(app) {
    private val contenido = ContenidoRepository(app)
    private val listas = ListaRepository(SoundRankDatabase.obtenerInstancia(app))
    var lista by mutableStateOf<Lista?>(null)
        private set
    var esPropia by mutableStateOf(false)
        private set
    var canciones by mutableStateOf(emptyList<Cancion>())
        private set
    var disponibles by mutableStateOf(emptyList<Contenido>())
        private set
    var cargando by mutableStateOf(estado.contains(LISTA_ID))
        private set
    var guardando by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var elegir by mutableStateOf(estado["elegir"] ?: false)
        private set

    init { estado.get<Long>(LISTA_ID)?.let(::abrir) }

    /** Actualiza estado visible y SavedStateHandle; una lista ajena no habilita el selector. */
    fun mostrarSelector(valor: Boolean) {
        if (valor && !esPropia && lista != null) return
        elegir = valor
        estado["elegir"] = valor
    }

    /** Carga cabecera, comprueba dueño y observa canciones junto a favoritos disponibles. */
    private fun abrir(id: Long) {
        viewModelScope.launch {
            try {
                val usuario = contenido.usuario()
                lista = requireNotNull(listas.obtener(id))
                esPropia = lista?.usuarioId == usuario
                if (!esPropia) mostrarSelector(false)
                val favoritos = if (esPropia) contenido.observarFavoritos() else flowOf(emptyList())
                combine(listas.observarCanciones(id), favoritos) { actuales, favoritas ->
                    // La misma colección del Perfil incluye canciones y álbumes favoritos.
                    // Las pistas de álbum solo se resuelven cuando se confirma la selección.
                    actuales to favoritas.map { it.contenido }
                }.collect { (actuales, favoritas) ->
                    canciones = actuales
                    disponibles = favoritas
                    cargando = false
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = "No se pudo cargar esta lista." }
        }
    }

    /** Guarda cabecera, conserva nuevo listaId y abre selector para añadir canciones favoritas. */
    fun crear(nombre: String, descripcion: String) = guardar {
        val id = listas.crear(contenido.usuario(), nombre, descripcion.trim().ifEmpty { null })
        estado[LISTA_ID] = id
        cargando = true
        mostrarSelector(true)
        abrir(id)
    }

    /** Guarda selección validada a través del repositorio y cierra selector al terminar. */
    fun agregar(ids: List<String>) = guardar {
        val seleccion = disponibles.filter { "${it.cancion}:${it.id}" in ids }
        require(seleccion.size == ids.distinct().size) { "Tus favoritos cambiaron." }
        listas.agregarContenidosFavoritos(contenido.usuario(), requireNotNull(lista).id, seleccion)
        mostrarSelector(false)
    }

    companion object { const val LISTA_ID = "listaId" }

    /** Evita doble ejecución, limpia error y garantiza retirar indicador incluso si falla. */
    private fun guardar(accion: suspend () -> Unit) {
        if (guardando) return
        guardando = true
        error = ""
        viewModelScope.launch {
            try { accion() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "No se pudo guardar. Intenta de nuevo." }
            finally { guardando = false }
        }
    }
}

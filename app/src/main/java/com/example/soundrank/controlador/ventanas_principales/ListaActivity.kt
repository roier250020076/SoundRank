package com.example.soundrank.controlador.ventanas_principales

/**
 * Host de PantallaLista con TemaMusical; no utiliza layout XML.
 * ListaViewModel recibe listaId por SavedStateHandle: presente abre una lista, ausente muestra formulario.
 * Callback volver termina la Activity; abrir recibe recording MBID y abre Detalle de canción.
 */

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.soundrank.controlador.viewmodel.ListaViewModel
import com.example.soundrank.ui.listas.PantallaLista
import com.example.soundrank.ui.theme.TemaMusical

class ListaActivity : ComponentActivity() {
    private val modelo: ListaViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaMusical {
                PantallaLista(modelo, volver = { finish() }, abrir = {
                    ContenidoNavegacion.abrir(this, it, true)
                })
            }
        }
    }
    companion object { const val LISTA_ID = ListaViewModel.LISTA_ID }
}

package com.example.soundrank.controlador.ventanas_principales.adapter

/**
 * ResultadoBusqueda -> item_busqueda_resultado.xml. Conserva MBID, release, grupo y ediciones en FuentePortada para miniatura 250 px. Clic navega vía activitybusqueda; artista no es pulsable.
 * El adaptador enlaza vistas y callbacks; no guarda favoritos/reseñas ni decide la identidad de la sesión.
 */

import com.example.soundrank.modelo.repository.FuentePortada
import com.example.soundrank.herramientas.Portadas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.ResultadoBusqueda
import com.example.soundrank.modelo.repository.TipoResultado

/** Presentación compartida por los tres tipos de resultado del catálogo. */
class BusquedaAdapter(private val alPulsar: (ResultadoBusqueda) -> Unit = {}) : ListAdapter<ResultadoBusqueda, BusquedaAdapter.Holder>(Diferencias) {
    init { stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_busqueda_resultado, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position), alPulsar)

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        fun bind(item: ResultadoBusqueda, alPulsar: (ResultadoBusqueda) -> Unit) {
            itemView.findViewById<TextView>(R.id.tvResultadoTitulo).text = item.titulo
            itemView.findViewById<TextView>(R.id.tvResultadoSubtitulo).apply {
                text = item.subtitulo
                isVisible = !item.subtitulo.isNullOrBlank()
            }
            val etiqueta = when (item.tipo) {
                TipoResultado.CANCION -> R.string.busqueda_tipo_cancion
                TipoResultado.ALBUM -> R.string.busqueda_tipo_album
                TipoResultado.ARTISTA -> R.string.busqueda_tipo_artista
            }
            itemView.findViewById<TextView>(R.id.tvResultadoTipo).setText(etiqueta)
            val fuente = when (item.tipo) {
                TipoResultado.ALBUM -> FuentePortada(grupo = item.id, release = item.releaseId)
                TipoResultado.CANCION -> FuentePortada(grupo = item.grupoId, release = item.releaseId, cancion = item.id, titulo = item.titulo, ediciones = item.ediciones)
                TipoResultado.ARTISTA -> FuentePortada()
            }
            Portadas.cargar(itemView.findViewById(R.id.ivResultadoBusqueda), fuente,
                placeholder = if (item.tipo == TipoResultado.ARTISTA) R.drawable.ic_person else R.drawable.ic_music_placeholder)
            // La Activity recibe el resultado y abre su detalle real usando MBID y tipo.
            itemView.setOnClickListener { alPulsar(item) }
            itemView.isClickable = item.tipo != TipoResultado.ARTISTA
            itemView.isFocusable = item.tipo != TipoResultado.ARTISTA
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<ResultadoBusqueda>() {
        override fun areItemsTheSame(oldItem: ResultadoBusqueda, newItem: ResultadoBusqueda) =
            oldItem.id == newItem.id && oldItem.tipo == newItem.tipo
        override fun areContentsTheSame(oldItem: ResultadoBusqueda, newItem: ResultadoBusqueda) = oldItem == newItem
    }
}

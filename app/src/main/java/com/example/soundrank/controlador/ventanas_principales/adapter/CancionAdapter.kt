package com.example.soundrank.controlador.ventanas_principales.adapter

/**
 * CancionResumen de Room/Inicio -> item_inicio_cancion.xml. Muestra promedio local y resuelve portada por recording MBID a 250 px. Clic devuelve la canción a Inicio.
 * El adaptador enlaza vistas y callbacks; no guarda favoritos/reseñas ni decide la identidad de la sesión.
 */

import com.example.soundrank.modelo.repository.FuentePortada
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.modelo.database.relaciones.CancionResumen

class CancionAdapter(private val alPulsar: (CancionResumen) -> Unit) :
    ListAdapter<CancionResumen, CancionAdapter.Holder>(Diferencias) {

    init {
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_inicio_cancion, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position), alPulsar)

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val titulo = itemView.findViewById<TextView>(R.id.tvItemTitulo)
        private val artistas = itemView.findViewById<TextView>(R.id.tvItemArtistas)
        private val puntuacion = itemView.findViewById<TextView>(R.id.tvItemPuntuacion)

        fun bind(item: CancionResumen, alPulsar: (CancionResumen) -> Unit) {

            com.example.soundrank.herramientas.Portadas.cargar(itemView.findViewById(R.id.ivInicioCancionPortada),
                FuentePortada(cancion = item.cancion.musicBrainzId))
            val context = itemView.context
            titulo.text = item.cancion.titulo
            artistas.text = item.artistas?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.inicio_sin_artista)
            puntuacion.text = item.promedioSobreDiez?.let {
                context.getString(R.string.inicio_puntuacion_formato, it)
            } ?: context.getString(R.string.inicio_puntuacion_vacia)
            puntuacion.contentDescription = item.promedioSobreDiez?.let {
                context.getString(R.string.inicio_puntuacion_formato, it)
            } ?: context.getString(R.string.inicio_sin_calificar)

            itemView.setOnClickListener { alPulsar(item) }
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<CancionResumen>() {
        override fun areItemsTheSame(oldItem: CancionResumen, newItem: CancionResumen) = oldItem.cancion.musicBrainzId == newItem.cancion.musicBrainzId
        override fun areContentsTheSame(oldItem: CancionResumen, newItem: CancionResumen) = oldItem == newItem
    }
}

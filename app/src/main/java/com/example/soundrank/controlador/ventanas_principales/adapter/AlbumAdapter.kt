package com.example.soundrank.controlador.ventanas_principales.adapter

/**
 * AlbumResumen de activityinicio -> item_inicio_album.xml. Portadas.cargar usa FuentePortada.deAlbum (250 px). Clic devuelve el álbum a Inicio para abrir Detalle.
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
import com.example.soundrank.modelo.database.relaciones.AlbumResumen

class AlbumAdapter(private val alPulsar: (AlbumResumen) -> Unit) :
    ListAdapter<AlbumResumen, AlbumAdapter.Holder>(Diferencias) {

    init {
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_inicio_album, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position), alPulsar)

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val titulo = itemView.findViewById<TextView>(R.id.tvItemTitulo)
        private val artistas = itemView.findViewById<TextView>(R.id.tvItemArtistas)

        fun bind(item: AlbumResumen, alPulsar: (AlbumResumen) -> Unit) {

            com.example.soundrank.herramientas.Portadas.cargar(itemView.findViewById(R.id.ivAlbumReal), FuentePortada.deAlbum(item.album))
            titulo.text = item.album.titulo
            artistas.text = item.artistas?.takeIf { it.isNotBlank() }
                ?: itemView.context.getString(R.string.inicio_sin_artista)

            itemView.setOnClickListener { alPulsar(item) }
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<AlbumResumen>() {
        override fun areItemsTheSame(oldItem: AlbumResumen, newItem: AlbumResumen) = oldItem.album.musicBrainzId == newItem.album.musicBrainzId
        override fun areContentsTheSame(oldItem: AlbumResumen, newItem: AlbumResumen) = oldItem == newItem
    }
}

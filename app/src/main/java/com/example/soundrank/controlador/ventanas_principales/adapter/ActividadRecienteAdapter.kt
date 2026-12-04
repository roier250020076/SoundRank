package com.example.soundrank.controlador.ventanas_principales.adapter

/**
 * ResenaResumen de Inicio -> item_inicio_actividad.xml. Formatea autor/título, puntuación y tiempo relativo; callback decide editar reseña propia o abrir contenido ajeno.
 * El adaptador enlaza vistas y callbacks; no guarda favoritos/reseñas ni decide la identidad de la sesión.
 */

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.modelo.database.relaciones.ResenaResumen

class ActividadRecienteAdapter(private val alPulsar: (ResenaResumen) -> Unit) :
    ListAdapter<ResenaResumen, ActividadRecienteAdapter.Holder>(Diferencias) {

    init {
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_inicio_actividad, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position), alPulsar)

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val titulo = itemView.findViewById<TextView>(R.id.tvItemTitulo)
        private val detalle = itemView.findViewById<TextView>(R.id.tvItemDetalle)

        fun bind(item: ResenaResumen, alPulsar: (ResenaResumen) -> Unit) {

            val context = itemView.context
            titulo.text = context.getString(
                R.string.inicio_resena_titulo, item.autor,
                item.tituloContenido ?: context.getString(R.string.inicio_sin_contenido)
            )
            val tiempo = android.text.format.DateUtils.getRelativeTimeSpanString(
                item.resena.actualizadaEn, System.currentTimeMillis(),
                android.text.format.DateUtils.MINUTE_IN_MILLIS,
                android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE
            )
            detalle.text = context.getString(
                R.string.inicio_resena_detalle, item.resena.puntuacionSobreDiez(), tiempo
            )

            itemView.setOnClickListener { alPulsar(item) }
        }
    }

    private object Diferencias : DiffUtil.ItemCallback<ResenaResumen>() {
        override fun areItemsTheSame(oldItem: ResenaResumen, newItem: ResenaResumen) = oldItem.resena.id == newItem.resena.id
        override fun areContentsTheSame(oldItem: ResenaResumen, newItem: ResenaResumen) = oldItem == newItem
    }
}

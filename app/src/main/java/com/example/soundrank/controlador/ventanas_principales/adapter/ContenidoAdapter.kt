package com.example.soundrank.controlador.ventanas_principales.adapter

/**
 * FilaContenido de ColeccionesUsuario -> item_contenido.xml en Perfil/Biblioteca. Portada 250 px; callback recibe contenido y resenaId para abrir Detalle o Calificar.
 * El adaptador enlaza vistas y callbacks; no guarda favoritos/reseñas ni decide la identidad de la sesión.
 */
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.FilaContenido
class ContenidoAdapter(private val pulsar: (FilaContenido)->Unit): RecyclerView.Adapter<ContenidoAdapter.Holder>() {
    private var filas=emptyList<FilaContenido>()
    fun mostrar(nuevas: List<FilaContenido>) { filas=nuevas; notifyDataSetChanged() }
    override fun getItemCount()=filas.size
    override fun onCreateViewHolder(parent: ViewGroup, tipo: Int)=Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_contenido,parent,false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val f=filas[position]; val v=holder.itemView
        v.findViewById<TextView>(R.id.tvFilaTitulo).text=f.contenido.titulo
        v.findViewById<TextView>(R.id.tvFilaArtista).text=f.contenido.artista
        v.findViewById<TextView>(R.id.tvFilaDetalle).text=f.detalle
        com.example.soundrank.herramientas.Portadas.cargar(v.findViewById(R.id.ivFilaPortada), f.contenido.fuentePortada)
        v.setOnClickListener { pulsar(f) }
    }
    class Holder(view: View):RecyclerView.ViewHolder(view)
}

package com.example.soundrank.controlador.ventanas_principales.adapter
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import coil.load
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
        v.findViewById<ImageView>(R.id.ivFilaPortada).load(f.contenido.portada) { placeholder(R.drawable.ic_music_placeholder); error(R.drawable.ic_music_placeholder) }
        v.setOnClickListener { pulsar(f) }
    }
    class Holder(view: View):RecyclerView.ViewHolder(view)
}

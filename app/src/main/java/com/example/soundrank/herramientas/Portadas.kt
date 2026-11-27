package com.example.soundrank.herramientas
import android.widget.ImageView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.soundrank.R
import com.example.soundrank.modelo.repository.PortadasRepository
import kotlinx.coroutines.launch
object Portadas {
    fun cargar(view: ImageView, url: String?) {
        view.setTag(R.id.portadaSolicitud,url)
        view.setImageResource(R.drawable.ic_music_placeholder)
        val owner=view.findViewTreeLifecycleOwner()
        if(owner==null) {
            view.doOnAttach { cargar(view,url) }
            return
        }
        owner.lifecycleScope.launch {
            val image=PortadasRepository.resolver(url)
            if(view.getTag(R.id.portadaSolicitud)==url) view.load(image) {
                placeholder(R.drawable.ic_music_placeholder); error(R.drawable.ic_music_placeholder); fallback(R.drawable.ic_music_placeholder)
                listener(onError={ _,result -> android.util.Log.d("SoundRankMB","Coil portada: "+result.throwable.message) })
            }
        }
    }
    private fun android.view.View.doOnAttach(action: () -> Unit) {
        addOnAttachStateChangeListener(object: android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) { v.removeOnAttachStateChangeListener(this); action() }
            override fun onViewDetachedFromWindow(v: android.view.View) {}
        })
    }
}

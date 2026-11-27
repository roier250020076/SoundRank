package com.example.soundrank.ui
import android.content.Intent
import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.soundrank.R
import com.example.soundrank.controlador.ventanas_principales.activitybusqueda
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class BusquedaRealTest {
    @Test fun muestraResultadosRealesEnElRecycler() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveSearch")=="true")
        val inst=InstrumentationRegistry.getInstrumentation()
        val activity=inst.startActivitySync(Intent(inst.targetContext,activitybusqueda::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            inst.runOnMainSync { activity.findViewById<EditText>(R.id.etBusqueda).setText("daft punk") }
            var cantidad=0
            for(i in 0 until 45) {
                Thread.sleep(1000)
                inst.runOnMainSync { cantidad=activity.findViewById<RecyclerView>(R.id.rvBusqueda).adapter!!.itemCount }
                if(cantidad>0) break
            }
            assertTrue("La búsqueda no mostró filas reales en 45 segundos",cantidad>0)
        } finally { inst.runOnMainSync { activity.finish() } }
    }
}

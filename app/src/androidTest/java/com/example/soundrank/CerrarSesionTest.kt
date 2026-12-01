package com.example.soundrank

import androidx.test.core.app.ActivityScenario
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.soundrank.controlador.ventanas_principales.activityperfil
import com.example.soundrank.herramientas.SesionUsuario
import com.example.soundrank.modelo.entity.User
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CerrarSesionTest {
    @Test
    fun cerrarDesdePerfilBorraIdentidadYAbreLogin() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sesion = SesionUsuario(context)
        sesion.iniciar(User(987654, "Prueba", "logout_test", "logout@example.invalid", ""))
        try {
            ActivityScenario.launch(activityperfil::class.java).use { perfil ->
                onView(withId(R.id.btnCerrarSesion)).perform(click())
                onView(withId(R.id.etUser)).check(matches(isDisplayed()))
                onView(withId(R.id.etPassword)).check(matches(withText("")))
                assertEquals(Lifecycle.State.DESTROYED, perfil.state)
                // Otra instancia debe leer la sesión vacía, sin datos de la cuenta anterior.
                val nuevaSesion = SesionUsuario(context)
                assertNull(nuevaSesion.id)
                assertEquals("", nuevaSesion.nombre)
                assertEquals("", nuevaSesion.username)
                assertEquals("", nuevaSesion.email)
                assertTrue(context.getSharedPreferences("sesion_usuario", 0).all.isEmpty())
            }
        } finally {
            sesion.cerrar()
        }
    }
}

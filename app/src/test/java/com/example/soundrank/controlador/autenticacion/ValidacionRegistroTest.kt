package com.example.soundrank.controlador.autenticacion

import org.junit.Assert.*
import org.junit.Test

class ValidacionRegistroTest {
    @Test fun aceptaNombresCompuestosConAcentos() {
        listOf("José Ángel", "María", "Íñigo", "Jose\u0301", " Ana ").forEach {
            assertTrue(it, ValidacionRegistro.nombreValido(it))
        }
    }

    @Test fun rechazaNombreVacioNumerosYSimbolos() {
        listOf("", "  ", "Ana2", "123", "Ana@", "Ana\nMaría").forEach {
            assertFalse(it, ValidacionRegistro.nombreValido(it))
        }
    }

    @Test fun exigeMasDeOchoCaracteresEnPassword() {
        assertFalse(ValidacionRegistro.passwordValido("12345678"))
        assertTrue(ValidacionRegistro.passwordValido("123456789"))
        assertTrue(ValidacionRegistro.passwordValido("miClave99"))
        assertFalse(ValidacionRegistro.passwordValido("         "))
        assertFalse(ValidacionRegistro.passwordValido("😀😀😀😀😀"))
    }
}

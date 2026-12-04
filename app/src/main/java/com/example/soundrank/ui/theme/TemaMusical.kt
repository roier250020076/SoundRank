package com.example.soundrank.ui.theme

/**
 * Tema de las pantallas Compose: traduce los colores sr_* de res/values/colors.xml a MaterialTheme.
 * Así las secciones Compose y XML comparten acento, fondo y textos. content es la pantalla hija.
 */

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import com.example.soundrank.R

@Composable
internal fun TemaMusical(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = colorResource(R.color.sr_accent),
        onPrimary = colorResource(R.color.sr_on_accent),
        background = colorResource(R.color.sr_background),
        surface = colorResource(R.color.sr_background),
        surfaceVariant = colorResource(R.color.sr_card),
        onSurface = colorResource(R.color.sr_text_primary),
        onSurfaceVariant = colorResource(R.color.sr_text_secondary)
    ), content = content)
}

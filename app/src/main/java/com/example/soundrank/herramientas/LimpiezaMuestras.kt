package com.example.soundrank.herramientas

/**
 * Rutina activa llamada por SoundRankDatabase.VALIDACIONES.onOpen, no es un generador de ejemplos.
 * Retira solo IDs/cuenta reservados de muestras antiguas; respeta referencias de cuentas reales.
 * Se conserva porque instalaciones existentes pueden tener esas filas. Todo se ejecuta en transacción.
 */

import androidx.sqlite.db.SupportSQLiteDatabase

/** Retira únicamente los registros reservados del antiguo generador de muestras. */
object LimpiezaMuestras {
    fun ejecutar(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            // Es una cuenta sintética de Room, nunca una cuenta de soundrank.db (login).
            // Sus reseñas, favoritos y listas se eliminan por las FK CASCADE existentes.
            db.execSQL("DELETE FROM usuarios WHERE username = ? AND email = ?", arrayOf(
                "__soundrank_prueba_local__", "prueba-local@soundrank.invalid"
            ))
            // Las referencias que pertenezcan a otra cuenta se conservan.
            db.execSQL("""
                DELETE FROM albumes WHERE musicBrainzId = ?
                AND NOT EXISTS (SELECT 1 FROM resenas WHERE albumId = albumes.musicBrainzId)
                AND NOT EXISTS (SELECT 1 FROM favoritos WHERE albumId = albumes.musicBrainzId)
            """.trimIndent(), arrayOf("local:prueba:album"))
            db.execSQL("""
                DELETE FROM canciones WHERE musicBrainzId IN (?, ?)
                AND NOT EXISTS (SELECT 1 FROM resenas WHERE cancionId = canciones.musicBrainzId)
                AND NOT EXISTS (SELECT 1 FROM favoritos WHERE cancionId = canciones.musicBrainzId)
                AND NOT EXISTS (SELECT 1 FROM lista_cancion WHERE cancionId = canciones.musicBrainzId)
                AND NOT EXISTS (SELECT 1 FROM album_cancion WHERE cancionId = canciones.musicBrainzId)
            """.trimIndent(), arrayOf(
                "local:prueba:cancion-1", "local:prueba:cancion-2"
            ))
            db.execSQL("""
                DELETE FROM artistas WHERE musicBrainzId = ?
                AND NOT EXISTS (SELECT 1 FROM album_artista WHERE artistaId = artistas.musicBrainzId)
                AND NOT EXISTS (SELECT 1 FROM cancion_artista WHERE artistaId = artistas.musicBrainzId)
            """.trimIndent(), arrayOf("local:prueba:artista"))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

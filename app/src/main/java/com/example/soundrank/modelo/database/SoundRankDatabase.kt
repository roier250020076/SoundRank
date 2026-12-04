package com.example.soundrank.modelo.database

/**
 * Room: archivo soundrank_room.db, versión 1, catálogo y actividad de las cuentas del dispositivo.
 * @Database registra entidades; KSP genera DAO/SQL y exporta esquema a app/schemas.
 * obtenerInstancia mantiene singleton con applicationContext; crearEnMemoria sirve a pruebas instrumentadas.
 * VALIDACIONES.onOpen ejecuta limpieza de muestras antiguas y crea triggers INSERT/UPDATE de integridad.
 * ForeignKey/índices están en entidades; triggers refuerzan destino exclusivo y rangos de puntuación/posición.
 * No se usa migración destructiva ni se abre soundrank.db desde Room.
 */

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.soundrank.modelo.database.dao.*
import com.example.soundrank.modelo.entity.*

/**
 * Base del nuevo modelo, independiente de soundrank.db y del login existente.
 * Usuario no incluye aún credenciales: NO abrir soundrank.db con esta clase.
 * No se permite migración destructiva.
 */
@Database(
    entities = [
        Usuario::class, Cancion::class, Album::class, Artista::class,
        Resena::class, Favorito::class, Lista::class,
        AlbumCancion::class, AlbumArtista::class, CancionArtista::class, ListaCancion::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SoundRankDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun cancionDao(): CancionDao
    abstract fun albumDao(): AlbumDao
    abstract fun artistaDao(): ArtistaDao
    abstract fun resenaDao(): ResenaDao
    abstract fun favoritoDao(): FavoritoDao
    abstract fun listaDao(): ListaDao
    abstract fun albumCancionDao(): AlbumCancionDao
    abstract fun albumArtistaDao(): AlbumArtistaDao
    abstract fun cancionArtistaDao(): CancionArtistaDao
    abstract fun listaCancionDao(): ListaCancionDao

    companion object {
        const val NOMBRE_BD = "soundrank_room.db"

        @Volatile
        private var instancia: SoundRankDatabase? = null

        fun obtenerInstancia(context: Context): SoundRankDatabase =
            instancia ?: synchronized(this) {
                instancia ?: crear(context.applicationContext).also { instancia = it }
            }

        /** Instancia independiente; quien la crea debe cerrarla. */
        fun crear(context: Context): SoundRankDatabase =
            Room.databaseBuilder(context, SoundRankDatabase::class.java, NOMBRE_BD)
                .addCallback(VALIDACIONES)
                .build()

        /** Misma configuración y restricciones, sin archivos persistentes. */
        fun crearEnMemoria(context: Context): SoundRankDatabase =
            Room.inMemoryDatabaseBuilder(context, SoundRankDatabase::class.java)
                .addCallback(VALIDACIONES)
                .build()

        // Room no dispone de @Check. Los triggers protegen INSERT y UPDATE,
        // incluidas escrituras SQL que no pasan por los constructores Kotlin.
        private val VALIDACIONES = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                com.example.soundrank.herramientas.LimpiezaMuestras.ejecutar(db)
                val destino = """
                    ((NEW.cancionId IS NOT NULL AND NEW.albumId IS NULL
                        AND length(trim(NEW.cancionId)) > 0)
                    OR (NEW.cancionId IS NULL AND NEW.albumId IS NOT NULL
                        AND length(trim(NEW.albumId)) > 0))
                """.trimIndent()
                val reglas = mapOf(
                    "resenas" to "($destino) AND typeof(NEW.puntuacion) = 'integer' AND NEW.puntuacion BETWEEN 0 AND 100",
                    "favoritos" to destino,
                    "canciones" to "(NEW.duracionMs IS NULL OR NEW.duracionMs >= 0)",
                    "album_cancion" to "NEW.numeroDisco >= 1 AND NEW.posicion >= 1 AND (NEW.duracionMs IS NULL OR NEW.duracionMs >= 0)",
                    "lista_cancion" to "NEW.posicion >= 0",
                    "album_artista" to "NEW.ordenCredito >= 0",
                    "cancion_artista" to "NEW.ordenCredito >= 0"
                )
                for ((tabla, condicion) in reglas) {
                    for (operacion in listOf("INSERT", "UPDATE")) {
                        db.execSQL("""
                            CREATE TRIGGER IF NOT EXISTS validar_${tabla}_${operacion.lowercase()}
                            BEFORE $operacion ON $tabla
                            WHEN NOT ($condicion)
                            BEGIN
                                SELECT RAISE(ABORT, 'Datos invalidos en $tabla');
                            END
                        """.trimIndent())
                    }
                }
            }
        }
    }
}

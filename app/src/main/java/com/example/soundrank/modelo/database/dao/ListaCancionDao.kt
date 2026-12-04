package com.example.soundrank.modelo.database.dao

/**
 * lista_cancion; ListaRepository conserva orden y evita posiciones duplicadas. agregarAlFinal, reordenar y quitarCancion actualizan también la fecha de la cabecera en transacción.
 * Room genera la implementación a partir de @Query/@Insert/@Update/@Delete.
 * Los métodos suspend hacen una operación; Flow reemite al cambiar tablas observadas. No hacen HTTP.
 */

import androidx.room.*
import com.example.soundrank.modelo.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ListaCancionDao : CrudDao<ListaCancion> {
    @Query("SELECT c.* FROM canciones c JOIN lista_cancion lc ON c.musicBrainzId = lc.cancionId WHERE lc.listaId = :listaId ORDER BY lc.posicion")
    fun observarCancionesOrdenadas(listaId: Long): Flow<List<Cancion>>

    @Query("SELECT * FROM lista_cancion WHERE listaId = :listaId ORDER BY posicion")
    suspend fun entradas(listaId: Long): List<ListaCancion>

    @Query("SELECT c.* FROM canciones c INNER JOIN lista_cancion lc ON c.musicBrainzId = lc.cancionId WHERE lc.listaId = :listaId ORDER BY lc.posicion")
    suspend fun cancionesOrdenadas(listaId: Long): List<Cancion>

    @Query("SELECT COALESCE(MAX(posicion), -1) + 1 FROM lista_cancion WHERE listaId = :listaId")
    suspend fun siguientePosicion(listaId: Long): Int

    @Query("DELETE FROM lista_cancion WHERE listaId = :listaId")
    suspend fun vaciar(listaId: Long): Int

    @Query("UPDATE listas SET actualizadaEn = :fecha WHERE id = :listaId")
    suspend fun actualizarFechaLista(listaId: Long, fecha: Long): Int

    @Transaction
    suspend fun agregarAlFinal(listaId: Long, cancionId: String, fecha: Long) {
        insertar(ListaCancion(listaId, cancionId, siguientePosicion(listaId), fecha))
        actualizarFechaLista(listaId, fecha)
    }

    /**
     * Valida una permutación completa y reasigna posiciones en una transacción.
     * Se eliminan solo asociaciones para evitar colisiones del índice de posición.
     * Se conservan las fechas originales de incorporación.
     */
    @Transaction
    suspend fun reordenar(listaId: Long, cancionesEnOrden: List<String>, fecha: Long) {
        val actuales = entradas(listaId).associateBy { it.cancionId }
        require(cancionesEnOrden.size == actuales.size && cancionesEnOrden.toSet() == actuales.keys) {
            "El nuevo orden debe contener exactamente las canciones actuales, sin duplicados"
        }
        vaciar(listaId)
        insertarTodos(cancionesEnOrden.mapIndexed { posicion, id ->
            actuales.getValue(id).copy(posicion = posicion)
        })
        actualizarFechaLista(listaId, fecha)
    }

    @Transaction
    suspend fun quitarCancion(listaId: Long, cancionId: String, fecha: Long): Boolean {
        val actuales = entradas(listaId)
        if (actuales.none { it.cancionId == cancionId }) return false
        vaciar(listaId)
        insertarTodos(actuales.filterNot { it.cancionId == cancionId }.mapIndexed { posicion, entrada ->
            entrada.copy(posicion = posicion)
        })
        actualizarFechaLista(listaId, fecha)
        return true
    }
}

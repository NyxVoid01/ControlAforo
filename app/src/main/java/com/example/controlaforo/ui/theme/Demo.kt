package com.example.controlaforo.ui.theme

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import java.util.Calendar
import java.util.Date

/**
 * MODO DEMO: la app funciona sin Firebase, sin login y con datos de ejemplo.
 * Para usar la base de datos real, cambia ACTIVO a false.
 */
object Demo {
    const val ACTIVO = false

    val estado = mutableStateOf(EstadoEspacio(personas = 2, aforoMaximo = 3, bloqueado = false))

    // Movimientos que se agregan al apretar Entrada/Salida durante la demo
    val extras = mutableStateListOf<Movimiento>()

    private fun a(fechaMillis: Long, h: Int, m: Int): Date = Calendar.getInstance().apply {
        timeInMillis = inicioDelDia(fechaMillis)
        set(Calendar.HOUR_OF_DAY, h)
        set(Calendar.MINUTE, m)
    }.time

    fun registros(fechaMillis: Long): List<Movimiento> {
        val base = listOf(
            Movimiento("d1", "Entrada", "demo@correo.cl", 1, a(fechaMillis, 8, 30)),
            Movimiento("d2", "Entrada", "demo@correo.cl", 2, a(fechaMillis, 9, 10)),
            Movimiento("d3", "Salida", "demo@correo.cl", 1, a(fechaMillis, 9, 35)),
            Movimiento("d4", "Entrada", "demo@correo.cl", 2, a(fechaMillis, 10, 18))
        )
        val dia = inicioDelDia(fechaMillis)
        val nuevos = extras.filter { it.fecha != null && inicioDelDia(it.fecha.time) == dia }
        return (base + nuevos).sortedByDescending { it.fecha }
    }
}

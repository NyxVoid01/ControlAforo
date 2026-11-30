package com.example.controlaforo.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- Datos compartidos ----------

data class EstadoEspacio(
    val personas: Int = 0,
    val aforoMaximo: Int = 3,
    val bloqueado: Boolean = false
)

data class Movimiento(
    val id: String,
    val accion: String,
    val usuario: String,
    val personasResultado: Int,
    val fecha: Date?
)

/** Escucha en tiempo real el documento control_presencia/espacio_principal. */
@Composable
fun rememberEstadoEspacio(): MutableState<EstadoEspacio> {
    if (Demo.ACTIVO) return Demo.estado
    val estado = remember { mutableStateOf(EstadoEspacio()) }
    DisposableEffect(Unit) {
        val listener = FirebaseFirestore.getInstance()
            .collection("control_presencia")
            .document("espacio_principal")
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    estado.value = EstadoEspacio(
                        personas = snapshot.getLong("personas_actuales")?.toInt() ?: 0,
                        aforoMaximo = snapshot.getLong("aforo_maximo")?.toInt() ?: 3,
                        bloqueado = snapshot.getBoolean("estado_bloqueo") ?: false
                    )
                }
            }
        onDispose { listener.remove() }
    }
    return estado
}

// ---------- Fechas ----------

private val LOCALE_ES: Locale = Locale.forLanguageTag("es-CL")

fun inicioDelDia(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun inicioDelSiguienteDia(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = inicioDelDia(millis)
    add(Calendar.DAY_OF_MONTH, 1)
}.timeInMillis

fun inicioDelMes(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = inicioDelDia(millis)
    set(Calendar.DAY_OF_MONTH, 1)
}.timeInMillis

fun mesDesplazado(mesMillis: Long, delta: Int): Long = Calendar.getInstance().apply {
    timeInMillis = mesMillis
    add(Calendar.MONTH, delta)
}.timeInMillis

fun diaDelMes(mesMillis: Long, dia: Int): Long = Calendar.getInstance().apply {
    timeInMillis = mesMillis
    set(Calendar.DAY_OF_MONTH, dia)
}.timeInMillis

private fun String.mayuscula(): String = replaceFirstChar { it.uppercase() }

/** "Lunes, 19 de octubre de 2026" */
fun fechaLarga(millis: Long): String =
    SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", LOCALE_ES).format(Date(millis)).mayuscula()

/** "19 oct 2026" */
fun fechaCorta(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", LOCALE_ES).format(Date(millis)).replace(".", "")

/** "Octubre de 2026" */
fun mesYAnio(millis: Long): String =
    SimpleDateFormat("MMMM 'de' yyyy", LOCALE_ES).format(Date(millis)).mayuscula()

fun hora(fecha: Date): String = SimpleDateFormat("HH:mm", LOCALE_ES).format(fecha)

fun textoPersonas(n: Int): String = if (n == 1) "1 persona" else "$n personas"

// ---------- Componentes de diseño ----------

/** Cabecera: (volver) + "CONTROL DE PRESENCIA" + título grande + subtítulo. */
@Composable
fun Encabezado(
    titulo: String,
    subtitulo: String? = null,
    volverA: String? = null,
    onVolver: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (volverA != null && onVolver != null) {
            Row(
                modifier = Modifier
                    .clickable(onClick = onVolver)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "‹", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = volverA, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = "CONTROL DE PRESENCIA",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = titulo, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        if (subtitulo != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitulo,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Tarjeta gris claro con borde fino y esquinas redondeadas. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            content = content
        )
    }
}

/** Botón negro de ancho completo (Guardar cambios, Aplicar fecha, Iniciar sesión). */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !cargando,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(text = texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

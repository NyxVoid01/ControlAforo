package com.example.controlaforo.ui.theme

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.Date

@Composable
fun MainScreen(
    fechaMillis: Long,
    onOpenConfiguracion: () -> Unit,
    onOpenFecha: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val db = remember { if (Demo.ACTIVO) null else FirebaseFirestore.getInstance() }
    val email = if (Demo.ACTIVO) "demo@correo.cl"
    else FirebaseAuth.getInstance().currentUser?.email ?: "Usuario desconocido"

    val estadoState = rememberEstadoEspacio()
    val estado = estadoState.value
    val hayPersonas = estado.personas > 0
    val colorLuz = if (hayPersonas) SemaforoRojo else SemaforoVerde
    val entradaPermitida = !estado.bloqueado && estado.personas < estado.aforoMaximo

    var registros by remember { mutableStateOf<List<Movimiento>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actualizado by remember { mutableStateOf<Date?>(null) }

    // Registros del día seleccionado
    DisposableEffect(fechaMillis) {
        if (Demo.ACTIVO) {
            cargando = false
            actualizado = Date()
            return@DisposableEffect onDispose { }
        }
        cargando = true
        val inicio = inicioDelDia(fechaMillis)
        val fin = inicioDelSiguienteDia(fechaMillis)
        val listener = db!!.collection("historial_movimientos")
            .whereGreaterThanOrEqualTo("fecha_hora", Timestamp(Date(inicio)))
            .whereLessThan("fecha_hora", Timestamp(Date(fin)))
            .orderBy("fecha_hora", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                cargando = false
                if (e != null) {
                    error = "No se pudieron cargar los registros."
                    return@addSnapshotListener
                }
                error = null
                actualizado = Date()
                registros = snapshot?.documents?.map { doc ->
                    Movimiento(
                        id = doc.id,
                        accion = doc.getString("accion") ?: "-",
                        usuario = doc.getString("usuario") ?: "Desconocido",
                        personasResultado = doc.getLong("personas_resultado")?.toInt() ?: 0,
                        fecha = doc.getTimestamp("fecha_hora")?.toDate()
                    )
                } ?: emptyList()
            }
        onDispose { listener.remove() }
    }

    fun registrar(entrada: Boolean) {
        val nuevo = if (entrada) estado.personas + 1 else estado.personas - 1
        if (nuevo < 0) return
        if (entrada && !entradaPermitida) return

        val accion = if (entrada) "Entrada" else "Salida"
        if (Demo.ACTIVO) {
            estadoState.value = estado.copy(personas = nuevo)
            Demo.extras.add(Movimiento("x${Demo.extras.size}", accion, email, nuevo, Date()))
            actualizado = Date()
            return
        }
        db!!.collection("control_presencia").document("espacio_principal")
            .update(
                mapOf(
                    "personas_actuales" to nuevo,
                    "luz_indicadora" to if (nuevo > 0) "roja" else "verde"
                )
            )
            .addOnSuccessListener {
                db!!.collection("historial_movimientos").add(
                    mapOf(
                        "accion" to accion,
                        "usuario" to email,
                        "personas_resultado" to nuevo,
                        "fecha_hora" to Timestamp.now()
                    )
                )
            }
            .addOnFailureListener {
                Toast.makeText(context, "Error al actualizar aforo", Toast.LENGTH_SHORT).show()
            }
    }

    val lista = if (Demo.ACTIVO) Demo.registros(fechaMillis) else registros

    // Envía al Arduino el estado de la luz (LED:1 si hay personas, LED:0 si no)
    LaunchedEffect(estado.personas, BluetoothAforo.estado.value) {
        BluetoothAforo.enviar(if (estado.personas > 0) "LED:1" else "LED:0")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Encabezado(
            titulo = "Inicio",
            subtitulo = "${fechaLarga(System.currentTimeMillis())} · ${textoPersonas(estado.personas)}"
        )

        // ----- Estado actual -----
        Tarjeta {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colorLuz.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colorLuz)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (hayPersonas) "Con personas" else "Sin personas",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hayPersonas) "Luz roja · Presencia detectada" else "Luz verde · Espacio vacío",
                            fontSize = 13.sp,
                            color = colorLuz
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Personas ahora",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = "${estado.personas}", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "/ ${estado.aforoMaximo}",
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                BarraAforo(personas = estado.personas, aforo = estado.aforoMaximo, color = colorLuz)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Aforo máximo: ${textoPersonas(estado.aforoMaximo)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ----- Conexión Bluetooth con el Arduino -----
        BluetoothPanel()

        // ----- Registro manual de entradas y salidas -----
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { registrar(entrada = false) },
                enabled = estado.personas > 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(text = "−  Salida", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { registrar(entrada = true) },
                enabled = entradaPermitida,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(text = "+  Entrada", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (!entradaPermitida) {
            Text(
                text = if (estado.bloqueado) "La entrada está bloqueada desde Configuración."
                else "Se alcanzó el aforo máximo.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ----- Acceso a Configuración -----
        Tarjeta(onClick = onOpenConfiguracion) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Configuración", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Aforo, bloqueo y permisos",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "›",
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ----- Registros -----
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Registros",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenFecha)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Elegir fecha",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = fechaCorta(fechaMillis), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "⌄",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Tarjeta {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                when {
                    cargando -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp) }

                    error != null -> Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )

                    lista.isEmpty() -> Text(
                        text = "No hay registros para esta fecha.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )

                    else -> lista.forEachIndexed { index, mov ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        FilaRegistro(mov)
                    }
                }

                actualizado?.let {
                    Text(
                        text = "Actualizado a las ${hora(it)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun BarraAforo(personas: Int, aforo: Int, color: Color) {
    val vacio = MaterialTheme.colorScheme.outline
    if (aforo in 1..10) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(aforo) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i < personas) color else vacio)
                )
            }
        }
    } else {
        val fraccion = if (aforo > 0) (personas.toFloat() / aforo).coerceIn(0f, 1f) else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(vacio)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraccion)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

@Composable
private fun FilaRegistro(mov: Movimiento) {
    val esEntrada = mov.accion == "Entrada"
    val detalle = buildString {
        append(if (esEntrada) "Entró una persona" else "Salió una persona")
        if (mov.personasResultado == 0) append(" · Espacio vacío")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (esEntrada) "→" else "←",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mov.fecha?.let { hora(it) } ?: "--:--",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detalle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = textoPersonas(mov.personasResultado),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

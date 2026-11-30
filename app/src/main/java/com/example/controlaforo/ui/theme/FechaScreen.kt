package com.example.controlaforo.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private val DIAS_SEMANA = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun FechaScreen(
    fechaActual: Long,
    onAplicar: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hoy = remember { inicioDelDia(System.currentTimeMillis()) }
    var seleccion by remember { mutableStateOf(inicioDelDia(fechaActual)) }
    var mes by remember { mutableStateOf(inicioDelMes(fechaActual)) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Encabezado(
                titulo = "Elegir fecha",
                subtitulo = "Consulta las entradas registradas en un día concreto.",
                volverA = "Registros",
                onVolver = onBack
            )

            // ----- Calendario -----
            Tarjeta {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlechaMes(texto = "‹") { mes = mesDesplazado(mes, -1) }
                        Text(
                            text = mesYAnio(mes),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        FlechaMes(texto = "›") { mes = mesDesplazado(mes, 1) }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        DIAS_SEMANA.forEach { d ->
                            Text(
                                text = d,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // La semana empieza en lunes
                    val cal = Calendar.getInstance().apply { timeInMillis = mes }
                    val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                    val diasDelMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val filas = (offset + diasDelMes + 6) / 7

                    repeat(filas) { fila ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            repeat(7) { col ->
                                val dia = fila * 7 + col - offset + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dia in 1..diasDelMes) {
                                        val millis = diaDelMes(mes, dia)
                                        val elegido = millis == seleccion
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (elegido) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent
                                                )
                                                .clickable { seleccion = millis },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dia",
                                                fontSize = 15.sp,
                                                fontWeight = if (elegido || millis == hoy) FontWeight.Bold
                                                else FontWeight.Normal,
                                                color = if (elegido) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ----- Fecha seleccionada -----
            Tarjeta {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (seleccion == hoy) "Fecha seleccionada · Hoy" else "Fecha seleccionada",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fechaLarga(seleccion),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = "Solo filtra el historial de registros.\nNo cambia la ocupación actual.",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BotonPrincipal(
            texto = "Aplicar fecha",
            onClick = { onAplicar(seleccion) },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun FlechaMes(texto: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = texto, fontSize = 26.sp)
    }
}

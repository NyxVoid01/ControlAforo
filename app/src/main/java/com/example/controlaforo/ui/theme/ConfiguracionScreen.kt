package com.example.controlaforo.ui.theme

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun ConfiguracionScreen(
    onBack: () -> Unit,
    onOpenApariencia: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val email = if (Demo.ACTIVO) "demo@correo.cl"
    else FirebaseAuth.getInstance().currentUser?.email ?: "Usuario desconocido"
    val estadoState = rememberEstadoEspacio()
    val estado = estadoState.value

    // null = todavía no se tocó: se muestra el valor actual de Firestore
    var capacidadEditada by remember { mutableStateOf<Int?>(null) }
    var permitirEditado by remember { mutableStateOf<Boolean?>(null) }
    val capacidad = capacidadEditada ?: estado.aforoMaximo
    val permitir = permitirEditado ?: !estado.bloqueado

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Encabezado(
                titulo = "Configuración",
                subtitulo = "Gestiona el aforo y la entrada al espacio.",
                volverA = "Inicio",
                onVolver = onBack
            )

            // ----- Capacidad máxima -----
            Tarjeta {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Capacidad máxima", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Modifica cuántas personas pueden entrar.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BotonRedondo(texto = "−", enabled = capacidad > 1) {
                            capacidadEditada = capacidad - 1
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "$capacidad", fontSize = 56.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "personas",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BotonRedondo(texto = "+", enabled = capacidad < 99) {
                            capacidadEditada = capacidad + 1
                        }
                    }
                }
            }

            // ----- Acceso al espacio -----
            Tarjeta {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Acceso al espacio", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Seleccionado: acceso ${if (permitir) "permitido" else "bloqueado"}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OpcionAcceso(
                        titulo = "Permitir entrada",
                        descripcion = "Se permite entrar hasta completar el aforo.",
                        seleccionada = permitir,
                        onClick = { permitirEditado = true }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OpcionAcceso(
                        titulo = "Bloquear entrada",
                        descripcion = "No se permiten nuevas entradas.",
                        seleccionada = !permitir,
                        onClick = { permitirEditado = false }
                    )
                }
            }

            // ----- Apariencia -----
            Tarjeta(onClick = onOpenApariencia) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Apariencia", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Modo claro/oscuro y perfil de color",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(text = "›", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ----- Sesión -----
            Tarjeta {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sesión activa",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = email, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    TextButton(
                        onClick = onLogout,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(text = "Cerrar sesión", color = SemaforoRojo)
                    }
                }
            }
        }

        // ----- Guardar (fijo abajo) -----
        BotonPrincipal(
            texto = "Guardar cambios",
            onClick = {
                if (Demo.ACTIVO) {
                    estadoState.value = estado.copy(aforoMaximo = capacidad, bloqueado = !permitir)
                    Toast.makeText(context, "Cambios guardados", Toast.LENGTH_SHORT).show()
                    onBack()
                    return@BotonPrincipal
                }
                FirebaseFirestore.getInstance()
                    .collection("control_presencia").document("espacio_principal")
                    .update(
                        mapOf(
                            "aforo_maximo" to capacidad,
                            "estado_bloqueo" to !permitir
                        )
                    )
                    .addOnSuccessListener {
                        Toast.makeText(context, "Cambios guardados", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "No se pudieron guardar los cambios", Toast.LENGTH_SHORT).show()
                    }
            },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun BotonRedondo(texto: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            fontSize = 28.sp,
            textAlign = TextAlign.Center,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun OpcionAcceso(
    titulo: String,
    descripcion: String,
    seleccionada: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = if (seleccionada) 2.dp else 1.dp,
            color = if (seleccionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = seleccionada, onClick = onClick)
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(text = titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = descripcion,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

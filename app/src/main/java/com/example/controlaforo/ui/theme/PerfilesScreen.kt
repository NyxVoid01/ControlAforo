package com.example.controlaforo.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


enum class PerfilTema(
    val etiqueta: String,
    val descripcion: String,
    val primarioClaro: Color,
    val secundarioClaro: Color,
    val terciarioClaro: Color,
    val primarioOscuro: Color,
    val secundarioOscuro: Color,
    val terciarioOscuro: Color
) {
    SISTEMA(
        "Blanco y negro",
        "El diseño base de la aplicación",
        Tinta, GrisTexto, GrisTexto,
        TintaClara, TextoOscuro, TextoOscuro
    ),
    MORADO(
        "Morado clásico",
        "El tema por defecto de la aplicación",
        Purple40, PurpleGrey40, Pink40,
        Purple80, PurpleGrey80, Pink80
    ),
    AZUL(
        "Azul océano",
        "Tonos fríos y sobrios",
        Color(0xFF1565C0), Color(0xFF546E7A), Color(0xFF00838F),
        Color(0xFF90CAF9), Color(0xFFB0BEC5), Color(0xFF80DEEA)
    ),
    VERDE(
        "Verde bosque",
        "Tonos naturales y relajados",
        Color(0xFF2E7D32), Color(0xFF5D6B4F), Color(0xFF6D4C41),
        Color(0xFFA5D6A7), Color(0xFFC5CFB8), Color(0xFFBCAAA4)
    ),
    NARANJA(
        "Naranja cálido",
        "Tonos energéticos y llamativos",
        Color(0xFFE65100), Color(0xFF795548), Color(0xFFF9A825),
        Color(0xFFFFCC80), Color(0xFFD7CCC8), Color(0xFFFFE082)
    );

    companion object {
        fun desdeNombre(nombre: String?): PerfilTema =
            values().firstOrNull { it.name == nombre } ?: SISTEMA
    }
}


enum class ModoTema(val etiqueta: String) {
    SISTEMA("Sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro");

    companion object {
        fun desdeNombre(nombre: String?): ModoTema =
            values().firstOrNull { it.name == nombre } ?: SISTEMA
    }
}

@Composable
fun PerfilesScreen(
    perfilActual: PerfilTema,
    modoActual: ModoTema,
    onPerfilChange: (PerfilTema) -> Unit,
    onModoChange: (ModoTema) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Encabezado(
            titulo = "Apariencia",
            subtitulo = "Elige el modo de pantalla y el perfil de color.",
            volverA = "Configuración",
            onVolver = onBack
        )

        Text(text = "Modo de pantalla", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModoTema.values().forEach { modo ->
                FilterChip(
                    selected = modo == modoActual,
                    onClick = { onModoChange(modo) },
                    label = { Text(modo.etiqueta) }
                )
            }
        }

        Text(text = "Perfil de color", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        PerfilTema.values().forEach { perfil ->
            PerfilCard(
                perfil = perfil,
                seleccionado = perfil == perfilActual,
                onClick = { onPerfilChange(perfil) }
            )
        }
    }
}

@Composable
private fun PerfilCard(perfil: PerfilTema, seleccionado: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (seleccionado) 2.dp else 1.dp,
            color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = perfil.etiqueta, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = perfil.descripcion,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (seleccionado) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "✔ En uso",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Muestra(perfil.primarioClaro)
                Muestra(perfil.secundarioClaro)
                Muestra(perfil.terciarioClaro)
            }
        }
    }
}

@Composable
private fun Muestra(color: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(color = color, shape = CircleShape)
    )
}

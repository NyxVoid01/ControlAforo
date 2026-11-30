package com.example.controlaforo.ui.theme

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.io.IOException
import java.util.UUID
import kotlin.concurrent.thread

/**
 * Conexión Bluetooth (SPP) con el HC-05/HC-06 del Arduino.
 * - Recibe "ENTRADA" y actualiza Firestore (mismo documento que usa el resto de la app).
 * - Envía comandos al Arduino ("LED:1", "LED:0").
 * - Se reconecta sola si se pierde la conexión.
 */
object BluetoothAforo {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    val estado = mutableStateOf("Desconectado")

    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var activo = false
    private var hilo: Thread? = null

    val conectando: Boolean get() = activo

    @SuppressLint("MissingPermission")
    fun iniciar(dispositivo: BluetoothDevice) {
        detener()
        activo = true
        hilo = thread(isDaemon = true) {
            while (activo) {
                try {
                    estado.value = "Conectando..."
                    val s = dispositivo.createRfcommSocketToServiceRecord(SPP_UUID)
                    s.connect()
                    socket = s
                    estado.value = "Conectado a ${dispositivo.name ?: dispositivo.address}"

                    val lector = s.inputStream.bufferedReader()
                    while (activo) {
                        val linea = lector.readLine() ?: break
                        procesar(linea.trim())
                    }
                } catch (_: IOException) {
                    // se reintenta abajo
                } catch (_: SecurityException) {
                    estado.value = "Sin permiso de Bluetooth"
                    activo = false
                }
                cerrarSocket()
                if (activo) {
                    estado.value = "Reconectando..."
                    try {
                        Thread.sleep(3000)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }
            estado.value = "Desconectado"
        }
    }

    fun detener() {
        activo = false
        cerrarSocket()
        hilo?.interrupt()
        hilo = null
        estado.value = "Desconectado"
    }

    private fun cerrarSocket() {
        try {
            socket?.close()
        } catch (_: IOException) {
        }
        socket = null
    }

    /** Envía un comando de texto al Arduino (ej: "LED:1"). */
    fun enviar(texto: String) {
        val s = socket ?: return
        thread(isDaemon = true) {
            try {
                s.outputStream.write((texto + "\n").toByteArray())
                s.outputStream.flush()
            } catch (_: IOException) {
            }
        }
    }

    private fun procesar(mensaje: String) {
        if (mensaje == "ENTRADA") registrarEntradaSensor()
        // "OK:..." y "PONG" son respuestas del Arduino; no requieren acción
    }

    private fun registrarEntradaSensor() {
        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("control_presencia").document("espacio_principal")
        db.runTransaction { tx ->
            val actual = tx.get(ref).getLong("personas_actuales")?.toInt() ?: 0
            val nuevo = actual + 1
            tx.update(
                ref,
                mapOf(
                    "personas_actuales" to nuevo,
                    "luz_indicadora" to "roja"
                )
            )
            nuevo
        }.addOnSuccessListener { nuevo ->
            db.collection("historial_movimientos").add(
                mapOf(
                    "accion" to "Entrada",
                    "usuario" to "Sensor Arduino",
                    "personas_resultado" to nuevo,
                    "fecha_hora" to Timestamp.now()
                )
            )
        }
    }
}

private fun tienePermisoBluetooth(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED

/** Tarjeta para elegir el HC-05 (ya emparejado en Ajustes del celular) y conectar. */
@SuppressLint("MissingPermission")
@Composable
fun BluetoothPanel() {
    val context = LocalContext.current
    var permiso by remember { mutableStateOf(tienePermisoBluetooth(context)) }
    var mostrarLista by remember { mutableStateOf(false) }
    val estado by BluetoothAforo.estado

    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permiso = concedido
        if (concedido) mostrarLista = true
    }

    Tarjeta {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Sensor Bluetooth", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(estado, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    if (permiso) mostrarLista = true
                    else pedirPermiso.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }) { Text("Conectar") }
                if (BluetoothAforo.conectando) {
                    OutlinedButton(onClick = { BluetoothAforo.detener() }) { Text("Desconectar") }
                }
            }
        }
    }

    if (mostrarLista) {
        val adaptador = context.getSystemService(BluetoothManager::class.java)?.adapter
        val dispositivos = adaptador?.bondedDevices?.toList() ?: emptyList()
        AlertDialog(
            onDismissRequest = { mostrarLista = false },
            title = { Text("Dispositivos emparejados") },
            text = {
                if (dispositivos.isEmpty()) {
                    Text("No hay dispositivos. Empareja el HC-05 en Ajustes > Bluetooth (clave 1234 o 0000).")
                } else {
                    Column {
                        dispositivos.forEach { d ->
                            Text(
                                text = d.name ?: d.address,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        BluetoothAforo.iniciar(d)
                                        mostrarLista = false
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarLista = false }) { Text("Cerrar") }
            }
        )
    }
}

package com.example.controlaforo.ui.theme

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import java.util.UUID


@SuppressLint("MissingPermission")
object BluetoothAforo {
    private val SERVICIO = UUID.fromString("19B10000-E8F2-537E-4F6C-D104768A1214")
    private val CHAR_EVENTOS = UUID.fromString("19B10001-E8F2-537E-4F6C-D104768A1214")
    private val CHAR_COMANDOS = UUID.fromString("19B10002-E8F2-537E-4F6C-D104768A1214")
    private val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    val estado = mutableStateOf("Desconectado")

    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null

    @Volatile private var activo = false
    @Volatile private var gatt: BluetoothGatt? = null
    @Volatile private var charComandos: BluetoothGattCharacteristic? = null
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null

    private val cola = ArrayDeque<String>()
    private var escribiendo = false

    val conectando: Boolean get() = activo

    fun iniciar(context: Context) {
        detener()
        appContext = context.applicationContext
        activo = true
        handler.post { escanear() }
    }

    fun detener() {
        activo = false
        handler.removeCallbacksAndMessages(null)
        detenerEscaneo()
        limpiarGatt()
        estado.value = "Desconectado"
    }

    // ---------- Escaneo ----------

    private fun escanear() {
        if (!activo) return
        val ctx = appContext ?: return
        val adaptador = ctx.getSystemService(BluetoothManager::class.java)?.adapter
        if (adaptador == null || !adaptador.isEnabled) {
            estado.value = "Bluetooth apagado"
            handler.postDelayed({ escanear() }, 3000)
            return
        }
        scanner = adaptador.bluetoothLeScanner
        estado.value = "Buscando Arduino..."
        val filtros = listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICIO)).build())
        val ajustes = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        try {
            scanner?.startScan(filtros, ajustes, scanCallback)
        } catch (_: SecurityException) {
            estado.value = "Sin permiso de Bluetooth"
            activo = false
            return
        }
        handler.postDelayed(timeoutEscaneo, 10000)
    }

    private val timeoutEscaneo = Runnable {
        detenerEscaneo()
        if (activo) handler.postDelayed({ escanear() }, 3000)
    }

    private fun detenerEscaneo() {
        handler.removeCallbacks(timeoutEscaneo)
        try {
            scanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (gatt != null || !activo) return
            detenerEscaneo()
            conectar(result.device)
        }

        override fun onScanFailed(errorCode: Int) {
            estado.value = "Error al buscar ($errorCode)"
            if (activo) handler.postDelayed({ escanear() }, 3000)
        }
    }

    // ---------- Conexión GATT ----------

    private fun conectar(dispositivo: BluetoothDevice) {
        val ctx = appContext ?: return
        estado.value = "Conectando..."
        gatt = dispositivo.connectGatt(ctx, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    private fun limpiarGatt() {
        try {
            gatt?.close()
        } catch (_: Exception) {
        }
        gatt = null
        charComandos = null
        synchronized(cola) {
            cola.clear()
            escribiendo = false
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                handler.post {
                    limpiarGatt()
                    if (activo) {
                        estado.value = "Reconectando..."
                        handler.postDelayed({ escanear() }, 3000)
                    }
                }
            }
        }

        @Suppress("DEPRECATION")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val servicio = g.getService(SERVICIO)
            val eventos = servicio?.getCharacteristic(CHAR_EVENTOS)
            val comandos = servicio?.getCharacteristic(CHAR_COMANDOS)
            if (eventos == null || comandos == null) {
                estado.value = "Servicio del Arduino no encontrado"
                g.disconnect()
                return
            }
            charComandos = comandos
            g.setCharacteristicNotification(eventos, true)
            val descriptor = eventos.getDescriptor(CCCD)
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            g.writeDescriptor(descriptor)
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            // Recién aquí queda lista la conexión (notificaciones activas)
            estado.value = "Conectado a ControlAforo"
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            val mensaje = String(c.value ?: return).trim()
            procesar(mensaje)
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            synchronized(cola) {
                escribiendo = false
                escribirSiguiente()
            }
        }
    }

    // ---------- Envío de comandos ----------

    /** Envía un comando de texto al Arduino (ej: "LED:1"). */
    fun enviar(texto: String) {
        if (gatt == null || charComandos == null) return
        synchronized(cola) {
            cola.add(texto)
            escribirSiguiente()
        }
    }

    @Suppress("DEPRECATION")
    private fun escribirSiguiente() {
        if (escribiendo) return
        val g = gatt ?: return
        val c = charComandos ?: return
        val texto = cola.removeFirstOrNull() ?: return
        c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        c.value = texto.toByteArray()
        escribiendo = g.writeCharacteristic(c)
    }

    // ---------- Mensajes del Arduino ----------

    private fun procesar(mensaje: String) {
        if (mensaje.startsWith("ENTRADA")) registrarEntradaSensor()
        // "PONG" es respuesta a PING; no requiere acción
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

private fun permisosBle(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    else
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

/** Tarjeta para conectar con el Arduino por BLE. */
@Composable
fun BluetoothPanel() {
    val context = LocalContext.current
    val estado by BluetoothAforo.estado

    val pedirPermisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.all { it }) BluetoothAforo.iniciar(context)
        else BluetoothAforo.estado.value = "Permisos de Bluetooth denegados"
    }

    Tarjeta {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Sensor Bluetooth", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(estado, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    val faltan = permisosBle().any {
                        ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                    }
                    if (faltan) pedirPermisos.launch(permisosBle())
                    else BluetoothAforo.iniciar(context)
                }) { Text("Conectar") }
                if (BluetoothAforo.conectando) {
                    OutlinedButton(onClick = { BluetoothAforo.detener() }) { Text("Desconectar") }
                }
            }
        }
    }
}

package com.example.controlaforo

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.controlaforo.ui.theme.ConfiguracionScreen
import com.example.controlaforo.ui.theme.ControlAforoTheme
import com.example.controlaforo.ui.theme.Demo
import com.example.controlaforo.ui.theme.FechaScreen
import com.example.controlaforo.ui.theme.LoginScreen
import com.example.controlaforo.ui.theme.MainScreen
import com.example.controlaforo.ui.theme.ModoTema
import com.example.controlaforo.ui.theme.PerfilTema
import com.example.controlaforo.ui.theme.PerfilesScreen
import com.example.controlaforo.ui.theme.inicioDelDia
import com.google.firebase.auth.FirebaseAuth


enum class Pantalla { PRINCIPAL, CONFIGURACION, FECHA, APARIENCIA }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()


        val prefs = getSharedPreferences("ajustes_tema", Context.MODE_PRIVATE)

        setContent {
            var perfil by remember {
                mutableStateOf(PerfilTema.desdeNombre(prefs.getString("perfil", null)))
            }
            var modo by remember {
                mutableStateOf(ModoTema.desdeNombre(prefs.getString("modo", null)))
            }
            val oscuro = when (modo) {
                ModoTema.SISTEMA -> isSystemInDarkTheme()
                ModoTema.CLARO -> false
                ModoTema.OSCURO -> true
            }

            ControlAforoTheme(darkTheme = oscuro, perfil = perfil) {
                var isLoggedIn by remember {
                    mutableStateOf(Demo.ACTIVO || FirebaseAuth.getInstance().currentUser != null)
                }
                var pantalla by rememberSaveable { mutableStateOf(Pantalla.PRINCIPAL) }
                // Día que filtra la lista de Registros (inicio del día en milisegundos)
                var fechaMillis by rememberSaveable {
                    mutableStateOf(inicioDelDia(System.currentTimeMillis()))
                }

                BackHandler(enabled = isLoggedIn && pantalla != Pantalla.PRINCIPAL) {
                    pantalla = when (pantalla) {
                        Pantalla.APARIENCIA -> Pantalla.CONFIGURACION
                        else -> Pantalla.PRINCIPAL
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val contenido = Modifier.padding(innerPadding)

                    if (isLoggedIn) {
                        when (pantalla) {
                            Pantalla.PRINCIPAL -> MainScreen(
                                fechaMillis = fechaMillis,
                                onOpenConfiguracion = { pantalla = Pantalla.CONFIGURACION },
                                onOpenFecha = { pantalla = Pantalla.FECHA },
                                modifier = contenido
                            )

                            Pantalla.CONFIGURACION -> ConfiguracionScreen(
                                onBack = { pantalla = Pantalla.PRINCIPAL },
                                onOpenApariencia = { pantalla = Pantalla.APARIENCIA },
                                onLogout = {
                                    if (!Demo.ACTIVO) FirebaseAuth.getInstance().signOut()
                                    isLoggedIn = Demo.ACTIVO
                                    pantalla = Pantalla.PRINCIPAL
                                },
                                modifier = contenido
                            )

                            Pantalla.FECHA -> FechaScreen(
                                fechaActual = fechaMillis,
                                onAplicar = {
                                    fechaMillis = it
                                    pantalla = Pantalla.PRINCIPAL
                                },
                                onBack = { pantalla = Pantalla.PRINCIPAL },
                                modifier = contenido
                            )

                            Pantalla.APARIENCIA -> PerfilesScreen(
                                perfilActual = perfil,
                                modoActual = modo,
                                onPerfilChange = {
                                    perfil = it
                                    prefs.edit().putString("perfil", it.name).apply()
                                },
                                onModoChange = {
                                    modo = it
                                    prefs.edit().putString("modo", it.name).apply()
                                },
                                onBack = { pantalla = Pantalla.CONFIGURACION },
                                modifier = contenido
                            )
                        }
                    } else {
                        LoginScreen(
                            onLoginSuccess = { isLoggedIn = true },
                            modifier = contenido
                        )
                    }
                }
            }
        }
    }
}

package com.example.sinapadefinitiveversion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.sinapadefinitiveversion.ui.theme.SinapaTheme
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

// ─────────────────────────────────────────────────────────────────────────────
// Pantallas disponibles
// ─────────────────────────────────────────────────────────────────────────────
sealed class Pantalla {
    object Camara : Pantalla()
    object Historial : Pantalla()
}

// TEMPORAL: hasta que esté JWT, usamos un userId fijo de prueba
// Cuando agreguemos auth, esto vendrá del token decodificado
const val USER_ID_DEMO = "demo_user"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            SinapaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainLogic()
                }
            }
        }
    }
}

@Composable
fun MainLogic() {
    val context = LocalContext.current
    var tienePermiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED
        )
    }

    var pantallaActual by remember { mutableStateOf<Pantalla>(Pantalla.Camara) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { tienePermiso = it }

    LaunchedEffect(Unit) {
        if (!tienePermiso) launcher.launch(Manifest.permission.CAMERA)
    }

    if (!tienePermiso) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Acepta los permisos de cámara para empezar.")
        }
        return
    }

    when (pantallaActual) {
        is Pantalla.Camara -> CameraScreen(
            onIrAHistorial = { pantallaActual = Pantalla.Historial }
        )
        is Pantalla.Historial -> HistorialScreen(
            userId = USER_ID_DEMO,
            onVolver = { pantallaActual = Pantalla.Camara }
        )
    }
}
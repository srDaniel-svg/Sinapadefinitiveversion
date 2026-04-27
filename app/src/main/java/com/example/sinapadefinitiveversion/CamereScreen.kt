package com.example.sinapadefinitiveversion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// Estados de la pantalla
// ─────────────────────────────────────────────────────────────────────────────
sealed class AnalisisUiState {
    object Idle : AnalisisUiState()
    object Cargando : AnalisisUiState()
    data class Exito(val resultado: AnalisisResult) : AnalisisUiState()
    data class Error(val mensaje: String) : AnalisisUiState()
}

// ─────────────────────────────────────────────────────────────────────────────
// Pantalla principal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CameraScreen(onIrAHistorial: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var uiState by remember { mutableStateOf<AnalisisUiState>(AnalisisUiState.Idle) }

    // ── Launchers ────────────────────────────────────────────────────────────
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { newBitmap ->
        if (newBitmap != null) {
            bitmap = newBitmap
            uiState = AnalisisUiState.Cargando
            scope.launch {
                val result = ApiClient.enviarImagen(newBitmap, userId = USER_ID_DEMO)
                uiState = if (result.status == "error")
                    AnalisisUiState.Error(result.errorMessage ?: "Error desconocido")
                else
                    AnalisisUiState.Exito(result)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val selectedBitmap = uriToBitmap(context, uri)
            if (selectedBitmap != null) {
                bitmap = selectedBitmap
                uiState = AnalisisUiState.Cargando
                scope.launch {
                    val result = ApiClient.enviarImagen(selectedBitmap, userId = USER_ID_DEMO)
                    uiState = if (result.status == "error")
                        AnalisisUiState.Error(result.errorMessage ?: "Error desconocido")
                    else
                        AnalisisUiState.Exito(result)
                }
            } else {
                uiState = AnalisisUiState.Error("No se pudo cargar la imagen")
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted -> if (isGranted) cameraLauncher.launch() }

    // ── UI ───────────────────────────────────────────────────────────────────
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "Sinapa — Análisis de Suelo",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Imagen capturada
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Imagen seleccionada",
                modifier = Modifier
                    .size(260.dp)
                    .padding(bottom = 16.dp)
            )
        }

        // Botones
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                if (granted == PackageManager.PERMISSION_GRANTED) cameraLauncher.launch()
                else permissionLauncher.launch(Manifest.permission.CAMERA)
            }) { Text("Cámara") }

            Button(onClick = {
                galleryLauncher.launch("image/*")
            }) { Text("Galería") }

            OutlinedButton(onClick = onIrAHistorial) {
                Text("Historial")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Resultado según estado
        when (val state = uiState) {
            is AnalisisUiState.Idle ->
                Text("Toma o selecciona una foto del informe de laboratorio",
                    color = Color.Gray)

            is AnalisisUiState.Cargando ->
                CircularProgressIndicator()

            is AnalisisUiState.Error ->
                Text("⚠️ ${state.mensaje}", color = MaterialTheme.colorScheme.error)

            is AnalisisUiState.Exito ->
                ResultadoCard(resultado = state.resultado)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Card con los campos del análisis bien formateados
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ResultadoCard(resultado: AnalisisResult) {
    val d = resultado.datos

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Estado del análisis
            val estadoColor = if (resultado.status == "ok") Color(0xFF2E7D32) else Color(0xFFF57C00)
            Text(
                text = "Estado: ${resultado.status.uppercase()}",
                color = estadoColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // ── Metadatos ────────────────────────────────────────────────────
            SectionTitle("Información del informe")
            CampoFila("N° muestra",  d.numeroMuestra)
            CampoFila("Laboratorio", d.laboratorio)
            CampoFila("Fecha",       d.fechaAnalisis)

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // ── Parámetros químicos ──────────────────────────────────────────
            SectionTitle("Parámetros químicos")
            CampoFila("pH",                    d.ph?.formatear())
            CampoFila("Materia orgánica",      d.materiaOrganica?.formatear(), "%")
            CampoFila("Nitrógeno (N)",         d.nitrogeno?.formatear(), "ppm")
            CampoFila("Fósforo (P)",           d.fosforo?.formatear(), "ppm")
            CampoFila("Potasio (K)",           d.potasio?.formatear(), "ppm")
            CampoFila("Calcio (Ca)",           d.calcio?.formatear())
            CampoFila("Magnesio (Mg)",         d.magnesio?.formatear())
            CampoFila("Sodio (Na)",            d.sodio?.formatear())
            CampoFila("Cond. eléctrica",       d.conductividadElectrica?.formatear(), "dS/m")
            CampoFila("CIC",                   d.cic?.formatear())

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // ── Parámetros físicos ───────────────────────────────────────────
            SectionTitle("Parámetros físicos")
            CampoFila("Textura", d.textura)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Componentes auxiliares
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SectionTitle(titulo: String) {
    Text(
        text = titulo,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = Color.Gray,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun CampoFila(label: String, valor: String?, unidad: String? = null) {
    if (valor == null) return  // No mostrar campos vacíos
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.DarkGray, fontSize = 14.sp)
        Text(
            text = if (unidad != null) "$valor $unidad" else valor,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

// Formatea Double a 2 decimales y quita ceros innecesarios
private fun Double.formatear(): String =
    if (this == kotlin.math.floor(this)) this.toInt().toString()
    else "%.2f".format(this)

// ─────────────────────────────────────────────────────────────────────────────
// Utilidad: Uri → Bitmap (sin cambios)
// ─────────────────────────────────────────────────────────────────────────────
fun uriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
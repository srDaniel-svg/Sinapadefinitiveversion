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
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.sinapadefinitiveversion.R
import com.example.sinapadefinitiveversion.ui.theme.AgroGreenLight
import com.example.sinapadefinitiveversion.ui.theme.AgroGreenPrimary
import com.example.sinapadefinitiveversion.ui.theme.TextGray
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
@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_sinapa),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "SINAPA",
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onIrAHistorial) {
                        Icon(Icons.Default.History, contentDescription = "Historial")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            AgroGreenLight.copy(alpha = 0.3f)
                        )
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Análisis de Suelos Inteligente",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Digitaliza tus reportes de laboratorio en segundos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Selector de Imagen Profesional
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable {
                        galleryLauncher.launch("image/*")
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Overlay para cambiar imagen
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Subir reporte de suelo",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "JPG o PNG",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Botón de Acción Principal
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    if (granted == PackageManager.PERMISSION_GRANTED) cameraLauncher.launch()
                    else permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text("TOMAR FOTO AHORA", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Resultado según estado
            Crossfade(targetState = uiState, label = "stateTransition") { state: AnalisisUiState ->
                when (state) {
                    is AnalisisUiState.Idle -> {
                        if (bitmap == null) {
                            InfoCard(
                                title = "¿Cómo funciona?",
                                description = "Toma una foto clara del documento de análisis físico-químico de tu suelo. Nuestro sistema extraerá los datos automáticamente."
                            )
                        }
                    }
                    is AnalisisUiState.Cargando -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Spacer(Modifier.height(16.dp))
                            Text("Procesando reporte con IA...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AnalisisUiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("⚠️", fontSize = 24.sp)
                                Spacer(Modifier.width(12.dp))
                                Text(state.mensaje, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                    is AnalisisUiState.Exito -> {
                        ResultadoCard(resultado = state.resultado)
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // Pie de página institucional (AgroSintec Branding)
            Column(
                modifier = Modifier.padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "AgroSintec | Sinapa v1.0.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Abril 2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun InfoCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header del Reporte
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REPORTE DE SUELO",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ID: ${resultado.analisisId.take(8).uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                
                Surface(
                    color = if (resultado.status == "ok") Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = resultado.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (resultado.status == "ok") Color(0xFF2E7D32) else Color(0xFFE65100),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Metadatos ────────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth()) {
                InfoColumn(Modifier.weight(1f), "Laboratorio", d.laboratorio ?: "No detectado")
                InfoColumn(Modifier.weight(1f), "Muestra", d.numeroMuestra ?: "—")
                InfoColumn(Modifier.weight(1f), "Fecha", d.fechaAnalisis ?: "—")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), thickness = 0.5.dp)

            // ── Parámetros Químicos ──────────────────────────────────────────
            Text(
                "PARÁMETROS QUÍMICOS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Grid de parámetros (2 columnas)
            val params = listOf(
                Triple("pH", d.ph?.formatear(), ""),
                Triple("M. Orgánica", d.materiaOrganica?.formatear(), "%"),
                Triple("Nitrógeno (N)", d.nitrogeno?.formatear(), "ppm"),
                Triple("Fósforo (P)", d.fosforo?.formatear(), "ppm"),
                Triple("Potasio (K)", d.potasio?.formatear(), "ppm"),
                Triple("Conductividad", d.conductividadElectrica?.formatear(), "dS/m"),
                Triple("Calcio (Ca)", d.calcio?.formatear(), "meq/100g"),
                Triple("Magnesio (Mg)", d.magnesio?.formatear(), "meq/100g"),
                Triple("Sodio (Na)", d.sodio?.formatear(), "meq/100g"),
                Triple("C.I.C.", d.cic?.formatear(), "meq/100g")
            )

            params.chunked(2).forEach { rowParams ->
                Row(Modifier.fillMaxWidth()) {
                    rowParams.forEach { (label, valor, unit) ->
                        ParamGridItem(Modifier.weight(1f), label, valor, unit)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), thickness = 0.5.dp)

            // ── Parámetros Físicos ───────────────────────────────────────────
            SectionTitle("Parámetros Físicos")
            CampoFila("Textura", d.textura)
            
            Spacer(Modifier.height(12.dp))
            
            // Botón de compartir o guardar (Placeholder UI)
            OutlinedButton(
                onClick = { /* Implementar exportar PDF o compartir */ },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Exportar Informe Completo")
            }
        }
    }
}

@Composable
fun InfoColumn(modifier: Modifier, label: String, value: String) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun ParamGridItem(modifier: Modifier, label: String, valor: String?, unit: String) {
    Row(
        modifier = modifier.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextGray)
            Text(
                text = if (valor != null) "$valor $unit" else "—",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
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
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp, top = 4.dp)
    )
}

@Composable
private fun CampoFila(label: String, valor: String?, unidad: String? = null) {
    if (valor == null) return  // No mostrar campos vacíos
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(
            text = if (unidad != null) "$valor $unidad" else valor,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// Formatea Double a 2 decimales y quita ceros innecesarios
private fun Double.formatear(): String =
    if (this == kotlin.math.floor(this)) this.toInt().toString()
    else "%.2f".format(this)

val TextGray = Color(0xFF757575)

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
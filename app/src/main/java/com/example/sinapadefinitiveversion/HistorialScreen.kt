package com.example.sinapadefinitiveversion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sinapadefinitiveversion.ui.theme.AgroGreenLight
import com.example.sinapadefinitiveversion.ui.theme.AgroGreenPrimary

// ─────────────────────────────────────────────────────────────────────────────
// Estados
// ─────────────────────────────────────────────────────────────────────────────
sealed class HistorialUiState {
    object Cargando : HistorialUiState()
    data class Exito(val analisis: List<AnalisisResult>) : HistorialUiState()
    data class Error(val mensaje: String) : HistorialUiState()
}

// ─────────────────────────────────────────────────────────────────────────────
// Pantalla principal
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    userId: String,
    onVolver: () -> Unit
) {
    var uiState by remember { mutableStateOf<HistorialUiState>(HistorialUiState.Cargando) }

    // Cargar historial al entrar
    LaunchedEffect(userId) {
        uiState = HistorialUiState.Cargando
        ApiClient.obtenerHistorial(userId)
            .onSuccess { lista ->
                uiState = HistorialUiState.Exito(lista)
            }
            .onFailure { error ->
                uiState = HistorialUiState.Error(
                    error.localizedMessage ?: "Error al cargar historial"
                )
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de Análisis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { /* Implementar búsqueda */ }) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            AgroGreenLight.copy(alpha = 0.2f)
                        )
                    )
                )
        ) {
            when (val state = uiState) {
                is HistorialUiState.Cargando -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                is HistorialUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("⚠️", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(state.mensaje, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { /* Reintentar logic */ }, Modifier.padding(top = 16.dp)) {
                            Text("Reintentar")
                        }
                    }
                }

                is HistorialUiState.Exito -> {
                    if (state.analisis.isEmpty()) {
                        EmptyHistorialState()
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.analisis) { analisis ->
                                HistorialItem(analisis = analisis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyHistorialState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CalendarMonth, 
            contentDescription = null, 
            modifier = Modifier.size(80.dp),
            tint = Color.Gray.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "No hay registros",
            style = MaterialTheme.typography.titleLarge,
            color = Color.Gray
        )
        Text(
            "Tus análisis aparecerán aquí una vez procesados",
            textAlign = TextAlign.Center,
            color = Color.Gray.copy(alpha = 0.7f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Item de la lista
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HistorialItem(analisis: AnalisisResult) {
    val d = analisis.datos
    val esExitoso = analisis.status == "ok"
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (esExitoso) AgroGreenLight else Color(0xFFFFEBEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (esExitoso) Icons.Default.Science else Icons.Default.Science,
                            contentDescription = null,
                            tint = if (esExitoso) AgroGreenPrimary else Color.Red,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = d.laboratorio ?: "Laboratorio Desconocido",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                            Text(
                                text = "Muestra: ${d.numeroMuestra ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                    }
                }
                
                Surface(
                    color = if (esExitoso) AgroGreenPrimary.copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (esExitoso) "COMPLETO" else "ERROR",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (esExitoso) AgroGreenPrimary else Color.Red,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
            
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResumenParametros(d)
                
                Text(
                    text = d.fechaAnalisis ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun ResumenParametros(d: DatosSuelo) {
    val parametros = buildList {
        d.ph?.let { add("pH" to it.formatear()) }
        d.materiaOrganica?.let { add("MO" to "${it.formatear()}%") }
        d.nitrogeno?.let { add("N" to "${it.formatear()} ppm") }
        d.fosforo?.let { add("P" to "${it.formatear()} ppm") }
        d.potasio?.let { add("K" to "${it.formatear()} ppm") }
    }

    if (parametros.isEmpty()) {
        Text(
            text = "Sin datos extraídos",
            color = Color.Gray,
            fontSize = 12.sp
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        parametros.take(4).forEach { (label, valor) ->
            ParametroChip(label = label, valor = valor)
        }
    }
}

@Composable
private fun ParametroChip(label: String, valor: String) {
    Column(
        modifier = Modifier
            .background(
                color = Color(0xFFE8F5E9),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF2E7D32),
            fontWeight = FontWeight.Bold
        )
        Text(
            text = valor,
            fontSize = 12.sp,
            color = Color(0xFF1B5E20)
        )
    }
}

// Helper para formatear Double (mismo que en CameraScreen)
private fun Double.formatear(): String =
    if (this == kotlin.math.floor(this)) this.toInt().toString()
    else "%.2f".format(this)
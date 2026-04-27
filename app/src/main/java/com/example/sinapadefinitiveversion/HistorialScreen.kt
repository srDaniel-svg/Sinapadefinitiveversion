package com.example.sinapadefinitiveversion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onVolver) {
                Text("← Volver")
            }
            Text(
                text = "Historial",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Contenido según estado
        when (val state = uiState) {
            is HistorialUiState.Cargando -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is HistorialUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚠️ ${state.mensaje}",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is HistorialUiState.Exito -> {
                if (state.analisis.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aún no tienes análisis guardados",
                            color = Color.Gray
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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

// ─────────────────────────────────────────────────────────────────────────────
// Item de la lista
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HistorialItem(analisis: AnalisisResult) {
    val d = analisis.datos
    val estadoColor = if (analisis.status == "ok") Color(0xFF2E7D32) else Color(0xFFF57C00)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            // Header del item
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = d.laboratorio ?: "Sin laboratorio",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = analisis.status.uppercase(),
                    color = estadoColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Fecha y muestra
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = d.fechaAnalisis ?: "—",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                d.numeroMuestra?.let {
                    Text(
                        text = "N° $it",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Resumen rápido de parámetros clave
            ResumenParametros(d)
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
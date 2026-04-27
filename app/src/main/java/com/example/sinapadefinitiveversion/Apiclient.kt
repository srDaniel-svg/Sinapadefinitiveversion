package com.example.sinapadefinitiveversion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import java.util.concurrent.TimeUnit

// ─────────────────────────────────────────────────────────────────────────────
// CONFIGURACIÓN
// ─────────────────────────────────────────────────────────────────────────────
object ApiConfig {
    const val BASE_URL = "http://54.207.168.153:8000"
    const val ENDPOINT_PROCESAR = "$BASE_URL/analisis/procesar"
    const val ENDPOINT_HISTORIAL = "$BASE_URL/analisis/historial"
}

// ─────────────────────────────────────────────────────────────────────────────
// MODELOS
// ─────────────────────────────────────────────────────────────────────────────
data class DatosSuelo(
    val numeroMuestra: String? = null,
    val laboratorio: String? = null,
    val fechaAnalisis: String? = null,
    val ph: Double? = null,
    val materiaOrganica: Double? = null,
    val nitrogeno: Double? = null,
    val fosforo: Double? = null,
    val potasio: Double? = null,
    val calcio: Double? = null,
    val magnesio: Double? = null,
    val sodio: Double? = null,
    val conductividadElectrica: Double? = null,
    val cic: Double? = null,
    val textura: String? = null
)

data class AnalisisResult(
    val analisisId: String,
    val userId: String?,
    val datos: DatosSuelo,
    val status: String,
    val errorMessage: String? = null
)

// ─────────────────────────────────────────────────────────────────────────────
// CLIENTE HTTP
// ─────────────────────────────────────────────────────────────────────────────
object ApiClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Envía la imagen al backend y devuelve un AnalisisResult.
     */
    suspend fun enviarImagen(bitmap: Bitmap, userId: String? = null): AnalisisResult =
        withContext(Dispatchers.IO) {
            try {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                val imageBytes = stream.toByteArray()

                val bodyBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "imagen",
                        "analisis.jpg",
                        imageBytes.toRequestBody("image/jpeg".toMediaType())
                    )

                if (userId != null) {
                    bodyBuilder.addFormDataPart("user_id", userId)
                }

                val request = Request.Builder()
                    .url(ApiConfig.ENDPOINT_PROCESAR)
                    .post(bodyBuilder.build())
                    .build()

                val response = http.newCall(request).execute()
                val bodyString = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    return@withContext AnalisisResult(
                        analisisId = "",
                        userId = userId,
                        datos = DatosSuelo(),
                        status = "error",
                        errorMessage = "Error del servidor: ${response.code}"
                    )
                }

                parsearAnalisis(JSONObject(bodyString))

            } catch (e: Exception) {
                AnalisisResult(
                    analisisId = "",
                    userId = userId,
                    datos = DatosSuelo(),
                    status = "error",
                    errorMessage = "Error de conexión: ${e.localizedMessage}"
                )
            }
        }

    /**
     * Obtiene el historial de análisis de un usuario.
     * Retorna lista vacía si falla.
     */
    suspend fun obtenerHistorial(userId: String): Result<List<AnalisisResult>> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${ApiConfig.ENDPOINT_HISTORIAL}/$userId")
                    .get()
                    .build()

                val response = http.newCall(request).execute()
                val bodyString = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        Exception("Error del servidor: ${response.code}")
                    )
                }

                val array = JSONArray(bodyString)
                val lista = (0 until array.length()).map { i ->
                    parsearAnalisis(array.getJSONObject(i))
                }
                Result.success(lista)

            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // ── Parser JSON → AnalisisResult ─────────────────────────────────────────
    private fun parsearAnalisis(root: JSONObject): AnalisisResult {
        val datos = root.optJSONObject("datos") ?: JSONObject()

        return AnalisisResult(
            analisisId = root.optString("analisis_id", ""),
            userId = root.optString("user_id").ifEmpty { null },
            status = root.optString("status", "error"),
            datos = DatosSuelo(
                numeroMuestra          = datos.optStringOrNull("numero_muestra"),
                laboratorio            = datos.optStringOrNull("laboratorio"),
                fechaAnalisis          = datos.optStringOrNull("fecha_analisis"),
                ph                     = datos.optDoubleOrNull("ph"),
                materiaOrganica        = datos.optDoubleOrNull("materia_organica"),
                nitrogeno              = datos.optDoubleOrNull("nitrogeno"),
                fosforo                = datos.optDoubleOrNull("fosforo"),
                potasio                = datos.optDoubleOrNull("potasio"),
                calcio                 = datos.optDoubleOrNull("calcio"),
                magnesio               = datos.optDoubleOrNull("magnesio"),
                sodio                  = datos.optDoubleOrNull("sodio"),
                conductividadElectrica = datos.optDoubleOrNull("conductividad_electrica"),
                cic                    = datos.optDoubleOrNull("cic"),
                textura                = datos.optStringOrNull("textura")
            )
        )
    }
}

// ── Extensiones helpers para JSONObject ──────────────────────────────────────
private fun JSONObject.optDoubleOrNull(key: String): Double? =
    if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null

private fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) optString(key).ifEmpty { null } else null
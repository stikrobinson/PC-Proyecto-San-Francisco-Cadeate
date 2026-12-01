package ec.edu.espol.cadeate.data.remote

import ec.edu.espol.cadeate.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val status: Int, val body: JSONObject?) : IOException(
    body?.optString("detail")?.takeIf(String::isNotBlank)
        ?: body?.let { error ->
            error.keys().asSequence().mapNotNull { key ->
                error.optJSONArray(key)?.optString(0)?.takeIf(String::isNotBlank)
                    ?: (error.opt(key) as? String)
            }.firstOrNull()
        }
        ?: when (status) {
            401 -> "La sesión o las credenciales no son válidas."
            403 -> "Tu cuenta no tiene permiso para esta operación."
            429 -> "Demasiados intentos. Vuelve a intentar en un minuto."
            else -> "La API devolvió un error ($status)."
        }
)

class CadeateApi(
    private val token: String? = null,
    baseUrl: String = BuildConfig.API_BASE_URL
) {
    private val base = baseUrl.toHttpUrl()

    suspend fun objeto(ruta: String, metodo: String = "GET", datos: JSONObject? = null): JSONObject {
        val body = datos?.toString()?.toRequestBody(JSON)
        return JSONTokener(solicitar(ruta, metodo, body).decodeToString()).nextValue() as JSONObject
    }

    suspend fun lista(ruta: String): List<JSONObject> {
        val datos = JSONTokener(solicitar(ruta).decodeToString()).nextValue() as JSONArray
        return List(datos.length(), datos::getJSONObject)
    }

    suspend fun paginados(ruta: String): List<JSONObject> = buildList {
        var pagina = 1
        do {
            val respuesta = objeto("$ruta?page=$pagina")
            val resultados = respuesta.getJSONArray("results")
            repeat(resultados.length()) { add(resultados.getJSONObject(it)) }
            pagina++
        } while (!respuesta.isNull("next"))
    }

    suspend fun enviarIncidente(datos: RequestBody): JSONObject =
        JSONObject(solicitar("incidentes/", "POST", datos).decodeToString())

    suspend fun eliminar(ruta: String) {
        solicitar(ruta, "DELETE")
    }

    suspend fun obtenerFoto(uuid: String): ByteArray =
        solicitar("incidentes/$uuid/foto/", aceptar = "image/jpeg, image/png")

    private suspend fun solicitar(
        ruta: String,
        metodo: String = "GET",
        datos: RequestBody? = null,
        aceptar: String = "application/json"
    ): ByteArray = withContext(Dispatchers.IO) {
        val url = requireNotNull(base.resolve(ruta))
        require(url.scheme == base.scheme && url.host == base.host && url.port == base.port)
        val request = Request.Builder().url(url).method(metodo, datos).header("Accept", aceptar)
        token?.let { request.header("Authorization", "Bearer $it") }
        cliente.newCall(request.build()).execute().use { respuesta ->
            val bytes = respuesta.body?.bytes() ?: ByteArray(0)
            if (!respuesta.isSuccessful) {
                val error = if (respuesta.code in 400..499) {
                    runCatching { JSONObject(bytes.decodeToString()) }.getOrNull()
                } else null
                throw ApiException(respuesta.code, error)
            }
            bytes
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val cliente = OkHttpClient.Builder()
            .followRedirects(false)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}

suspend fun <T> resultadoApi(bloque: suspend () -> T): Result<T> = try {
    Result.success(bloque())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

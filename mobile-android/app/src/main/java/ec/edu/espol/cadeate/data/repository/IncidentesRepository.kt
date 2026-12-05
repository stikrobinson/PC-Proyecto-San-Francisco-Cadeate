
package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.data.local.ReporteEntity
import ec.edu.espol.cadeate.data.remote.CadeateApi
import ec.edu.espol.cadeate.domain.model.Reporte
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.time.OffsetDateTime

class IncidentesRepository(private val api: CadeateApi) {

    suspend fun propios(usuarioId: String): List<Reporte> =
        api.paginados("incidentes/mios/").map { it.aReporte(usuarioId) }

    suspend fun comunitarios(): List<Reporte> =
        api.paginados("incidentes/").map { it.aReporte() }

    suspend fun pendientes(): List<Reporte> =
        api.paginados("incidentes/pendientes/").map { it.aReporte() }

    suspend fun detalle(uuid: String, usuarioId: String = ""): Reporte =
        api.objeto("incidentes/$uuid/").aReporte(usuarioId)

    suspend fun foto(uuid: String): ByteArray =
        api.obtenerFoto(uuid)

    suspend fun moderar(
        uuid: String,
        estado: String?,
        gravedad: String
    ): Reporte {
        val datos = JSONObject().put("gravedad", gravedad)
        estado?.let { datos.put("estado", it) }

        return api.objeto(
            "incidentes/$uuid/validacion/",
            "PATCH",
            datos
        ).aReporte()
    }

    // Eliminar una publicación.
    suspend fun eliminar(uuid: String) {
        api.eliminar("incidentes/$uuid/")
    }

    suspend fun notificaciones(): List<JSONObject> =
        api.paginados("incidentes/notificaciones/")

    suspend fun enviar(reporte: ReporteEntity, foto: File): Reporte {
        val datos = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "id_incidente",
                requireNotNull(reporte.uuid)
            )
            .addFormDataPart(
                "id_categoria",
                requireNotNull(reporte.categoriaId).toString()
            )
            .addFormDataPart("descripcion", reporte.descripcion)
            .addFormDataPart("gravedad", reporte.gravedad)
            .addFormDataPart(
                "afecta_vulnerables",
                reporte.personasVulnerables.toString()
            )
            .addFormDataPart("latitud", reporte.latitud.toString())
            .addFormDataPart("longitud", reporte.longitud.toString())
            .addFormDataPart(
                "foto",
                "evidencia.jpg",
                foto.asRequestBody("image/jpeg".toMediaType())
            )
            .build()

        return api.enviarIncidente(datos).aReporte(reporte.usuarioId)
    }

    private fun JSONObject.aReporte(usuarioId: String = ""): Reporte =
        Reporte(
            tipoIncidente = getString("categoria_nombre"),
            gravedad = getString("gravedad"),
            personasVulnerables = getBoolean("afecta_vulnerables"),
            descripcion = if (isNull("descripcion")) {
                ""
            } else {
                getString("descripcion")
            },
            fechaRegistro = OffsetDateTime.parse(
                getString("fecha_hora")
            ).toInstant().toEpochMilli(),
            estado = etiquetaEstado(getString("estado")),
            usuarioId = usuarioId,
            estadoSincronizacion = "SINCRONIZADO",
            latitud = optDouble("latitud", 0.0),
            longitud = optDouble("longitud", 0.0),
            ubicacionTexto = if (
                isNull("latitud") || isNull("longitud")
            ) {
                "Ubicación reservada"
            } else {
                ""
            },
            uuid = getString("id_incidente"),
            categoriaId = getInt("id_categoria"),
            tieneFoto = optBoolean("tiene_foto")
        )
}

fun etiquetaEstado(estado: String): String = when (estado) {
    "recibido" -> "Pendiente"
    "validado" -> "Validado"
    "atendido" -> "Atendido"
    "rechazado" -> "Rechazado"
    else -> estado
}


package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.data.local.ReporteDao
import ec.edu.espol.cadeate.data.local.ReporteEntity
import ec.edu.espol.cadeate.data.remote.resultadoApi
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class ReporteRepositoryImpl(
    private val reporteDao: ReporteDao
) : ReporteRepository {

    override fun obtenerReportesPorComunidad(codigoComuna: String): Flow<List<Reporte>> =
        reporteDao.obtenerReportesPorComunidad(codigoComuna).map { lista ->
            lista.map(ReporteEntity::aReporte)
        }

    override fun obtenerTodosLosReportes(): Flow<List<Reporte>> =
        reporteDao.obtenerTodosLosReportes().map { lista -> lista.map(ReporteEntity::aReporte) }

    override suspend fun registrarReporte(reporte: Reporte): Result<Unit> = resultadoApi {
        reporteDao.insertarReporte(
            ReporteEntity(
                tipoIncidente = reporte.tipoIncidente,
                gravedad = reporte.gravedad,
                personasVulnerables = reporte.personasVulnerables,
                descripcion = reporte.descripcion,
                fechaRegistro = reporte.fechaRegistro,
                estado = reporte.estado,
                usuarioId = reporte.usuarioId,
                estadoSincronizacion = reporte.estadoSincronizacion,
                codigoComuna = reporte.codigoComuna,
                nombreUsuario = reporte.nombreUsuario,
                telefonoUsuario = reporte.telefonoUsuario,
                latitud = reporte.latitud,
                longitud = reporte.longitud,
                ubicacionTexto = reporte.ubicacionTexto,
                uuid = reporte.uuid,
                categoriaId = reporte.categoriaId,
                fotoLocal = reporte.fotoLocal
            )
        )
    }

    override fun obtenerReportes(usuarioId: String): Flow<List<Reporte>> =
        reporteDao.obtenerReportesPorUsuario(usuarioId).map { lista ->
            lista.map(ReporteEntity::aReporte)
        }

    override suspend fun obtenerReportePorId(reporteId: Int, usuarioId: String): Reporte? =
        reporteDao.obtenerReportePorId(reporteId, usuarioId)?.aReporte()

    override suspend fun actualizarReporteBorrador(
        reporteId: Int,
        usuarioId: String,
        tipoIncidente: String,
        categoriaId: Int,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String,
        fotoLocal: String?
    ): Result<Unit> = resultadoApi {
        val anterior = reporteDao.obtenerReportePorId(reporteId, usuarioId)?.fotoLocal
        val filas = reporteDao.actualizarReporteBorrador(
            reporteId, usuarioId, tipoIncidente, categoriaId, gravedad,
            personasVulnerables, descripcion, fotoLocal
        )
        check(filas == 1) { "No se pudo actualizar el reporte." }
        if (fotoLocal != null && anterior != null && anterior != fotoLocal) File(anterior).delete()
    }

    override suspend fun eliminarReporteBorrador(
        reporteId: Int,
        usuarioId: String
    ): Result<Unit> = resultadoApi {
        val foto = reporteDao.obtenerReportePorId(reporteId, usuarioId)?.fotoLocal
        val filas = reporteDao.eliminarReporteBorrador(reporteId, usuarioId)
        check(filas == 1) { "No se pudo eliminar el reporte." }
        foto?.let { File(it).delete() }
        Unit
    }

    // Contar reportes de un usuario
    override fun contarReportes(usuarioId: String): Flow<Int> {
        return reporteDao.contarReportesPorUsuario(usuarioId)
    }

    override suspend fun actualizarEstadoLocal(uuid: String, nuevoEstado: String): Result<Unit> = resultadoApi {
        reporteDao.actualizarEstadoPorUuid(uuid, nuevoEstado)
        Unit
    }
}

internal fun ReporteEntity.aReporte() = Reporte(
    id = id,
    tipoIncidente = tipoIncidente,
    gravedad = gravedad,
    personasVulnerables = personasVulnerables,
    descripcion = descripcion,
    fechaRegistro = fechaRegistro,
    estado = estado,
    usuarioId = usuarioId,
    estadoSincronizacion = estadoSincronizacion,
    codigoComuna = codigoComuna,
    nombreUsuario = nombreUsuario,
    telefonoUsuario = telefonoUsuario,
    latitud = latitud,
    longitud = longitud,
    ubicacionTexto = ubicacionTexto,
    uuid = uuid,
    categoriaId = categoriaId,
    fotoLocal = fotoLocal,
    problemaEnvio = problemaEnvio,
    tieneFoto = fotoLocal != null || estadoSincronizacion == "SINCRONIZADO"
)

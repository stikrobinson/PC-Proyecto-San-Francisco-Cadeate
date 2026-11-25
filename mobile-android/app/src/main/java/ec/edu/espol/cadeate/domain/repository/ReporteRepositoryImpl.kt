package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.data.local.ReporteDao
import ec.edu.espol.cadeate.data.local.ReporteEntity
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReporteRepositoryImpl(
    private val reporteDao: ReporteDao
) : ReporteRepository {

    override suspend fun registrarReporte(
        reporte: Reporte
    ): Result<Unit> {
        return try {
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
                    latitud = reporte.latitud,
                    longitud = reporte.longitud,
                    ubicacionTexto = reporte.ubicacionTexto
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun obtenerReportes(
        usuarioId: String
    ): Flow<List<Reporte>> {
        return reporteDao.obtenerReportesPorUsuario(usuarioId).map { lista ->
            lista.map { entity ->
                Reporte(
                    id = entity.id,
                    tipoIncidente = entity.tipoIncidente,
                    gravedad = entity.gravedad,
                    personasVulnerables = entity.personasVulnerables,
                    descripcion = entity.descripcion,
                    fechaRegistro = entity.fechaRegistro,
                    estado = entity.estado,
                    usuarioId = entity.usuarioId,
                    estadoSincronizacion = entity.estadoSincronizacion,
                    latitud = entity.latitud,
                    longitud = entity.longitud,
                    ubicacionTexto = entity.ubicacionTexto
                )
            }
        }
    }

    override suspend fun obtenerReportePorId(
        reporteId: Int,
        usuarioId: String
    ): Reporte? {
        val entity = reporteDao.obtenerReportePorId(reporteId, usuarioId)

        return entity?.let {
            Reporte(
                id = it.id,
                tipoIncidente = it.tipoIncidente,
                gravedad = it.gravedad,
                personasVulnerables = it.personasVulnerables,
                descripcion = it.descripcion,
                fechaRegistro = it.fechaRegistro,
                estado = it.estado,
                usuarioId = it.usuarioId,
                estadoSincronizacion = it.estadoSincronizacion,
                latitud = it.latitud,
                longitud = it.longitud,
                ubicacionTexto = it.ubicacionTexto
            )
        }
    }

    override suspend fun actualizarReporteBorrador(
        reporteId: Int,
        usuarioId: String,
        tipoIncidente: String,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String
    ): Result<Unit> {
        return try {
            val filasActualizadas = reporteDao.actualizarReporteBorrador(
                reporteId = reporteId,
                usuarioId = usuarioId,
                tipoIncidente = tipoIncidente,
                gravedad = gravedad,
                personasVulnerables = personasVulnerables,
                descripcion = descripcion
            )

            if (filasActualizadas == 1) {
                Result.success(Unit)
            } else {
                Result.failure(
                    Exception("No se pudo actualizar el reporte.")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun eliminarReporteBorrador(
        reporteId: Int,
        usuarioId: String
    ): Result<Unit> {
        return try {
            val filasEliminadas = reporteDao.eliminarReporteBorrador(
                reporteId = reporteId,
                usuarioId = usuarioId
            )

            if (filasEliminadas == 1) {
                Result.success(Unit)
            } else {
                Result.failure(
                    Exception("No se pudo eliminar el reporte.")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun contarReportes(usuarioId: String): Flow<Int> {
        return reporteDao.contarReportesPorUsuario(usuarioId)
    }
}

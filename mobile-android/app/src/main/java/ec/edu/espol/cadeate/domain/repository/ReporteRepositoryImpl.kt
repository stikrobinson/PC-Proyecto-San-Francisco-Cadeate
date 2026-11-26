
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

    // Obtener reportes de una comunidad
    override fun obtenerReportesPorComunidad(
        codigoComuna: String
    ): Flow<List<Reporte>> {
        return reporteDao.obtenerReportesPorComunidad(codigoComuna).map { lista ->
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
                    codigoComuna = entity.codigoComuna,
                    nombreUsuario = entity.nombreUsuario,
                    telefonoUsuario = entity.telefonoUsuario,
                    latitud = entity.latitud,
                    longitud = entity.longitud,
                    ubicacionTexto = entity.ubicacionTexto
                )
            }
        }
    }

    // Obtener todos los reportes
    override fun obtenerTodosLosReportes(): Flow<List<Reporte>> {
        return reporteDao.obtenerTodosLosReportes().map { lista ->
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
                    codigoComuna = entity.codigoComuna,
                    nombreUsuario = entity.nombreUsuario,
                    telefonoUsuario = entity.telefonoUsuario,
                    latitud = entity.latitud,
                    longitud = entity.longitud,
                    ubicacionTexto = entity.ubicacionTexto
                )
            }
        }
    }

    // Registrar un reporte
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
                    codigoComuna = reporte.codigoComuna,
                    nombreUsuario = reporte.nombreUsuario,
                    telefonoUsuario = reporte.telefonoUsuario,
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

    // Obtener reportes de un usuario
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
                    codigoComuna = entity.codigoComuna,
                    nombreUsuario = entity.nombreUsuario,
                    telefonoUsuario = entity.telefonoUsuario,
                    latitud = entity.latitud,
                    longitud = entity.longitud,
                    ubicacionTexto = entity.ubicacionTexto
                )
            }
        }
    }

    // Obtener un reporte por su ID y usuario
    override suspend fun obtenerReportePorId(
        reporteId: Int,
        usuarioId: String
    ): Reporte? {
        val entity = reporteDao.obtenerReportePorId(reporteId, usuarioId)

        return entity?.let { reporteEntity ->
            Reporte(
                id = reporteEntity.id,
                tipoIncidente = reporteEntity.tipoIncidente,
                gravedad = reporteEntity.gravedad,
                personasVulnerables = reporteEntity.personasVulnerables,
                descripcion = reporteEntity.descripcion,
                fechaRegistro = reporteEntity.fechaRegistro,
                estado = reporteEntity.estado,
                usuarioId = reporteEntity.usuarioId,
                estadoSincronizacion = reporteEntity.estadoSincronizacion,
                codigoComuna = reporteEntity.codigoComuna,
                nombreUsuario = reporteEntity.nombreUsuario,
                telefonoUsuario = reporteEntity.telefonoUsuario,
                latitud = reporteEntity.latitud,
                longitud = reporteEntity.longitud,
                ubicacionTexto = reporteEntity.ubicacionTexto
            )
        }
    }

    // Actualizar un reporte en borrador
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

    // Eliminar un reporte en borrador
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

    // Contar reportes de un usuario
    override fun contarReportes(usuarioId: String): Flow<Int> {
        return reporteDao.contarReportesPorUsuario(usuarioId)
    }
}

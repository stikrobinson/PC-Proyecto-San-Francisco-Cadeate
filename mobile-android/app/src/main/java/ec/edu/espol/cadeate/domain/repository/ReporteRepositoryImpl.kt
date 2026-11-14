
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
                    usuarioId = reporte.usuarioId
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
                    usuarioId = entity.usuarioId
                )
            }
        }
    }

    override fun contarReportes(usuarioId: String): Flow<Int> {
        return reporteDao.contarReportesPorUsuario(usuarioId)
    }
}

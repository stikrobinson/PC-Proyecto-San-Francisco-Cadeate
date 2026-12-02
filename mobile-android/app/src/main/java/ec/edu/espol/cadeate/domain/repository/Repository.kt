
package ec.edu.espol.cadeate.domain.repository

import ec.edu.espol.cadeate.domain.model.Reporte
import kotlinx.coroutines.flow.Flow

interface ReporteRepository  {

    fun obtenerReportesPorComunidad(
        codigoComuna: String
    ): Flow<List<Reporte>>

    fun obtenerTodosLosReportes(): Flow<List<Reporte>>

    suspend fun registrarReporte(reporte: Reporte): Result<Unit>

    fun obtenerReportes(usuarioId: String): Flow<List<Reporte>>

    suspend fun obtenerReportePorId(
        reporteId: Int,
        usuarioId: String
    ): Reporte?

    suspend fun actualizarReporteBorrador(
        reporteId: Int,
        usuarioId: String,
        tipoIncidente: String,
        categoriaId: Int,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String,
        fotoLocal: String?
    ): Result<Unit>

    suspend fun eliminarReporteBorrador(
        reporteId: Int,
        usuarioId: String
    ): Result<Unit>

    fun contarReportes(usuarioId: String): Flow<Int>

    suspend fun actualizarEstadoLocal(uuid: String, nuevoEstado: String): Result<Unit>
}

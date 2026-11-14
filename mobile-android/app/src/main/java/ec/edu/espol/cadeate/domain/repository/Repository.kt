
package ec.edu.espol.cadeate.domain.repository

import ec.edu.espol.cadeate.domain.model.Reporte
import kotlinx.coroutines.flow.Flow

interface ReporteRepository {

    suspend fun registrarReporte(reporte: Reporte): Result<Unit>

    fun obtenerReportes(): Flow<List<Reporte>>

    fun contarReportes(): Flow<Int>
}

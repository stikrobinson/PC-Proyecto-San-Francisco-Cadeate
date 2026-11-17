package ec.edu.espol.cadeate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReporteDao {

    @Insert
    suspend fun insertarReporte(reporte: ReporteEntity)

    @Query("""
        SELECT * FROM reportes
        WHERE usuarioId = :usuarioId
        ORDER BY fechaRegistro DESC
    """)
    fun obtenerReportesPorUsuario(usuarioId: String): Flow<List<ReporteEntity>>

    @Query("""
    SELECT * FROM reportes
    WHERE id = :reporteId AND usuarioId = :usuarioId
    LIMIT 1
""")
    suspend fun obtenerReportePorId(
        reporteId: Int,
        usuarioId: String
    ): ReporteEntity?

    @Query("""
        SELECT COUNT(*) FROM reportes
        WHERE usuarioId = :usuarioId
    """)
    fun contarReportesPorUsuario(usuarioId: String): Flow<Int>
}

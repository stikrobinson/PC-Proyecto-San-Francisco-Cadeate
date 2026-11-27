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
    UPDATE reportes
    SET tipoIncidente = :tipoIncidente,
        gravedad = :gravedad,
        personasVulnerables = :personasVulnerables,
        descripcion = :descripcion
    WHERE id = :reporteId
      AND usuarioId = :usuarioId
      AND estadoSincronizacion = 'BORRADOR'
    """)
    suspend fun actualizarReporteBorrador(
        reporteId: Int,
        usuarioId: String,
        tipoIncidente: String,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String
    ): Int


    @Query("""
    DELETE FROM reportes
    WHERE id = :reporteId
      AND usuarioId = :usuarioId
      AND estadoSincronizacion = 'BORRADOR'
""")
    suspend fun eliminarReporteBorrador(
        reporteId: Int,
        usuarioId: String
    ): Int

    @Query("""
        SELECT * FROM reportes
        WHERE usuarioId = :usuarioId
        ORDER BY fechaRegistro DESC
""")
    fun obtenerReportesPorUsuario(usuarioId: String): Flow<List<ReporteEntity>>

    @Query("""
    SELECT * FROM reportes
    WHERE codigoComuna = :codigoComuna
    ORDER BY fechaRegistro DESC
""")
    fun obtenerReportesPorComunidad(
        codigoComuna: String
    ): Flow<List<ReporteEntity>>
    @Query("""
    SELECT * FROM reportes
    ORDER BY fechaRegistro DESC
""")
    fun obtenerTodosLosReportes(): Flow<List<ReporteEntity>>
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

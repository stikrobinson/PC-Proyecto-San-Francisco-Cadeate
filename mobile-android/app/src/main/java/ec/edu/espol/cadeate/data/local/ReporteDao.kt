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
        categoriaId = :categoriaId,
        gravedad = :gravedad,
        personasVulnerables = :personasVulnerables,
        descripcion = :descripcion,
        fotoLocal = COALESCE(:fotoLocal, fotoLocal),
        estadoSincronizacion = 'PENDIENTE_ENVIO',
        problemaEnvio = NULL
    WHERE id = :reporteId
      AND usuarioId = :usuarioId
      AND estadoSincronizacion = 'BORRADOR'
      AND uuid IS NOT NULL AND COALESCE(:fotoLocal, fotoLocal) IS NOT NULL
    """)
    suspend fun actualizarReporteBorrador(
        reporteId: Int,
        usuarioId: String,
        tipoIncidente: String,
        categoriaId: Int,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String,
        fotoLocal: String?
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

    @Query("""
        SELECT * FROM reportes WHERE usuarioId = :usuarioId
            AND estadoSincronizacion = 'PENDIENTE_ENVIO' AND uuid IS NOT NULL
        ORDER BY id
    """)
    suspend fun pendientes(usuarioId: String): List<ReporteEntity>

    @Query("""
        SELECT COUNT(*) FROM reportes WHERE usuarioId = :usuarioId
            AND estadoSincronizacion = 'PENDIENTE_ENVIO'
    """)
    fun observarPendientes(usuarioId: String): Flow<Int>

    @Query("""
        UPDATE reportes SET estadoSincronizacion = 'SINCRONIZADO', estado = :estado,
            fechaRegistro = :fecha, fotoLocal = NULL, problemaEnvio = NULL
        WHERE id = :id AND usuarioId = :usuarioId AND estadoSincronizacion = 'PENDIENTE_ENVIO'
    """)
    suspend fun confirmar(id: Int, usuarioId: String, estado: String, fecha: Long): Int

    @Query("""
        UPDATE reportes SET estado = :nuevoEstado
        WHERE uuid = :uuid AND estado != :nuevoEstado
    """)
    suspend fun actualizarEstadoPorUuid(uuid: String, nuevoEstado: String): Int

    @Query("""
        UPDATE reportes SET estadoSincronizacion = 'BORRADOR', problemaEnvio = :mensaje
        WHERE id = :id AND usuarioId = :usuarioId AND estadoSincronizacion = 'PENDIENTE_ENVIO'
    """)
    suspend fun marcarError(id: Int, usuarioId: String, mensaje: String)
}

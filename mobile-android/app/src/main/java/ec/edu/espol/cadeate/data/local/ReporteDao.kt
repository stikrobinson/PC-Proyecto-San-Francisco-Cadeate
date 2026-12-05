package ec.edu.espol.cadeate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReporteDao {

    @Insert
    suspend fun insertarReporte(reporte: ReporteEntity)

    // ACTUALIZAR REPORTE OFFLINE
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
          AND estadoSincronizacion IN ('BORRADOR', 'PENDIENTE_ENVIO')
          AND uuid IS NOT NULL
          AND COALESCE(:fotoLocal, fotoLocal) IS NOT NULL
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

    // ELIMINAR REPORTE OFFLINE
    @Query("""
        DELETE FROM reportes
        WHERE id = :reporteId
          AND usuarioId = :usuarioId
          AND estadoSincronizacion IN ('BORRADOR', 'PENDIENTE_ENVIO')
    """)
    suspend fun eliminarReporteBorrador(
        reporteId: Int,
        usuarioId: String
    ): Int

    // OBTENER REPORTES DEL USUARIO
    @Query("""
        SELECT * FROM reportes
        WHERE usuarioId = :usuarioId
        ORDER BY fechaRegistro DESC
    """)
    fun obtenerReportesPorUsuario(
        usuarioId: String
    ): Flow<List<ReporteEntity>>

    // OBTENER REPORTES DE LA COMUNIDAD
    @Query("""
        SELECT * FROM reportes
        WHERE codigoComuna = :codigoComuna
        ORDER BY fechaRegistro DESC
    """)
    fun obtenerReportesPorComunidad(
        codigoComuna: String
    ): Flow<List<ReporteEntity>>

    // OBTENER TODOS LOS REPORTES
    @Query("""
        SELECT * FROM reportes
        ORDER BY fechaRegistro DESC
    """)
    fun obtenerTodosLosReportes(): Flow<List<ReporteEntity>>

    // OBTENER REPORTE POR ID
    @Query("""
        SELECT * FROM reportes
        WHERE id = :reporteId AND usuarioId = :usuarioId
        LIMIT 1
    """)
    suspend fun obtenerReportePorId(
        reporteId: Int,
        usuarioId: String
    ): ReporteEntity?

    // CONTAR REPORTES DEL USUARIO
    @Query("""
        SELECT COUNT(*) FROM reportes
        WHERE usuarioId = :usuarioId
    """)
    fun contarReportesPorUsuario(
        usuarioId: String
    ): Flow<Int>

    // OBTENER REPORTES PENDIENTES
    @Query("""
        SELECT * FROM reportes
        WHERE usuarioId = :usuarioId
          AND estadoSincronizacion = 'PENDIENTE_ENVIO'
          AND uuid IS NOT NULL
        ORDER BY id
    """)
    suspend fun pendientes(usuarioId: String): List<ReporteEntity>

    // MARCAR REPORTE COMO ENVIANDO
    @Query("""
        UPDATE reportes
        SET estadoSincronizacion = 'ENVIANDO'
        WHERE id = :id
          AND usuarioId = :usuarioId
          AND estadoSincronizacion = 'PENDIENTE_ENVIO'
    """)
    suspend fun marcarEnviando(
        id: Int,
        usuarioId: String
    ): Int

    // DEVOLVER REPORTE A PENDIENTE
    @Query("""
        UPDATE reportes
        SET estadoSincronizacion = 'PENDIENTE_ENVIO'
        WHERE id = :id
          AND usuarioId = :usuarioId
          AND estadoSincronizacion = 'ENVIANDO'
    """)
    suspend fun devolverPendiente(
        id: Int,
        usuarioId: String
    ): Int

    // CONTAR REPORTES PENDIENTES
    @Query("""
        SELECT COUNT(*) FROM reportes
        WHERE usuarioId = :usuarioId
          AND estadoSincronizacion IN ('PENDIENTE_ENVIO', 'ENVIANDO')
    """)
    fun observarPendientes(usuarioId: String): Flow<Int>

    // CONFIRMAR SINCRONIZACIÓN
    @Query("""
        UPDATE reportes
        SET estadoSincronizacion = 'SINCRONIZADO',
            estado = :estado,
            fechaRegistro = :fecha,
            fotoLocal = NULL,
            problemaEnvio = NULL
        WHERE id = :id
          AND usuarioId = :usuarioId
          AND estadoSincronizacion IN ('PENDIENTE_ENVIO', 'ENVIANDO')
    """)
    suspend fun confirmar(
        id: Int,
        usuarioId: String,
        estado: String,
        fecha: Long
    ): Int

    // ACTUALIZAR ESTADO DEL INCIDENTE
    @Query("""
        UPDATE reportes
        SET estado = :nuevoEstado
        WHERE uuid = :uuid AND estado != :nuevoEstado
    """)
    suspend fun actualizarEstadoPorUuid(
        uuid: String,
        nuevoEstado: String
    ): Int

    // REGISTRAR ERROR DE ENVÍO
    @Query("""
        UPDATE reportes
        SET estadoSincronizacion = 'BORRADOR',
            problemaEnvio = :mensaje
        WHERE id = :id
          AND usuarioId = :usuarioId
          AND estadoSincronizacion IN ('PENDIENTE_ENVIO', 'ENVIANDO')
    """)
    suspend fun marcarError(
        id: Int,
        usuarioId: String,
        mensaje: String
    )
}


package ec.edu.espol.cadeate.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reportes")
data class ReporteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val tipoIncidente: String,
    val gravedad: String,
    val personasVulnerables: Boolean,
    val descripcion: String,
    val fechaRegistro: Long,
    val estado: String = "Pendiente",
    @ColumnInfo(defaultValue = "''")
    val usuarioId: String,
    @ColumnInfo(defaultValue = "'BORRADOR'")
    val estadoSincronizacion: String = "BORRADOR",
    @ColumnInfo(defaultValue = "''")
    val codigoComuna: String = "",
    @ColumnInfo(defaultValue = "''")
    val nombreUsuario: String = "",
    @ColumnInfo(defaultValue = "''")
    val telefonoUsuario: String = "",
    @ColumnInfo(defaultValue = "0.0")
    val latitud: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val longitud: Double = 0.0,
    @ColumnInfo(defaultValue = "''")
    val ubicacionTexto: String = "",
    val uuid: String? = null,
    val categoriaId: Int? = null,
    val fotoLocal: String? = null,
    val problemaEnvio: String? = null,
)

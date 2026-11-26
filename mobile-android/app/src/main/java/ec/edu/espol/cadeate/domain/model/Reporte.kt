package ec.edu.espol.cadeate.domain.model

data class Reporte(
    val id: Int = 0,
    val tipoIncidente: String,
    val gravedad: String,
    val personasVulnerables: Boolean,
    val descripcion: String,
    val fechaRegistro: Long,
    val estado: String = "Pendiente",
    val usuarioId: String,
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
    val ubicacionTexto: String = ""
)

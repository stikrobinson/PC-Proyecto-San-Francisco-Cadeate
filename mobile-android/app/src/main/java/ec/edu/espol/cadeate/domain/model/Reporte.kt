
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

    // Datos del reportante
    val codigoComuna: String = "",
    val nombreUsuario: String = "",
    val telefonoUsuario: String = "",

    // Datos de ubicación
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val ubicacionTexto: String = "",
    val uuid: String? = null,
    val categoriaId: Int? = null,
    val fotoLocal: String? = null,
    val problemaEnvio: String? = null,
    val tieneFoto: Boolean = false,

    val prioridad: String = "Media"
)

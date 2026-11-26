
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
    val codigoComuna: String = "",
    val nombreUsuario: String = "",
    val telefonoUsuario: String = ""

)

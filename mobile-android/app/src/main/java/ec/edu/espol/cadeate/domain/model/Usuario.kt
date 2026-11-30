package ec.edu.espol.cadeate.domain.model

data class Usuario(
    val id: String,
    val nombre: String,
    val telefono: String,
    val codigoComuna: String,
    val rol: Rol,
    val activo: Boolean = true,
    val token: String? = null
)

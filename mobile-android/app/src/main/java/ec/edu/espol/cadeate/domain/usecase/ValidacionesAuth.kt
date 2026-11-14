package ec.edu.espol.cadeate.domain.usecase

internal object ValidacionesAuth {
    private val TELEFONO_EC = Regex("^09\\d{8}$")

    fun telefonoValido(telefono: String) = TELEFONO_EC.matches(telefono)
    fun nombreValido(nombre: String) = nombre.length >= 3
}

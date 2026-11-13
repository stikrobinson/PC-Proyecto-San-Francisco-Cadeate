package ec.edu.espol.cadeate.domain.model

/** Roles del sistema (RN-05): cada usuario pertenece a un único rol. */
enum class Rol(val etiqueta: String) {
    CIUDADANO("Ciudadano"),
    COMITE("Comité"),
    ADMINISTRADOR("Administrador")
}

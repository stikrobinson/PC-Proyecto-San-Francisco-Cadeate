package ec.edu.espol.cadeate.domain.model

/** Errores de negocio del acceso. La UI los traduce a mensajes (strings.xml). */
enum class ErrorAuth {
    NOMBRE_INVALIDO,
    TELEFONO_INVALIDO,
    CODIGO_VACIO,
    CODIGO_INVALIDO,
    TELEFONO_NO_REGISTRADO,
    TELEFONO_YA_REGISTRADO,
    DESCONOCIDO
}

class AuthException(val error: ErrorAuth) : Exception(error.name)

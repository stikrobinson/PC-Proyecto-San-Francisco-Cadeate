package ec.edu.espol.cadeate.ui.auth

import androidx.annotation.StringRes
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.model.Usuario

sealed interface EstadoAuth {
    data object Inactivo : EstadoAuth
    data object Cargando : EstadoAuth
    data class Exito(val usuario: Usuario) : EstadoAuth
    data class Error(val error: ErrorAuth) : EstadoAuth
    data class ErrorPersonalizado(val mensaje: String) : EstadoAuth
}

@StringRes
fun ErrorAuth.mensajeRes(): Int = when (this) {
    ErrorAuth.NOMBRE_INVALIDO -> R.string.error_nombre
    ErrorAuth.TELEFONO_INVALIDO -> R.string.error_telefono
    ErrorAuth.CODIGO_VACIO -> R.string.error_codigo_vacio
    ErrorAuth.CODIGO_INVALIDO -> R.string.error_codigo_invalido
    ErrorAuth.TELEFONO_NO_REGISTRADO -> R.string.error_telefono_no_registrado
    ErrorAuth.TELEFONO_YA_REGISTRADO -> R.string.error_telefono_ya_registrado
    ErrorAuth.DESCONOCIDO -> R.string.error_desconocido
}

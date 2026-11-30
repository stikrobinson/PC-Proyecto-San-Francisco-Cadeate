package ec.edu.espol.cadeate.domain.usecase

import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.model.Usuario
import ec.edu.espol.cadeate.domain.repository.AuthRepository

class IniciarSesionUseCase(private val repositorio: AuthRepository) {

    suspend operator fun invoke(
        telefono: String, codigoComuna: String, password: String = ""
    ): Result<Usuario> {
        val tel = telefono.trim()
        val codigo = codigoComuna.trim()
        if (!ValidacionesAuth.telefonoValido(tel)) {
            return Result.failure(AuthException(ErrorAuth.TELEFONO_INVALIDO))
        }
        if (codigo.isEmpty()) {
            return Result.failure(AuthException(ErrorAuth.CODIGO_VACIO))
        }
        return repositorio.iniciarSesion(tel, codigo, password)
    }
}

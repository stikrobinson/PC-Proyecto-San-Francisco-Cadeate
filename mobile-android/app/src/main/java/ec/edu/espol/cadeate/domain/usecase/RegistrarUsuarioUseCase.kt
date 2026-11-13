package ec.edu.espol.cadeate.domain.usecase

import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.model.Usuario
import ec.edu.espol.cadeate.domain.repository.AuthRepository

/** RN-01, RN-02, RN-04: nombre, teléfono y código de comuna son obligatorios. */
class RegistrarUsuarioUseCase(private val repositorio: AuthRepository) {

    suspend operator fun invoke(
        nombre: String,
        telefono: String,
        codigoComuna: String
    ): Result<Usuario> {
        val nom = nombre.trim()
        val tel = telefono.trim()
        val codigo = codigoComuna.trim()
        if (!ValidacionesAuth.nombreValido(nom)) {
            return Result.failure(AuthException(ErrorAuth.NOMBRE_INVALIDO))
        }
        if (!ValidacionesAuth.telefonoValido(tel)) {
            return Result.failure(AuthException(ErrorAuth.TELEFONO_INVALIDO))
        }
        if (codigo.isEmpty()) {
            return Result.failure(AuthException(ErrorAuth.CODIGO_VACIO))
        }
        return repositorio.registrar(nom, tel, codigo)
    }
}


package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario
import ec.edu.espol.cadeate.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Repositorio temporal.
 * Los usuarios se mantienen en memoria hasta integrar el backend.
 */
class AuthRepositoryFake : AuthRepository {

    override suspend fun iniciarSesion(
        telefono: String,
        codigoComuna: String
    ): Result<Usuario> {
        delay(SIMULACION_MS)

        if (!codigoValido(codigoComuna)) {
            return Result.failure(AuthException(ErrorAuth.CODIGO_INVALIDO))
        }

        val usuario = usuarios[telefono]
            ?: return Result.failure(
                AuthException(ErrorAuth.TELEFONO_NO_REGISTRADO)
            )

        if (!usuario.activo) {
            return Result.failure(
                IllegalStateException("Esta cuenta se encuentra desactivada.")
            )
        }

        return Result.success(usuario)
    }

    override suspend fun registrar(
        nombre: String,
        telefono: String,
        codigoComuna: String
    ): Result<Usuario> {
        delay(SIMULACION_MS)

        if (!codigoValido(codigoComuna)) {
            return Result.failure(AuthException(ErrorAuth.CODIGO_INVALIDO))
        }

        if (usuarios.containsKey(telefono)) {
            return Result.failure(
                AuthException(ErrorAuth.TELEFONO_YA_REGISTRADO)
            )
        }

        val nuevo = Usuario(
            id = UUID.randomUUID().toString(),
            nombre = nombre,
            telefono = telefono,
            codigoComuna = CODIGO_COMUNA,
            rol = Rol.CIUDADANO
        )

        usuarios[telefono] = nuevo
        return Result.success(nuevo)
    }

    fun obtenerUsuarios(): List<Usuario> {
        return usuarios.values.sortedBy { it.nombre }
    }

    @Synchronized
    fun actualizarRol(usuarioId: String, nuevoRol: Rol): Boolean {
        val entrada = usuarios.entries.firstOrNull {
            it.value.id == usuarioId
        } ?: return false

        val usuario = entrada.value

        // No permitir quitar el rol al último administrador.
        if (
            usuario.rol == Rol.ADMINISTRADOR &&
            nuevoRol != Rol.ADMINISTRADOR &&
            usuarios.values.count {
                it.rol == Rol.ADMINISTRADOR && it.activo
            } <= 1
        ) {
            return false
        }

        usuarios[entrada.key] = usuario.copy(rol = nuevoRol)
        return true
    }

    @Synchronized
    fun cambiarEstado(usuarioId: String, activo: Boolean): Boolean {
        val entrada = usuarios.entries.firstOrNull {
            it.value.id == usuarioId
        } ?: return false

        val usuario = entrada.value

        // No permitir desactivar al último administrador activo.
        if (
            usuario.rol == Rol.ADMINISTRADOR &&
            usuario.activo &&
            !activo &&
            usuarios.values.count {
                it.rol == Rol.ADMINISTRADOR && it.activo
            } <= 1
        ) {
            return false
        }

        usuarios[entrada.key] = usuario.copy(activo = activo)
        return true
    }

    @Synchronized
    fun eliminarUsuario(usuarioId: String): Boolean {
        val entrada = usuarios.entries.firstOrNull {
            it.value.id == usuarioId
        } ?: return false

        val usuario = entrada.value

        // No permitir eliminar al último administrador activo.
        if (
            usuario.rol == Rol.ADMINISTRADOR &&
            usuario.activo &&
            usuarios.values.count {
                it.rol == Rol.ADMINISTRADOR && it.activo
            } <= 1
        ) {
            return false
        }

        usuarios.remove(entrada.key)
        return true
    }

    private fun codigoValido(codigo: String) =
        codigo.equals(CODIGO_COMUNA, ignoreCase = true)

    private companion object {
        const val CODIGO_COMUNA = "CAD-2026"
        const val SIMULACION_MS = 400L

        val usuarios = ConcurrentHashMap<String, Usuario>().apply {
            put(
                "0987654321",
                Usuario("u-1", "Diego", "0987654321", CODIGO_COMUNA, Rol.CIUDADANO)
            )
            put(
                "0987654322",
                Usuario("u-2", "Lucía", "0987654322", CODIGO_COMUNA, Rol.COMITE)
            )
            put(
                "0987654323",
                Usuario("u-3", "Carlos", "0987654323", CODIGO_COMUNA, Rol.ADMINISTRADOR)
            )
        }
    }
}

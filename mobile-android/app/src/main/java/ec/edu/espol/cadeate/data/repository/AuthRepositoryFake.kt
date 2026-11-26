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
 * Implementación TEMPORAL sin autenticación real: los usuarios viven en memoria.
 * Se reemplaza por una implementación que use data/remote cuando exista la API.
 *
 * Usuarios de prueba (código de comuna: CAD-2026):
 *  - 0987654321 -> Diego  (Ciudadano)
 *  - 0987654322 -> Lucía  (Comité)
 *  - 0987654323 -> Carlos (Administrador)
 */
class AuthRepositoryFake : AuthRepository {

    override suspend fun iniciarSesion(telefono: String, codigoComuna: String): Result<Usuario> {
        delay(SIMULACION_MS)
        if (!codigoValido(codigoComuna)) {
            return Result.failure(AuthException(ErrorAuth.CODIGO_INVALIDO))
        }
        val usuario = usuarios[telefono]
            ?: return Result.failure(AuthException(ErrorAuth.TELEFONO_NO_REGISTRADO))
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
            return Result.failure(AuthException(ErrorAuth.TELEFONO_YA_REGISTRADO))
        }
        // RN-01: todo registro nuevo es Ciudadano; el rol lo cambia un Administrador.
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

    private fun codigoValido(codigo: String) = codigo.equals(CODIGO_COMUNA, ignoreCase = true)

    private companion object {
        const val CODIGO_COMUNA = "CAD-2026"
        const val SIMULACION_MS = 400L

        val usuarios = ConcurrentHashMap<String, Usuario>().apply {
            put("0987654321", Usuario("u-1", "Diego", "0987654321", CODIGO_COMUNA, Rol.CIUDADANO))
            put("0987654322", Usuario("u-2", "Lucía", "0987654322", CODIGO_COMUNA, Rol.COMITE))
            put("0987654323", Usuario("u-3", "Carlos", "0987654323", CODIGO_COMUNA, Rol.ADMINISTRADOR))
        }
    }
}

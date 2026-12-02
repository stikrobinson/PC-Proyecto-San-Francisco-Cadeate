package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.data.remote.ApiException
import ec.edu.espol.cadeate.data.remote.CadeateApi
import ec.edu.espol.cadeate.data.remote.resultadoApi
import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario
import ec.edu.espol.cadeate.domain.repository.AuthRepository
import org.json.JSONObject

class AuthRepositoryApi : AuthRepository {
    override suspend fun iniciarSesion(
        telefono: String, codigoComuna: String, password: String
    ): Result<Usuario> = resultadoApi {
        val datos = JSONObject().put("telefono", telefono).put("codigo_comuna", codigoComuna)
        if (password.isNotEmpty()) datos.put("password", password)
        val token = CadeateApi().objeto("auth/login/", "POST", datos).getString("token")
        CadeateApi(token).objeto("auth/perfil/").aUsuario().copy(
            codigoComuna = codigoComuna,
            token = token
        )
    }

    override suspend fun registrar(
        nombre: String, telefono: String, codigoComuna: String
    ): Result<Usuario> = resultadoApi {
        val datos = JSONObject().put("nombre_completo", nombre).put("telefono", telefono)
            .put("codigo_comuna", codigoComuna)
        try {
            CadeateApi().objeto("auth/registro/", "POST", datos)
        } catch (error: ApiException) {
            throw when {
                error.body?.has("codigo_comuna") == true -> AuthException(ErrorAuth.CODIGO_INVALIDO)
                error.body?.has("telefono") == true -> AuthException(ErrorAuth.TELEFONO_YA_REGISTRADO)
                error.body?.has("nombre_completo") == true -> AuthException(ErrorAuth.NOMBRE_INVALIDO)
                else -> error
            }
        }
        iniciarSesion(telefono, codigoComuna, "").getOrThrow()
    }
}

internal fun JSONObject.aUsuario() = Usuario(
    id = getInt("id_usuario").toString(),
    nombre = getString("nombre_completo"),
    telefono = getString("telefono"),
    codigoComuna = optString("codigo_comuna", ""),
    rol = Rol.entries.first { it.etiqueta == getString("rol") },
    activo = optBoolean("activo", true)
)

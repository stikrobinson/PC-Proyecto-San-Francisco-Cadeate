package ec.edu.espol.cadeate.data.repository

import ec.edu.espol.cadeate.data.remote.CadeateApi
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario
import org.json.JSONObject

class UsuariosRepository(private val api: CadeateApi) {
    suspend fun obtenerUsuarios(): List<Usuario> = api.paginados("usuarios/").map { it.aUsuario() }

    suspend fun actualizarRol(id: String, rol: Rol, password: String?): Usuario {
        val datos = JSONObject().put("rol", rol.etiqueta)
        password?.let { datos.put("password", it) }
        return actualizar(id, datos)
    }

    suspend fun cambiarEstado(id: String, activo: Boolean): Usuario =
        actualizar(id, JSONObject().put("activo", activo))

    private suspend fun actualizar(id: String, datos: JSONObject): Usuario =
        api.objeto("usuarios/$id/", "PATCH", datos).aUsuario()
}

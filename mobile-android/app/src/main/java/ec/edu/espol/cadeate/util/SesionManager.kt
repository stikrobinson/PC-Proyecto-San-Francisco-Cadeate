package ec.edu.espol.cadeate.util

import android.content.Context
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario

/** Conserva el token y el perfil de la sesión en el espacio privado de la app. */
class SesionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun guardar(usuario: Usuario) {
        prefs.edit()
            .putString(K_ID, usuario.id)
            .putString(K_NOMBRE, usuario.nombre)
            .putString(K_TELEFONO, usuario.telefono)
            .putString(K_CODIGO, usuario.codigoComuna)
            .putString(K_TOKEN, requireNotNull(usuario.token))
            .putString(K_ROL, usuario.rol.name)
            .apply()
    }

    fun obtener(): Usuario? {
        val token = prefs.getString(K_TOKEN, null) ?: return null
        val id = prefs.getString(K_ID, null) ?: return null
        val rol = runCatching { Rol.valueOf(prefs.getString(K_ROL, "").orEmpty()) }
            .getOrNull() ?: return null
        return Usuario(
            id = id,
            nombre = prefs.getString(K_NOMBRE, "").orEmpty(),
            telefono = prefs.getString(K_TELEFONO, "").orEmpty(),
            codigoComuna = prefs.getString(K_CODIGO, "").orEmpty(),
            rol = rol,
            token = token
        )
    }

    fun cerrar() = prefs.edit().clear().apply()

    private companion object {
        const val ARCHIVO = "sesion"
        const val K_ID = "id"
        const val K_NOMBRE = "nombre"
        const val K_TELEFONO = "telefono"
        const val K_CODIGO = "codigo_comuna"
        const val K_ROL = "rol"
        const val K_TOKEN = "token"
    }
}

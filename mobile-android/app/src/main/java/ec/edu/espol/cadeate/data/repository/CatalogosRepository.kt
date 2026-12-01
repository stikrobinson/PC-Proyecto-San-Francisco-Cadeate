package ec.edu.espol.cadeate.data.repository

import android.content.Context
import ec.edu.espol.cadeate.BuildConfig
import ec.edu.espol.cadeate.data.remote.ApiException
import ec.edu.espol.cadeate.data.remote.CadeateApi
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class Categoria(val id: Int, val nombre: String, val activa: Boolean)

data class Publicacion(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val emoji: String,
    val activa: Boolean
)

class CatalogosRepository(private val api: CadeateApi) {
    suspend fun categorias(administrar: Boolean = false): List<Categoria> =
        api.lista(if (administrar) CATEGORIAS_ADMIN else "categorias/").map { it.aCategoria() }

    suspend fun guardarCategoria(nombre: String, id: Int? = null): Categoria =
        if (id == null) {
            api.objeto(CATEGORIAS_ADMIN, "POST", JSONObject().put("nombre", nombre)).aCategoria()
        } else {
            api.objeto("$CATEGORIAS_ADMIN$id/", "PATCH", JSONObject().put("nombre", nombre)).aCategoria()
        }

    suspend fun activarCategoria(id: Int, activa: Boolean): Categoria =
        api.objeto("$CATEGORIAS_ADMIN$id/", "PATCH", JSONObject().put("activa", activa)).aCategoria()

    suspend fun eliminarCategoria(id: Int) = api.eliminar("$CATEGORIAS_ADMIN$id/")

    suspend fun publicaciones(administrar: Boolean = false): List<Publicacion> =
        api.lista(if (administrar) CONTENIDO_ADMIN else "contenido-preventivo/")
            .map { it.aPublicacion() }

    suspend fun guardarPublicacion(
        titulo: String, contenido: String, emoji: String, id: Int? = null
    ): Publicacion {
        val datos = JSONObject().put("titulo", titulo).put("contenido", contenido).put("emoji", emoji)
        return if (id == null) {
            api.objeto(CONTENIDO_ADMIN, "POST", datos).aPublicacion()
        } else {
            api.objeto("$CONTENIDO_ADMIN$id/", "PATCH", datos).aPublicacion()
        }
    }

    suspend fun activarPublicacion(id: Int, activa: Boolean): Publicacion =
        api.objeto("$CONTENIDO_ADMIN$id/", "PATCH", JSONObject().put("activa", activa)).aPublicacion()

    suspend fun eliminarPublicacion(id: Int) = api.eliminar("$CONTENIDO_ADMIN$id/")

    private fun JSONObject.aCategoria() = Categoria(
        getInt("id_categoria"), getString("nombre"), optBoolean("activa", true)
    )

    private fun JSONObject.aPublicacion() = Publicacion(
        getInt("id_contenido"), getString("titulo"), getString("contenido"),
        optString("emoji").ifBlank { "📘" }, optBoolean("activa", true)
    )

    private companion object {
        const val CATEGORIAS_ADMIN = "admin/categorias/"
        const val CONTENIDO_ADMIN = "admin/contenido-preventivo/"
    }
}

class CacheCategorias(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("catalogo", Context.MODE_PRIVATE)
    private val clave = BuildConfig.API_BASE_URL

    fun leer(): List<Categoria> {
        val datos = JSONArray(prefs.getString(clave, "[]") ?: "[]")
        return List(datos.length()) { indice ->
            val categoria = datos.getJSONObject(indice)
            Categoria(categoria.getInt("id"), categoria.getString("nombre"), true)
        }
    }

    fun guardar(categorias: List<Categoria>) {
        val datos = JSONArray()
        categorias.forEach { datos.put(JSONObject().put("id", it.id).put("nombre", it.nombre)) }
        prefs.edit().putString(clave, datos.toString()).apply()
    }

    suspend fun actualizar(repositorio: CatalogosRepository): List<Categoria> = try {
        repositorio.categorias().also(::guardar)
    } catch (error: IOException) {
        if (error is ApiException && error.status in 400..499) throw error
        leer().ifEmpty { throw error }
    }
}

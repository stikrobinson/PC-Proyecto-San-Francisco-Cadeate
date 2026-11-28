
package ec.edu.espol.cadeate.ui.main

object CategoriasTemporales {

    // Lista de categorías registradas.
    val categorias = mutableListOf(
        "Inundación",
        "Deslizamiento",
        "Incendio",
        "Accidente",
        "Vía bloqueada"
    )

    // Guarda los nombres de las categorías desactivadas.
    private val categoriasDesactivadas = mutableSetOf<String>()

    fun agregar(nombre: String): Boolean {
        val categoria = nombre.trim()

        if (categoria.isBlank()) return false

        val existe = categorias.any {
            it.equals(categoria, ignoreCase = true)
        }

        if (existe) return false

        categorias.add(categoria)
        return true
    }

    fun estaActiva(nombre: String): Boolean {
        return categoriasDesactivadas.none {
            it.equals(nombre, ignoreCase = true)
        }
    }

    fun obtenerActivas(): List<String> {
        return categorias.filter { estaActiva(it) }
    }

    // Devuelve true si la categoría quedó activa.
    fun cambiarEstado(nombre: String): Boolean {
        val categoria = categorias.firstOrNull {
            it.equals(nombre, ignoreCase = true)
        } ?: return false

        return if (estaActiva(categoria)) {
            categoriasDesactivadas.add(categoria)
            false
        } else {
            categoriasDesactivadas.remove(categoria)
            true
        }
    }

    // Permite editar el nombre sin generar duplicados.
    fun renombrar(actual: String, nuevo: String): Boolean {
        val nombreNuevo = nuevo.trim()

        if (nombreNuevo.isBlank()) return false

        val indice = categorias.indexOfFirst {
            it.equals(actual, ignoreCase = true)
        }

        if (indice == -1) return false

        val duplicada = categorias.indices.any { otroIndice ->
            otroIndice != indice &&
                    categorias[otroIndice].equals(nombreNuevo, ignoreCase = true)
        }

        if (duplicada) return false

        val estabaDesactivada = !estaActiva(actual)

        categorias[indice] = nombreNuevo

        categoriasDesactivadas.removeAll {
            it.equals(actual, ignoreCase = true)
        }

        if (estabaDesactivada) {
            categoriasDesactivadas.add(nombreNuevo)
        }

        return true
    }

    fun eliminar(nombre: String): Boolean {
        val categoria = categorias.firstOrNull {
            it.equals(nombre, ignoreCase = true)
        } ?: return false

        categoriasDesactivadas.removeAll {
            it.equals(categoria, ignoreCase = true)
        }

        return categorias.remove(categoria)
    }

    private inline fun <T> Iterable<T>.anyIndexed(
        predicate: (Int, T) -> Boolean
    ): Boolean {
        forEachIndexed { index, item ->
            if (predicate(index, item)) return true
        }
        return false
    }
}

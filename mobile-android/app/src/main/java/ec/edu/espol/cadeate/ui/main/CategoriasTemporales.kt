package ec.edu.espol.cadeate.ui.main

object CategoriasTemporales {

    val categorias = mutableListOf(
        "Inundación",
        "Deslizamiento",
        "Incendio",
        "Accidente",
        "Vía bloqueada"
    )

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
}

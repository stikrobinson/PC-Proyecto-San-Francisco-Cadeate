package ec.edu.espol.cadeate.ui.main

data class PublicacionTemporal(
    val id: Int,
    var titulo: String,
    var descripcion: String,
    var emoji: String,
    var activa: Boolean = true
)

object ContenidoTemporales {

    private var siguienteId = 5

    val publicaciones = mutableListOf(
        PublicacionTemporal(
            1,
            "Prevención ante inundaciones",
            "Recomendaciones para actuar antes, durante y después de una inundación.",
            "🌧️"
        ),
        PublicacionTemporal(
            2,
            "Prevención de deslizamientos",
            "Medidas de precaución ante movimientos de tierra y lluvias intensas.",
            "⛰️"
        ),
        PublicacionTemporal(
            3,
            "Seguridad ante incendios",
            "Consejos para prevenir incendios y actuar ante una emergencia.",
            "🔥"
        ),
        PublicacionTemporal(
            4,
            "Preparación ante emergencias",
            "Elementos básicos que debe contener una mochila de emergencia.",
            "🎒"
        )
    )

    fun agregar(
        titulo: String,
        descripcion: String,
        emoji: String
    ): Boolean {

        if (titulo.isBlank() || descripcion.isBlank()) return false

        if (publicaciones.any {
                it.titulo.equals(titulo.trim(), ignoreCase = true)
            }) return false

        publicaciones.add(
            PublicacionTemporal(
                siguienteId++,
                titulo.trim(),
                descripcion.trim(),
                emoji
            )
        )

        return true
    }

    fun editar(
        id: Int,
        titulo: String,
        descripcion: String,
        emoji: String
    ): Boolean {

        if (titulo.isBlank() || descripcion.isBlank()) return false

        if (publicaciones.any {
                it.id != id &&
                        it.titulo.equals(titulo.trim(), ignoreCase = true)
            }) return false

        val publicacion = publicaciones.find { it.id == id }
            ?: return false

        publicacion.titulo = titulo.trim()
        publicacion.descripcion = descripcion.trim()
        publicacion.emoji = emoji

        return true
    }

    fun cambiarEstado(id: Int) {
        publicaciones.find { it.id == id }?.let {
            it.activa = !it.activa
        }
    }

    fun eliminar(id: Int) {
        publicaciones.removeAll { it.id == id }
    }
}

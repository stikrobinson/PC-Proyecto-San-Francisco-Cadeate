package ec.edu.espol.cadeate.ui.main

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.domain.model.Rol

/** A dónde lleva una tarjeta de la pantalla principal. */
sealed interface Destino {
    /** Cambia a una pestaña de la barra inferior. */
    data class Tab(@IdRes val itemId: Int) : Destino

    /** Abre una sub-pantalla con botón "atrás" (fuera de la barra inferior). */
    data class Pantalla(@StringRes val titulo: Int) : Destino
}

data class AccionHome(
    @DrawableRes val icono: Int,
    @StringRes val titulo: Int,
    @StringRes val descripcion: Int,
    @ColorRes val colorFondo: Int,
    @ColorRes val colorIcono: Int,
    val destino: Destino
)

data class BannerHome(@StringRes val texto: Int, val cantidad: Int)

data class HomeConfig(
    @StringRes val subtitulo: Int,
    val banner: BannerHome?,
    val acciones: List<AccionHome>
)

/** Contenido de la pantalla principal según el rol (RN-05, RN-06). */
fun Rol.configHome(): HomeConfig = when (this) {

    Rol.CIUDADANO -> HomeConfig(
        subtitulo = R.string.home_subtitulo_ciudadano,
        // TODO: cantidad real = incidentes locales en estado "pendiente" (Room).
        banner = BannerHome(R.string.banner_pendiente_sincronizar, 1),
        acciones = listOf(
            AccionHome(
                R.drawable.ic_warning, R.string.accion_registrar, R.string.accion_registrar_desc,
                R.color.rojo_claro, R.color.rojo, Destino.Tab(R.id.nav_reportar)
            ),
            AccionHome(
                R.drawable.ic_description, R.string.accion_mis_reportes, R.string.accion_mis_reportes_desc,
                R.color.azul_claro, R.color.azul_primario, Destino.Tab(R.id.nav_reportes)
            ),
            AccionHome(
                R.drawable.ic_map, R.string.accion_mapa, R.string.accion_mapa_desc,
                R.color.verde_claro, R.color.verde, Destino.Tab(R.id.nav_mapa)
            ),
            AccionHome(
                R.drawable.ic_book, R.string.accion_info_preventiva, R.string.accion_info_preventiva_desc,
                R.color.naranja_claro, R.color.naranja, Destino.Pantalla(R.string.accion_info_preventiva)
            )
        )
    )

    Rol.COMITE -> HomeConfig(
        subtitulo = R.string.home_subtitulo_comite,
        // TODO: cantidad real = incidentes pendientes de validar (API).
        banner = BannerHome(R.string.banner_por_validar, 3),
        acciones = listOf(
            AccionHome(
                R.drawable.ic_check_circle, R.string.accion_validar, R.string.accion_validar_desc,
                R.color.azul_claro, R.color.azul_primario, Destino.Tab(R.id.nav_pendientes)
            ),
            AccionHome(
                R.drawable.ic_map, R.string.accion_mapa, R.string.accion_mapa_desc,
                R.color.verde_claro, R.color.verde, Destino.Tab(R.id.nav_mapa)
            ),
            // RN-07: todo usuario registrado puede reportar incidentes.
            AccionHome(
                R.drawable.ic_warning, R.string.accion_registrar, R.string.accion_registrar_desc,
                R.color.rojo_claro, R.color.rojo, Destino.Pantalla(R.string.accion_registrar)
            ),
            // RN-24: todos los usuarios pueden consultar información preventiva.
            AccionHome(
                R.drawable.ic_book, R.string.accion_info_preventiva, R.string.accion_info_preventiva_desc,
                R.color.naranja_claro, R.color.naranja, Destino.Pantalla(R.string.accion_info_preventiva)
            )
        )
    )


    Rol.ADMINISTRADOR -> HomeConfig(
        subtitulo = R.string.home_subtitulo_admin,
        banner = null,
        acciones = listOf(
            AccionHome(
                R.drawable.ic_group,
                R.string.accion_usuarios,
                R.string.accion_usuarios_desc,
                R.color.azul_claro,
                R.color.azul_primario,
                Destino.Tab(R.id.nav_usuarios)
            ),
            AccionHome(
                R.drawable.ic_warning,
                R.string.accion_categorias,
                R.string.accion_categorias_desc,
                R.color.naranja_claro,
                R.color.naranja,
                Destino.Tab(R.id.nav_categorias)
            ),
            AccionHome(
                R.drawable.ic_book,
                R.string.accion_contenido,
                R.string.accion_contenido_desc,
                R.color.verde_claro,
                R.color.verde,
                Destino.Tab(R.id.nav_contenido)
            )
        )
    )

}

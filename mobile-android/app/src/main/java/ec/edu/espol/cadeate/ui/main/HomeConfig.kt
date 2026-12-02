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

data class HomeConfig(
    @StringRes val subtitulo: Int,
    val acciones: List<AccionHome>
)

/** Contenido de la pantalla principal según el rol (RN-05, RN-06). */
fun Rol.configHome(): HomeConfig = when (this) {

    Rol.CIUDADANO -> HomeConfig(
        subtitulo = R.string.home_subtitulo_ciudadano,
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
        acciones = listOf(

            // 1. Registrar incidente
            AccionHome(
                R.drawable.ic_warning,
                R.string.accion_registrar,
                R.string.accion_registrar_desc,
                R.color.rojo_claro,
                R.color.rojo,
                Destino.Tab(R.id.nav_reportar)
            ),

            // 2. Validar incidentes
            AccionHome(
                R.drawable.ic_check_circle,
                R.string.accion_validar,
                R.string.accion_validar_desc,
                R.color.azul_claro,
                R.color.azul_primario,
                Destino.Tab(R.id.nav_pendientes)
            ),

            // 3. Mapa
            AccionHome(
                R.drawable.ic_map,
                R.string.accion_mapa,
                R.string.accion_mapa_desc,
                R.color.verde_claro,
                R.color.verde,
                Destino.Tab(R.id.nav_mapa)
            ),

            // 4. Información preventiva
            AccionHome(
                R.drawable.ic_book,
                R.string.accion_info_preventiva,
                R.string.accion_info_preventiva_desc,
                R.color.naranja_claro,
                R.color.naranja,
                Destino.Pantalla(R.string.accion_info_preventiva)
            )
        )
    )


    Rol.ADMINISTRADOR -> HomeConfig(
        subtitulo = R.string.home_subtitulo_admin,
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

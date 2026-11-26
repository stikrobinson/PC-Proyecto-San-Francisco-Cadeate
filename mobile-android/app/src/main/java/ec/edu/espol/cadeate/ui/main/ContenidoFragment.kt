
package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R

class ContenidoFragment : Fragment(R.layout.fragment_contenido) {

    private data class Publicacion(
        val titulo: String,
        val descripcion: String,
        val icono: String
    )

    private val publicaciones = listOf(
        Publicacion(
            "Prevención ante inundaciones",
            "Recomendaciones para actuar antes, durante y después de una inundación.",
            "🌧️"
        ),
        Publicacion(
            "Prevención de deslizamientos",
            "Medidas de precaución ante movimientos de tierra y lluvias intensas.",
            "⛰️"
        ),
        Publicacion(
            "Seguridad ante incendios",
            "Consejos para prevenir incendios y actuar ante una emergencia.",
            "🔥"
        ),
        Publicacion(
            "Preparación ante emergencias",
            "Elementos básicos que debe contener una mochila de emergencia.",
            "🎒"
        )
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarContenido)
        val contenedor =
            view.findViewById<LinearLayout>(R.id.contenedorContenido)
        val total = view.findViewById<TextView>(R.id.tvTotalContenido)

        fun mostrarPublicaciones() {
            contenedor.removeAllViews()

            val texto = buscar.text.toString().trim()

            val filtradas = publicaciones.filter {
                it.titulo.contains(texto, ignoreCase = true) ||
                        it.descripcion.contains(texto, ignoreCase = true)
            }

            total.text = "Publicaciones disponibles (${filtradas.size})"

            if (filtradas.isEmpty()) {
                val vacio = TextView(requireContext()).apply {
                    text = "No se encontraron publicaciones."
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                    setPadding(12, 40, 12, 40)
                }

                contenedor.addView(vacio)
                return
            }

            filtradas.forEach { publicacion ->
                val density = resources.displayMetrics.density
                val espacio = (16 * density).toInt()

                val tarjeta = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(espacio, espacio, espacio, espacio)

                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = 28f
                        setStroke(1, Color.rgb(225, 232, 240))
                    }
                }

                val icono = TextView(requireContext()).apply {
                    text = publicacion.icono
                    textSize = 25f
                    gravity = Gravity.CENTER

                    background = GradientDrawable().apply {
                        setColor(Color.rgb(220, 239, 255))
                        shape = GradientDrawable.OVAL
                    }
                }

                val tamano = (52 * density).toInt()

                tarjeta.addView(
                    icono,
                    LinearLayout.LayoutParams(tamano, tamano)
                )

                val datos = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(espacio, 0, 0, 0)
                }

                val titulo = TextView(requireContext()).apply {
                    text = publicacion.titulo
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(22, 39, 62))
                }

                val descripcion = TextView(requireContext()).apply {
                    text = publicacion.descripcion
                    textSize = 14f
                    setTextColor(Color.rgb(91, 110, 132))
                }

                datos.addView(titulo)
                datos.addView(descripcion)

                tarjeta.addView(
                    datos,
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                )

                contenedor.addView(
                    tarjeta,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = (12 * density).toInt()
                    }
                )
            }
        }

        buscar.addTextChangedListener {
            mostrarPublicaciones()
        }

        mostrarPublicaciones()
    }
}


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

class CategoriasFragment : Fragment(R.layout.fragment_categorias) {

    private val categorias = listOf(
        "Inundación",
        "Deslizamiento",
        "Incendio",
        "Accidente",
        "Vía bloqueada",
        "Otro"
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarCategoria)
        val contenedor =
            view.findViewById<LinearLayout>(R.id.contenedorCategorias)
        val total = view.findViewById<TextView>(R.id.tvTotalCategorias)

        fun mostrarCategorias() {
            contenedor.removeAllViews()

            val texto = buscar.text.toString().trim()

            val filtradas = categorias.filter {
                it.contains(texto, ignoreCase = true)
            }

            total.text = "Categorías disponibles (${filtradas.size})"

            if (filtradas.isEmpty()) {
                val vacio = TextView(requireContext()).apply {
                    text = "No se encontraron categorías."
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                    setPadding(12, 40, 12, 40)
                }
                contenedor.addView(vacio)
                return
            }

            filtradas.forEachIndexed { index, categoria ->

                val espacio = (16 * resources.displayMetrics.density).toInt()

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

                val numero = TextView(requireContext()).apply {
                    text = "${index + 1}"
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(0, 91, 153))

                    background = GradientDrawable().apply {
                        setColor(Color.rgb(220, 239, 255))
                        shape = GradientDrawable.OVAL
                    }
                }

                val tamano = (48 * resources.displayMetrics.density).toInt()

                tarjeta.addView(
                    numero,
                    LinearLayout.LayoutParams(tamano, tamano)
                )

                val datos = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(espacio, 0, 0, 0)
                }

                val nombre = TextView(requireContext()).apply {
                    text = categoria
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(22, 39, 62))
                }

                val descripcion = TextView(requireContext()).apply {
                    text = "Tipo de incidente disponible en los reportes"
                    textSize = 13f
                    setTextColor(Color.rgb(91, 110, 132))
                }

                datos.addView(nombre)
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
                        bottomMargin = (12 * resources.displayMetrics.density).toInt()
                    }
                )
            }
        }

        buscar.addTextChangedListener {
            mostrarCategorias()
        }

        mostrarCategorias()
    }
}


package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R

class CategoriasFragment : Fragment(R.layout.fragment_categorias) {

    private fun dp(valor: Int): Int =
        (valor * resources.displayMetrics.density).toInt()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarCategoria)
        val contenedor =
            view.findViewById<LinearLayout>(R.id.contenedorCategorias)
        val total = view.findViewById<TextView>(R.id.tvTotalCategorias)
        val btnAgregar = view.findViewById<Button>(R.id.btnAgregarCategoria)

        // Solo el administrador puede agregar categorías.
        val usuario = (requireActivity() as MainActivity).usuario
        val esAdministrador =
            usuario.rol.toString() == "ADMINISTRADOR"

        btnAgregar.visibility =
            if (esAdministrador) View.VISIBLE else View.GONE

        fun mostrarCategorias() {
            contenedor.removeAllViews()

            val texto = buscar.text.toString().trim()

            val filtradas = CategoriasTemporales.categorias.filter {
                it.contains(texto, ignoreCase = true)
            }

            total.text = "Categorías disponibles (${filtradas.size})"

            if (filtradas.isEmpty()) {
                val vacio = TextView(requireContext()).apply {
                    text = "No se encontraron categorías."
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                    setPadding(12, dp(40), 12, dp(40))
                }
                contenedor.addView(vacio)
                return
            }

            filtradas.forEachIndexed { index, categoria ->

                val tarjeta = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(16), dp(16), dp(16))

                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(18).toFloat()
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

                tarjeta.addView(
                    numero,
                    LinearLayout.LayoutParams(dp(48), dp(48))
                )

                val datos = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), 0, 0, 0)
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
                        bottomMargin = dp(12)
                    }
                )
            }
        }

        fun abrirFormulario() {
            val panel = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(24), dp(8), dp(24), dp(12))
            }

            val indicacion = TextView(requireContext()).apply {
                text = "Escribe el nombre del nuevo tipo de incidente."
                textSize = 15f
                setTextColor(Color.rgb(91, 110, 132))
            }

            val campo = EditText(requireContext()).apply {
                hint = "Ej. Terremoto"
                textSize = 16f
                isSingleLine = true
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setTextColor(Color.rgb(22, 39, 62))
                setHintTextColor(Color.rgb(130, 145, 160))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(245, 248, 252))
                    cornerRadius = dp(14).toFloat()
                    setStroke(1, Color.rgb(210, 222, 235))
                }
            }

            val botones = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            val cancelar = Button(requireContext()).apply {
                text = "Cancelar"
                isAllCaps = false
                textSize = 14f
                setTextColor(Color.rgb(0, 91, 153))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.rgb(0, 91, 153))
                }
            }

            val guardar = Button(requireContext()).apply {
                text = "Agregar categoría"
                isAllCaps = false
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(0, 91, 153))
                    cornerRadius = dp(14).toFloat()
                }
            }

            panel.addView(indicacion)

            panel.addView(
                campo,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(54)
                ).apply {
                    topMargin = dp(16)
                }
            )

            botones.addView(
                cancelar,
                LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                    marginEnd = dp(6)
                }
            )

            botones.addView(
                guardar,
                LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                    marginStart = dp(6)
                }
            )

            panel.addView(
                botones,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(20)
                }
            )

            val dialogo = AlertDialog.Builder(requireContext())
                .setTitle("Nueva categoría")
                .setView(panel)
                .create()

            cancelar.setOnClickListener {
                dialogo.dismiss()
            }

            guardar.setOnClickListener {
                val nombre = campo.text.toString().trim()

                if (nombre.isBlank()) {
                    campo.error = "Escribe un nombre"
                    return@setOnClickListener
                }

                if (CategoriasTemporales.agregar(nombre)) {
                    buscar.setText("")
                    mostrarCategorias()

                    android.widget.Toast.makeText(
                        requireContext(),
                        "Categoría agregada correctamente",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()

                    dialogo.dismiss()
                } else {
                    campo.error = "Esta categoría ya existe"
                }
            }

            dialogo.show()
        }

        btnAgregar.setOnClickListener {
            if (esAdministrador) {
                abrirFormulario()
            }
        }

        buscar.addTextChangedListener {
            mostrarCategorias()
        }

        mostrarCategorias()
    }
}

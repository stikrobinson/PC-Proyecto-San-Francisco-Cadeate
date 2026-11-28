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
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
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

            val activas = filtradas.count {
                CategoriasTemporales.estaActiva(it)
            }

            total.text = "Categorías disponibles ($activas)"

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

                val activa = CategoriasTemporales.estaActiva(categoria)

                val tarjeta = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(16), dp(10), dp(16))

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
                    setPadding(dp(16), 0, dp(8), 0)
                }

                val nombre = TextView(requireContext()).apply {
                    text = categoria
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        if (activa) Color.rgb(22, 39, 62)
                        else Color.GRAY
                    )
                }

                val descripcion = TextView(requireContext()).apply {
                    text = if (activa) {
                        "Tipo de incidente disponible en los reportes"
                    } else {
                        "Categoría desactivada"
                    }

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

                if (esAdministrador) {
                    val opciones = TextView(requireContext()).apply {
                        text = "⋮"
                        textSize = 28f
                        gravity = Gravity.CENTER
                        setTextColor(Color.rgb(91, 110, 132))
                        setPadding(dp(8), 0, dp(8), 0)
                        contentDescription = "Opciones de $categoria"
                    }

                    opciones.setOnClickListener { ancla ->

                        val menu = PopupMenu(requireContext(), ancla)

                        menu.menu.add("Editar")
                        menu.menu.add(
                            if (activa) "Desactivar" else "Activar"
                        )
                        menu.menu.add("Eliminar")

                        menu.setOnMenuItemClickListener { item ->

                            when (item.title.toString()) {

                                "Editar" -> {
                                    abrirFormulario(
                                        categoria,
                                        buscar,
                                        { mostrarCategorias() }
                                    )
                                }

                                "Desactivar", "Activar" -> {
                                    val nuevoEstado =
                                        CategoriasTemporales.cambiarEstado(
                                            categoria
                                        )

                                    mostrarCategorias()

                                    mostrarMensaje(
                                        if (nuevoEstado) {
                                            "Categoría activada"
                                        } else {
                                            "Categoría desactivada"
                                        }
                                    )
                                }

                                "Eliminar" -> {
                                    confirmarEliminacion(
                                        categoria,
                                        { mostrarCategorias() }
                                    )
                                }
                            }

                            true
                        }

                        menu.show()
                    }

                    tarjeta.addView(
                        opciones,
                        LinearLayout.LayoutParams(
                            dp(32),
                            dp(48)
                        )
                    )
                }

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

        fun agregarCategoria() {
            abrirFormulario(
                categoriaActual = null,
                buscar = buscar,
                actualizarLista = { mostrarCategorias() }
            )
        }

        btnAgregar.setOnClickListener {
            if (esAdministrador) {
                agregarCategoria()
            }
        }

        buscar.addTextChangedListener {
            mostrarCategorias()
        }

        mostrarCategorias()
    }

    private fun abrirFormulario(
        categoriaActual: String?,
        buscar: EditText,
        actualizarLista: () -> Unit
    ) {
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

            if (categoriaActual != null) {
                setText(categoriaActual)
                setSelection(text.length)
            }
        }

        val panel = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(8))
        }

        val indicacion = TextView(requireContext()).apply {
            text = if (categoriaActual == null) {
                "Escribe el nombre del nuevo tipo de incidente."
            } else {
                "Modifica el nombre de la categoría."
            }

            textSize = 15f
            setTextColor(Color.rgb(91, 110, 132))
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

        val dialogo = AlertDialog.Builder(requireContext())
            .setTitle(
                if (categoriaActual == null) {
                    "Nueva categoría"
                } else {
                    "Editar categoría"
                }
            )
            .setView(panel)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(
                if (categoriaActual == null) "Agregar categoría"
                else "Guardar cambios",
                null
            )
            .create()

        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(Color.rgb(0, 91, 153))

            dialogo.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(Color.rgb(91, 110, 132))

            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val nuevoNombre = campo.text.toString().trim()

                    if (nuevoNombre.isBlank()) {
                        campo.error = "Escribe un nombre"
                        return@setOnClickListener
                    }

                    val correcto = if (categoriaActual == null) {
                        CategoriasTemporales.agregar(nuevoNombre)
                    } else {
                        CategoriasTemporales.renombrar(
                            categoriaActual,
                            nuevoNombre
                        )
                    }

                    if (!correcto) {
                        campo.error = "El nombre está vacío o ya existe"
                        return@setOnClickListener
                    }

                    buscar.setText("")
                    actualizarLista()

                    mostrarMensaje(
                        if (categoriaActual == null) {
                            "Categoría agregada correctamente"
                        } else {
                            "Categoría actualizada correctamente"
                        }
                    )

                    dialogo.dismiss()
                }
        }

        dialogo.show()
    }

    private fun confirmarEliminacion(
        categoria: String,
        actualizarLista: () -> Unit
    ) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar categoría")
            .setMessage(
                "¿Estás seguro de que deseas eliminar \"$categoria\"? " +
                        "Los reportes registrados anteriormente conservarán " +
                        "el nombre de esta categoría."
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->

                val eliminada =
                    CategoriasTemporales.eliminar(categoria)

                if (eliminada) {
                    actualizarLista()
                    mostrarMensaje("Categoría eliminada")
                } else {
                    mostrarMensaje("No se pudo eliminar la categoría")
                }
            }
            .show()
    }

    private fun mostrarMensaje(mensaje: String) {
        Toast.makeText(
            requireContext(),
            mensaje,
            Toast.LENGTH_SHORT
        ).show()
    }
}


package ec.edu.espol.cadeate.ui.main

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.CatalogosRepository
import ec.edu.espol.cadeate.data.repository.Publicacion
import ec.edu.espol.cadeate.domain.model.Rol

class ContenidoFragment : Fragment(R.layout.fragment_contenido) {

    private fun dp(valor: Int): Int =
        (valor * resources.displayMetrics.density).toInt()

    private val emojis = listOf(
        "🌧️", "⛰️", "🔥", "🚨",
        "🎒", "🌊", "⚡", "🏥",
        "🚑", "🏠", "🛟", "⚠️"
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarContenido)
        val contenedor =
            view.findViewById<LinearLayout>(R.id.contenedorContenido)
        val total = view.findViewById<TextView>(R.id.tvTotalContenido)
        val btnAgregar =
            view.findViewById<Button>(R.id.btnAgregarContenido)

        val usuario = (requireActivity() as MainActivity).usuario
        val esAdministrador = usuario.rol == Rol.ADMINISTRADOR
        val esComite = usuario.rol == Rol.COMITE

        val repositorio =
            CatalogosRepository((requireActivity() as MainActivity).api)

        // Preferencias temporales separadas por comuna.
        val preferencias = requireContext().getSharedPreferences(
            "contenido_preventivo_comite",
            Context.MODE_PRIVATE
        )

        val claveOcultas = "ocultas_${usuario.codigoComuna.ifBlank { "sin_comuna" }}"

        var publicaciones = emptyList<Publicacion>()
        lateinit var abrirOpciones: (Publicacion) -> Unit

        btnAgregar.visibility =
            if (esAdministrador) View.VISIBLE else View.GONE

        fun obtenerOcultas(): MutableSet<String> {
            return (preferencias.getStringSet(claveOcultas, emptySet())
                ?: emptySet()).toMutableSet()
        }

        fun guardarOcultas(ocultas: Set<String>) {
            preferencias.edit()
                .putStringSet(claveOcultas, ocultas.toSet())
                .apply()
        }

        fun mostrarPublicaciones() {
            contenedor.removeAllViews()

            val texto = buscar.text.toString().trim()
            val ocultas = obtenerOcultas()

            val filtradas = publicaciones.filter { publicacion ->
                val visibleParaCiudadano =
                    publicacion.id.toString() !in ocultas

                (esAdministrador || publicacion.activa) &&
                        (esAdministrador || esComite || visibleParaCiudadano) &&
                        (
                                publicacion.titulo.contains(texto, ignoreCase = true) ||
                                        publicacion.descripcion.contains(texto, ignoreCase = true)
                                )
            }

            total.text = "Publicaciones disponibles (${filtradas.size})"

            if (filtradas.isEmpty()) {
                val vacio = TextView(requireContext()).apply {
                    text = "No se encontraron publicaciones."
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.GRAY)
                    setPadding(12, dp(40), 12, dp(40))
                }
                contenedor.addView(vacio)
                return
            }

            filtradas.forEach { publicacion ->

                val tarjeta = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(16), dp(12), dp(16))

                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(18).toFloat()
                        setStroke(1, Color.rgb(225, 232, 240))
                    }
                }

                val icono = TextView(requireContext()).apply {
                    text = publicacion.emoji
                    textSize = 25f
                    gravity = Gravity.CENTER

                    background = GradientDrawable().apply {
                        setColor(Color.rgb(220, 239, 255))
                        shape = GradientDrawable.OVAL
                    }
                }

                tarjeta.addView(
                    icono,
                    LinearLayout.LayoutParams(dp(56), dp(56))
                )

                val datos = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), 0, dp(8), 0)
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

                if (esAdministrador && !publicacion.activa) {
                    val estado = TextView(requireContext()).apply {
                        text = "Desactivada"
                        textSize = 12f
                        setTextColor(Color.rgb(190, 100, 30))
                    }
                    datos.addView(estado)
                }

                tarjeta.addView(
                    datos,
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                )

                // Opciones exclusivas del Administrador.
                if (esAdministrador) {
                    val opciones = TextView(requireContext()).apply {
                        text = "⋮"
                        textSize = 28f
                        gravity = Gravity.CENTER
                        setTextColor(Color.rgb(91, 110, 132))
                        setPadding(dp(8), 0, dp(4), 0)

                        setOnClickListener {
                            abrirOpciones(publicacion)
                        }
                    }

                    tarjeta.addView(
                        opciones,
                        LinearLayout.LayoutParams(dp(32), dp(48))
                    )
                }

                // Interruptor exclusivo del Comité.
                if (esComite) {
                    val interruptor = Switch(requireContext()).apply {
                        text = "Mostrar"
                        textSize = 12f
                        isChecked = publicacion.id.toString() !in ocultas

                        setOnCheckedChangeListener { _, activada ->
                            val seleccion = obtenerOcultas()
                            val id = publicacion.id.toString()

                            if (activada) {
                                seleccion.remove(id)
                            } else {
                                seleccion.add(id)
                            }

                            guardarOcultas(seleccion)
                        }
                    }

                    tarjeta.addView(
                        interruptor,
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    )
                }

                tarjeta.setOnClickListener {
                    mostrarDetalle(publicacion)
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

        fun recargar() {
            operarApi({ repositorio.publicaciones(esAdministrador) }) { resultados ->
                publicaciones = resultados
                mostrarPublicaciones()
            }
        }

        fun abrirFormulario(publicacion: Publicacion? = null) {

            var emojiSeleccionado = publicacion?.emoji ?: "🌧️"

            val panel = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(24), dp(8), dp(24), dp(12))
            }

            val indicacion = TextView(requireContext()).apply {
                text = "Selecciona un emoji para identificar la publicación."
                textSize = 14f
                setTextColor(Color.rgb(91, 110, 132))
            }

            val selectorEmoji = Button(requireContext()).apply {
                text = emojiSeleccionado
                textSize = 25f
                isAllCaps = false
                backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(220, 239, 255)
                    )
                setTextColor(Color.rgb(0, 91, 153))
            }

            val campoTitulo = EditText(requireContext()).apply {
                hint = "Título de la publicación"
                setSingleLine(true)
                textSize = 15f
                setText(publicacion?.titulo ?: "")
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setTextColor(Color.rgb(22, 39, 62))
            }

            val campoDescripcion = EditText(requireContext()).apply {
                hint = "Escribe las recomendaciones para la comunidad..."
                textSize = 15f
                minLines = 3
                maxLines = 5
                gravity = Gravity.TOP or Gravity.START
                setText(publicacion?.descripcion ?: "")
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setTextColor(Color.rgb(22, 39, 62))
            }

            selectorEmoji.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Seleccionar emoji")
                    .setItems(emojis.toTypedArray()) { _, posicion ->
                        emojiSeleccionado = emojis[posicion]
                        selectorEmoji.text = emojiSeleccionado
                    }
                    .show()
            }

            panel.addView(indicacion)
            panel.addView(selectorEmoji)

            panel.addView(
                TextView(requireContext()).apply {
                    text = "Título"
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(22, 39, 62))
                }
            )

            panel.addView(campoTitulo)

            panel.addView(
                TextView(requireContext()).apply {
                    text = "Descripción"
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(22, 39, 62))
                    setPadding(0, dp(12), 0, 0)
                }
            )

            panel.addView(campoDescripcion)

            val dialogo = AlertDialog.Builder(requireContext())
                .setTitle(
                    if (publicacion == null)
                        "Nueva publicación"
                    else
                        "Editar publicación"
                )
                .setView(panel)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(
                    if (publicacion == null) "Guardar" else "Guardar cambios",
                    null
                )
                .create()

            dialogo.setOnShowListener {

                dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener {

                        val titulo = campoTitulo.text.toString().trim()
                        val descripcion =
                            campoDescripcion.text.toString().trim()

                        if (titulo.isBlank()) {
                            campoTitulo.error = "Escribe un título"
                            return@setOnClickListener
                        }

                        if (descripcion.isBlank()) {
                            campoDescripcion.error = "Escribe una descripción"
                            return@setOnClickListener
                        }

                        operarApi({
                            repositorio.guardarPublicacion(
                                titulo,
                                descripcion,
                                emojiSeleccionado,
                                publicacion?.id
                            )
                        }) {
                            buscar.setText("")
                            recargar()
                            dialogo.dismiss()
                        }
                    }
            }

            dialogo.show()
        }

        abrirOpciones = { publicacion ->

            val opciones = arrayOf(
                "Editar",
                if (publicacion.activa) "Desactivar" else "Activar",
                "Eliminar"
            )

            AlertDialog.Builder(requireContext())
                .setTitle(publicacion.titulo)
                .setItems(opciones) { _, seleccion ->

                    when (seleccion) {
                        0 -> abrirFormulario(publicacion)

                        1 -> {
                            operarApi({
                                repositorio.activarPublicacion(
                                    publicacion.id,
                                    !publicacion.activa
                                )
                            }) {
                                recargar()
                            }
                        }

                        2 -> {
                            AlertDialog.Builder(requireContext())
                                .setTitle("Eliminar publicación")
                                .setMessage(
                                    "¿Estás seguro de que deseas eliminar esta publicación?"
                                )
                                .setNegativeButton("Cancelar", null)
                                .setPositiveButton("Eliminar") { _, _ ->
                                    operarApi({
                                        repositorio.eliminarPublicacion(
                                            publicacion.id
                                        )
                                    }) {
                                        recargar()
                                    }
                                }
                                .show()
                        }
                    }
                }
                .show()
        }

        btnAgregar.setOnClickListener {
            if (esAdministrador) abrirFormulario()
        }

        buscar.addTextChangedListener {
            mostrarPublicaciones()
        }

        recargar()
    }

    private fun mostrarDetalle(publicacion: Publicacion) {
        AlertDialog.Builder(requireContext())
            .setTitle("${publicacion.emoji} ${publicacion.titulo}")
            .setMessage(publicacion.descripcion)
            .setPositiveButton("Cerrar", null)
            .show()
    }
}

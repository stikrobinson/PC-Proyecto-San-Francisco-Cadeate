
package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.AuthRepositoryFake
import ec.edu.espol.cadeate.domain.model.Rol

class UsuariosFragment : Fragment(R.layout.fragment_usuarios) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarUsuario)
        val spinner = view.findViewById<Spinner>(R.id.spFiltroRol)
        val contenedor = view.findViewById<LinearLayout>(R.id.contenedorUsuarios)

        val usuarios = AuthRepositoryFake().obtenerUsuarios()

        val roles = listOf("Todos los roles", "Ciudadano", "Comité", "Administrador")

        spinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            roles
        )

        fun mostrarUsuarios() {
            contenedor.removeAllViews()

            val texto = buscar.text.toString().trim()
            val rol = spinner.selectedItem?.toString() ?: "Todos los roles"

            val filtrados = usuarios.filter { usuario ->
                val coincideTexto =
                    usuario.nombre.contains(texto, true) ||
                            usuario.telefono.contains(texto)

                val coincideRol = when (rol) {
                    "Ciudadano" -> usuario.rol == Rol.CIUDADANO
                    "Comité" -> usuario.rol == Rol.COMITE
                    "Administrador" -> usuario.rol == Rol.ADMINISTRADOR
                    else -> true
                }

                coincideTexto && coincideRol
            }

            if (filtrados.isEmpty()) {
                val vacio = TextView(requireContext()).apply {
                    text = "No se encontraron usuarios."
                    textSize = 16f
                    setTextColor(Color.GRAY)
                    gravity = Gravity.CENTER
                    setPadding(12, 40, 12, 40)
                }
                contenedor.addView(vacio)
                return
            }

            filtrados.forEach { usuario ->
                val tarjeta = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    val espacio = (16 * resources.displayMetrics.density).toInt()
                    setPadding(espacio, espacio, espacio, espacio)
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = 28f
                        setStroke(1, Color.rgb(225, 232, 240))
                    }
                }

                val inicial = TextView(requireContext()).apply {
                    text = usuario.nombre.firstOrNull()?.uppercase() ?: "?"
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(0, 91, 153))
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(220, 239, 255))
                        shape = GradientDrawable.OVAL
                    }
                }

                val avatarSize = (52 * resources.displayMetrics.density).toInt()

                tarjeta.addView(
                    inicial,
                    LinearLayout.LayoutParams(avatarSize, avatarSize)
                )

                val datos = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(14, 0, 0, 0)
                }

                val nombre = TextView(requireContext()).apply {
                    text = usuario.nombre
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(22, 39, 62))
                }

                val telefono = TextView(requireContext()).apply {
                    text = usuario.telefono
                    textSize = 14f
                    setTextColor(Color.rgb(91, 110, 132))
                }

                val nombreRol = when (usuario.rol) {
                    Rol.CIUDADANO -> "Ciudadano"
                    Rol.COMITE -> "Comité"
                    Rol.ADMINISTRADOR -> "Administrador"
                }

                val rolTexto = TextView(requireContext()).apply {
                    text = nombreRol
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(0, 91, 153))
                }

                datos.addView(nombre)
                datos.addView(telefono)
                datos.addView(rolTexto)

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
                        bottomMargin = 12
                    }
                )
            }
        }

        buscar.addTextChangedListener { mostrarUsuarios() }

        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    mostrarUsuarios()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        mostrarUsuarios()
    }
}


package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.AuthRepositoryFake
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario

class UsuariosFragment : Fragment(R.layout.fragment_usuarios) {

    private val repositorio = AuthRepositoryFake()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val buscar = view.findViewById<EditText>(R.id.etBuscarUsuario)
        val spinner = view.findViewById<Spinner>(R.id.spFiltroRol)
        val contenedor = view.findViewById<LinearLayout>(R.id.contenedorUsuarios)

        var usuarios = repositorio.obtenerUsuarios()

        val usuarioActual = (requireActivity() as MainActivity).usuario

        val roles = listOf(
            "Todos los roles",
            "Ciudadano",
            "Comité",
            "Administrador"
        )

        spinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            roles
        )

        fun actualizarLista() {
            usuarios = repositorio.obtenerUsuarios()
        }

        lateinit var mostrarOpcionesUsuario: (Usuario, View) -> Unit

        fun nombreRol(rol: Rol): String {
            return when (rol) {
                Rol.CIUDADANO -> "Ciudadano"
                Rol.COMITE -> "Comité"
                Rol.ADMINISTRADOR -> "Administrador"
            }
        }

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

                    isClickable = true
                    isFocusable = true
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

                val avatarSize =
                    (52 * resources.displayMetrics.density).toInt()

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

                val rolTexto = TextView(requireContext()).apply {
                    text = nombreRol(usuario.rol)
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(0, 91, 153))
                }

                val estadoTexto = TextView(requireContext()).apply {
                    text = if (usuario.activo) "Cuenta activa" else "Cuenta desactivada"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        if (usuario.activo) {
                            Color.rgb(35, 130, 75)
                        } else {
                            Color.rgb(190, 60, 60)
                        }
                    )
                }

                datos.addView(nombre)
                datos.addView(telefono)
                datos.addView(rolTexto)
                datos.addView(estadoTexto)

                tarjeta.addView(
                    datos,
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                )

                val opciones = TextView(requireContext()).apply {
                    text = "⋮"
                    textSize = 28f
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(91, 110, 132))
                    setPadding(8, 0, 8, 0)
                    contentDescription = "Opciones de ${usuario.nombre}"
                }

                tarjeta.addView(
                    opciones,
                    LinearLayout.LayoutParams(
                        (32 * resources.displayMetrics.density).toInt(),
                        LinearLayout.LayoutParams.MATCH_PARENT
                    )
                )

                opciones.setOnClickListener { ancla ->
                    mostrarOpcionesUsuario(usuario, ancla)
                }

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

        fun refrescar() {
            actualizarLista()
            mostrarUsuarios()
        }

        fun cambiarRol(usuario: Usuario) {
            val rolesDisponibles = listOf(
                Rol.CIUDADANO,
                Rol.COMITE,
                Rol.ADMINISTRADOR
            )

            val nombresRoles = rolesDisponibles.map { nombreRol(it) }
            val seleccionado = rolesDisponibles.indexOf(usuario.rol)

            AlertDialog.Builder(requireContext())
                .setTitle("Cambiar rol de ${usuario.nombre}")
                .setSingleChoiceItems(
                    nombresRoles.toTypedArray(),
                    seleccionado
                ) { dialog, posicion ->

                    val nuevoRol = rolesDisponibles[posicion]

                    val correcto = repositorio.actualizarRol(
                        usuario.id,
                        nuevoRol
                    )

                    if (correcto) {
                        Toast.makeText(
                            requireContext(),
                            "Rol actualizado correctamente.",
                            Toast.LENGTH_SHORT
                        ).show()

                        refrescar()
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "No se puede quitar el rol al último administrador activo.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    dialog.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }


        mostrarOpcionesUsuario = { usuario, ancla ->

            val menu = PopupMenu(requireContext(), ancla)

            menu.menu.add("Cambiar rol")
            menu.menu.add(
                if (usuario.activo) "Desactivar cuenta" else "Activar cuenta"
            )
            menu.menu.add("Eliminar cuenta")

            menu.setOnMenuItemClickListener { item ->

                when (item.title.toString()) {

                    "Cambiar rol" -> {
                        if (usuario.id == usuarioActual.id) {
                            Toast.makeText(
                                requireContext(),
                                "No puedes cambiar tu propio rol desde esta pantalla.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            cambiarRol(usuario)
                        }
                    }

                    "Desactivar cuenta", "Activar cuenta" -> {
                        if (usuario.id == usuarioActual.id) {
                            Toast.makeText(
                                requireContext(),
                                "No puedes desactivar tu propia cuenta.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            val nuevoEstado = !usuario.activo

                            val correcto = repositorio.cambiarEstado(
                                usuario.id,
                                nuevoEstado
                            )

                            if (correcto) {
                                Toast.makeText(
                                    requireContext(),
                                    if (nuevoEstado) {
                                        "Cuenta activada."
                                    } else {
                                        "Cuenta desactivada."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()

                                refrescar()
                            } else {
                                Toast.makeText(
                                    requireContext(),
                                    "No puedes desactivar al último administrador activo.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }

                    "Eliminar cuenta" -> {
                        if (usuario.id == usuarioActual.id) {
                            Toast.makeText(
                                requireContext(),
                                "No puedes eliminar tu propia cuenta.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            AlertDialog.Builder(requireContext())
                                .setTitle("Eliminar cuenta")
                                .setMessage(
                                    "¿Estás seguro de eliminar la cuenta de ${usuario.nombre}? Esta acción no se puede deshacer."
                                )
                                .setNegativeButton("Cancelar", null)
                                .setPositiveButton("Eliminar") { _, _ ->

                                    val correcto = repositorio.eliminarUsuario(
                                        usuario.id
                                    )

                                    if (correcto) {
                                        Toast.makeText(
                                            requireContext(),
                                            "Usuario eliminado.",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        refrescar()
                                    } else {
                                        Toast.makeText(
                                            requireContext(),
                                            "No se puede eliminar al último administrador activo.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .show()
                        }
                    }
                }
                true
            }
            menu.show()
        }

        buscar.addTextChangedListener {
            mostrarUsuarios()
        }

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

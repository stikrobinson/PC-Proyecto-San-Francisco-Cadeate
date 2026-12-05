
package ec.edu.espol.cadeate.ui.main

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.model.Rol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class DetalleIncidenteRemotoFragment :
    Fragment(R.layout.fragment_detalle_incidente_remoto) {

    private val uuid
        get() = requireNotNull(requireArguments().getString(ARG_UUID))

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = requireActivity() as MainActivity
        val repositorio = IncidentesRepository(main.api)

        operarApi({ repositorio.detalle(uuid) }) { reporte ->
            mostrar(view, reporte, main.usuario.rol, repositorio)

            if (reporte.tieneFoto) {
                mostrarFoto(view, repositorio)
            }
        }
    }

    private fun mostrar(
        view: View,
        reporte: Reporte,
        rol: Rol,
        repositorio: IncidentesRepository
    ) {
        val fecha = DateFormat.getDateTimeInstance()
            .format(Date(reporte.fechaRegistro))

        val ubicacion = reporte.ubicacionTexto.ifBlank {
            "%.5f, %.5f".format(reporte.latitud, reporte.longitud)
        }

        val resumen = getString(
            R.string.detalle_incidente_resumen,
            reporte.tipoIncidente,
            reporte.estado,
            reporte.gravedad,
            fecha
        )

        view.findViewById<TextView>(R.id.tvResumenIncidente).text = resumen
        view.findViewById<TextView>(R.id.tvUbicacionIncidente).text = ubicacion

        view.findViewById<TextView>(R.id.tvDescripcionIncidente).apply {
            text = reporte.descripcion
            visibility = if (reporte.descripcion.isBlank()) {
                View.GONE
            } else {
                View.VISIBLE
            }
        }

        view.findViewById<TextView>(R.id.tvGravedadIncidente).text =
            reporte.gravedad

        view.findViewById<TextView>(R.id.tvPrioridadIncidente).text =
            reporte.prioridad

        view.findViewById<TextView>(R.id.tvVulnerablesIncidente).setText(
            if (reporte.personasVulnerables) {
                R.string.incidente_afecta_vulnerables
            } else {
                R.string.incidente_sin_vulnerables
            }
        )

        // Compartir: solamente Ciudadano y Comité.
        view.findViewById<Button>(R.id.btnCompartirIncidente).apply {
            val puedeCompartir =
                rol in listOf(Rol.CIUDADANO, Rol.COMITE) &&
                        reporte.estado == "Validado"

            visibility = if (puedeCompartir) {
                View.VISIBLE
            } else {
                View.GONE
            }

            setOnClickListener {
                val texto = """
                    Reporte de incidente: ${reporte.tipoIncidente}
                    Estado: ${reporte.estado}
                    Gravedad: ${reporte.gravedad}
                    Prioridad: ${reporte.prioridad}
                    Ubicación: $ubicacion
                    Descripción: ${reporte.descripcion}
                """.trimIndent()

                val envio = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, texto)

                startActivity(
                    Intent.createChooser(
                        envio,
                        getString(R.string.compartir_incidente)
                    )
                )
            }
        }

        // Eliminar publicación: solamente Comité y reportes validados.
        view.findViewById<Button>(R.id.btnEliminarIncidente).apply {
            val puedeEliminar =
                rol == Rol.COMITE && reporte.estado == "Validado"

            visibility = if (puedeEliminar) {
                View.VISIBLE
            } else {
                View.GONE
            }

            setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Eliminar publicación")
                    .setMessage(
                        "¿Estás seguro de eliminar esta publicación? " +
                                "Dejará de aparecer en el mapa y esta acción no se puede deshacer."
                    )
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar") { _, _ ->
                        operarApi({
                            repositorio.eliminar(uuid)
                        }) {
                            Toast.makeText(
                                requireContext(),
                                "Publicación eliminada correctamente",
                                Toast.LENGTH_SHORT
                            ).show()

                            parentFragmentManager.popBackStack()
                        }
                    }
                    .show()
            }
        }

        // Gestionar: solamente Comité.
        view.findViewById<Button>(R.id.btnModerarIncidente).apply {
            val puedeGestionar =
                rol == Rol.COMITE &&
                        reporte.estado in listOf("Pendiente", "Validado")

            visibility = if (puedeGestionar) {
                View.VISIBLE
            } else {
                View.GONE
            }

            setOnClickListener {
                dialogoModeracion(view, reporte, rol, repositorio)
            }
        }
    }

    private fun mostrarFoto(
        view: View,
        repositorio: IncidentesRepository
    ) {
        operarApi({
            val datos = repositorio.foto(uuid)

            withContext(Dispatchers.Default) {
                val opciones = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                BitmapFactory.decodeByteArray(
                    datos, 0, datos.size, opciones
                )

                opciones.inSampleSize = maxOf(
                    1,
                    maxOf(opciones.outWidth, opciones.outHeight) / 1000
                )

                opciones.inJustDecodeBounds = false

                BitmapFactory.decodeByteArray(
                    datos, 0, datos.size, opciones
                )
            }
        }) { foto ->
            if (foto != null) {
                view.findViewById<ImageView>(
                    R.id.ivEvidenciaIncidente
                ).apply {
                    setImageBitmap(foto)
                    visibility = View.VISIBLE
                }
            }
        }
    }

    private fun dialogoModeracion(
        view: View,
        reporte: Reporte,
        rol: Rol,
        repositorio: IncidentesRepository
    ) {
        val niveles = listOf("Bajo", "Medio", "Alto")
        val prioridades = listOf("Baja", "Media", "Alta", "Crítica")

        val panel = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 8)
        }

        fun agregarCampo(
            titulo: String,
            opciones: List<String>,
            seleccionado: Int = 0
        ): Spinner {
            val etiqueta = TextView(requireContext()).apply {
                text = titulo
                textSize = 16f
                setPadding(0, 12, 0, 6)
            }

            val spinner = Spinner(requireContext()).apply {
                adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    opciones
                )
                setSelection(seleccionado.coerceAtLeast(0))
            }

            panel.addView(etiqueta)
            panel.addView(spinner)

            return spinner
        }

        // Solo los reportes pendientes necesitan una decisión.
        val decisiones = listOf<String?>(
            null,
            "validado",
            "rechazado"
        )

        val decisionSpinner = if (reporte.estado == "Pendiente") {
            agregarCampo(
                "Decisión del Comité",
                listOf(
                    "Selecciona una decisión",
                    "Validar",
                    "Rechazar"
                )
            )
        } else {
            null
        }

        val gravedad = agregarCampo(
            "Gravedad",
            niveles,
            niveles.indexOf(reporte.gravedad)
        )

        val prioridad = agregarCampo(
            "Prioridad",
            prioridades,
            prioridades.indexOf(reporte.prioridad)
        )

        val dialogo = AlertDialog.Builder(requireContext())
            .setTitle(
                if (reporte.estado == "Pendiente") {
                    "Revisar incidente"
                } else {
                    "Actualizar incidente"
                }
            )
            .setView(panel)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton("Guardar cambios", null)
            .create()

        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val decision = decisionSpinner?.let {
                        decisiones[it.selectedItemPosition]
                    }

                    // No permitir guardar si no se eligió Validar o Rechazar.
                    if (reporte.estado == "Pendiente" && decision == null) {
                        Toast.makeText(
                            requireContext(),
                            "Selecciona Validar o Rechazar",
                            Toast.LENGTH_LONG
                        ).show()

                        return@setOnClickListener
                    }

                    val nuevaGravedad =
                        niveles[gravedad.selectedItemPosition]

                    val nuevaPrioridad =
                        prioridades[prioridad.selectedItemPosition]

                    operarApi({
                        repositorio.moderar(
                            uuid,
                            decision,
                            nuevaGravedad
                        )
                    }) { actualizado ->

                        val resultado = actualizado.copy(
                            prioridad = nuevaPrioridad
                        )

                        mostrar(view, resultado, rol, repositorio)
                        dialogo.dismiss()
                    }
                }
        }

        dialogo.show()
    }

    companion object {
        private const val ARG_UUID = "uuid"

        fun nueva(uuid: String) =
            DetalleIncidenteRemotoFragment().apply {
                arguments = bundleOf(ARG_UUID to uuid)
            }
    }
}

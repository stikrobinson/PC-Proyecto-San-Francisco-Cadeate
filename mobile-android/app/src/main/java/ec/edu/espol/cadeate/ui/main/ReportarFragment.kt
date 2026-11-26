
package ec.edu.espol.cadeate.ui.main

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Switch
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.domain.model.Reporte

class ReportarFragment : Fragment(R.layout.fragment_reportar) {

    private lateinit var reporteViewModel: ReporteViewModel

    private var reporteIdEdicion: Int? = null

    // Guardan las opciones seleccionadas
    private var tipoSeleccionado: RadioButton? = null
    private var gravedadSeleccionada: RadioButton? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        reporteIdEdicion = arguments?.getInt("reporte_id_edicion")
            ?.takeIf { it != 0 }

        val usuario = (requireActivity() as MainActivity).usuario
        val usuarioId = usuario.id
        val codigoComuna = usuario.codigoComuna

        reporteViewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(requireContext(), usuarioId)
        )[ReporteViewModel::class.java]

        val swPersonasVulnerables =
            view.findViewById<Switch>(R.id.swPersonasVulnerables)

        val etDescripcion =
            view.findViewById<EditText>(R.id.etDescripcion)

        val btnRegistrar =
            view.findViewById<Button>(R.id.btnRegistrarReporte)

        btnRegistrar.text = if (reporteIdEdicion != null) {
            "Guardar cambios"
        } else {
            "Registrar reporte"
        }

        // Cargar los datos del reporte cuando estamos editando
        reporteIdEdicion?.let { id ->

            reporteViewModel.cargarReporteParaEditar(id) { reporte ->

                if (reporte == null) {
                    Toast.makeText(
                        requireContext(),
                        "No se encontró el reporte que deseas editar",
                        Toast.LENGTH_LONG
                    ).show()
                    return@cargarReporteParaEditar
                }

                val tipos = mapOf(
                    "Inundación" to R.id.rbInundacion,
                    "Deslizamiento" to R.id.rbDeslizamiento,
                    "Incendio" to R.id.rbIncendio,
                    "Accidente" to R.id.rbAccidente,
                    "Vía bloqueada" to R.id.rbViaBloqueada,
                    "Otro" to R.id.rbOtro
                )

                tipoSeleccionado = tipos[reporte.tipoIncidente]?.let {
                    view.findViewById<RadioButton>(it)
                }

                tipoSeleccionado?.isChecked = true

                val gravedades = mapOf(
                    "Bajo" to R.id.rbBajo,
                    "Medio" to R.id.rbMedio,
                    "Alto" to R.id.rbAlto
                )

                gravedadSeleccionada = gravedades[reporte.gravedad]?.let {
                    view.findViewById<RadioButton>(it)
                }

                gravedadSeleccionada?.isChecked = true

                swPersonasVulnerables.isChecked = reporte.personasVulnerables
                etDescripcion.setText(reporte.descripcion)
            }
        }

        // Configurar selección del tipo de incidente
        configurarSeleccion(
            view,
            listOf(
                R.id.rbInundacion,
                R.id.rbDeslizamiento,
                R.id.rbIncendio,
                R.id.rbAccidente,
                R.id.rbViaBloqueada,
                R.id.rbOtro
            )
        ) { boton ->
            tipoSeleccionado = boton
        }

        // Configurar selección de gravedad
        configurarSeleccion(
            view,
            listOf(
                R.id.rbBajo,
                R.id.rbMedio,
                R.id.rbAlto
            )
        ) { boton ->
            gravedadSeleccionada = boton
        }

        // Registrar o actualizar reporte
        btnRegistrar.setOnClickListener {

            if (tipoSeleccionado == null || gravedadSeleccionada == null) {
                Toast.makeText(
                    requireContext(),
                    "Selecciona el tipo de incidente y su gravedad",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val tipo = tipoSeleccionado!!.text.toString()
            val gravedad = gravedadSeleccionada!!.text.toString()
            val vulnerables = swPersonasVulnerables.isChecked
            val descripcion = etDescripcion.text.toString().trim()

            val idEdicion = reporteIdEdicion

            if (idEdicion != null) {

                // Actualizar el reporte existente
                btnRegistrar.isEnabled = false

                reporteViewModel.actualizarReporteBorrador(
                    reporteId = idEdicion,
                    tipoIncidente = tipo,
                    gravedad = gravedad,
                    personasVulnerables = vulnerables,
                    descripcion = descripcion
                ) { exitoso ->

                    btnRegistrar.isEnabled = true

                    if (exitoso) {
                        Toast.makeText(
                            requireContext(),
                            "Reporte actualizado correctamente",
                            Toast.LENGTH_SHORT
                        ).show()

                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "No se pudo actualizar el reporte",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } else {

                // Registrar un reporte nuevo
                val reporte = Reporte(
                    tipoIncidente = tipo,
                    gravedad = gravedad,
                    personasVulnerables = vulnerables,
                    descripcion = descripcion,
                    fechaRegistro = System.currentTimeMillis(),
                    usuarioId = usuarioId,
                    codigoComuna = codigoComuna,
                    nombreUsuario = usuario.nombre,
                    telefonoUsuario = usuario.telefono
                )

                reporteViewModel.registrarReporte(reporte)
            }
        }

        // Escuchar el resultado del registro
        reporteViewModel.estadoRegistro.observe(viewLifecycleOwner) { estado ->

            if (estado != null) {

                Toast.makeText(
                    requireContext(),
                    estado,
                    Toast.LENGTH_SHORT
                ).show()

                if (estado == "Reporte registrado correctamente") {

                    // Limpiar selección de tipo
                    tipoSeleccionado?.isChecked = false
                    tipoSeleccionado = null

                    // Limpiar selección de gravedad
                    gravedadSeleccionada?.isChecked = false
                    gravedadSeleccionada = null

                    swPersonasVulnerables.isChecked = false
                    etDescripcion.text.clear()
                }

                reporteViewModel.limpiarEstadoRegistro()
            }
        }
    }

    // Gestiona manualmente la selección de los RadioButton
    private fun configurarSeleccion(
        view: View,
        ids: List<Int>,
        alSeleccionar: (RadioButton) -> Unit
    ) {
        val botones = ids.map { id ->
            view.findViewById<RadioButton>(id)
        }

        botones.forEach { boton ->

            boton.setOnClickListener {

                // Desmarcar las demás opciones del mismo grupo
                botones.forEach { otroBoton ->
                    otroBoton.isChecked = false
                }

                // Marcar la opción pulsada
                boton.isChecked = true

                // Guardar la selección
                alSeleccionar(boton)
            }
        }
    }

    companion object {
        fun nuevaParaEditar(reporteId: Int): ReportarFragment {
            return ReportarFragment().apply {
                arguments = Bundle().apply {
                    putInt("reporte_id_edicion", reporteId)
                }
            }
        }
    }
}

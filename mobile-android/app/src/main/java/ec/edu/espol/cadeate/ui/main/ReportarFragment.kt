package ec.edu.espol.cadeate.ui.main

import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Switch
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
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

        val usuarioId = (requireActivity() as MainActivity).usuario.id

        reporteViewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(requireContext(), usuarioId)
        )[ReporteViewModel::class.java]

        val swPersonasVulnerables =
            view.findViewById<Switch>(R.id.swPersonasVulnerables)

        val containerPersonasVulnerables = swPersonasVulnerables.parent as? View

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
        val idsTipos = listOf(
            R.id.rbInundacion,
            R.id.rbDeslizamiento,
            R.id.rbIncendio,
            R.id.rbAccidente,
            R.id.rbViaBloqueada,
            R.id.rbOtro
        )
        val botonesTipos = idsTipos.map { view.findViewById<RadioButton>(it) }

        botonesTipos.forEach { boton ->
            boton.setOnClickListener {
                botonesTipos.forEach { otro ->
                    otro.isChecked = false
                    actualizarEstiloTipo(otro, false)
                }
                boton.isChecked = true
                tipoSeleccionado = boton
                actualizarEstiloTipo(boton, true)
            }
        }

        // Configurar selección de gravedad
        val idsGravedad = listOf(
            R.id.rbBajo,
            R.id.rbMedio,
            R.id.rbAlto
        )
        val botonesGravedad = idsGravedad.map { view.findViewById<RadioButton>(it) }

        botonesGravedad.forEach { boton ->
            boton.setOnClickListener {
                botonesGravedad.forEach { otro ->
                    otro.isChecked = false
                    actualizarEstiloGravedad(otro, false)
                }
                boton.isChecked = true
                gravedadSeleccionada = boton
                actualizarEstiloGravedad(boton, true)
            }
        }

        // Configurar feedback y click en toda el área para Personas Vulnerables
        containerPersonasVulnerables?.setOnClickListener {
            swPersonasVulnerables.isChecked = !swPersonasVulnerables.isChecked
        }

        swPersonasVulnerables.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                containerPersonasVulnerables?.setBackgroundResource(R.drawable.bg_vulnerable_seleccionada)
            } else {
                containerPersonasVulnerables?.setBackgroundResource(R.drawable.bg_tarjeta_reporte)
            }
        }

        // Configurar feedback para Descripción (stroke azul más ancho al enfocar o escribir, normal al perder foco y estar vacío)
        etDescripcion.setBackgroundResource(R.drawable.bg_descripcion_normal)

        val actualizarEstiloDescripcion = {
            val hasFocus = etDescripcion.hasFocus()
            val hasText = etDescripcion.text.isNotEmpty()
            if (hasFocus || hasText) {
                etDescripcion.setBackgroundResource(R.drawable.bg_descripcion_foco)
            } else {
                etDescripcion.setBackgroundResource(R.drawable.bg_descripcion_normal)
            }
        }

        etDescripcion.setOnFocusChangeListener { _, _ -> actualizarEstiloDescripcion() }
        etDescripcion.doAfterTextChanged { actualizarEstiloDescripcion() }

        // Registrar incidente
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
                    usuarioId = usuarioId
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
                    tipoSeleccionado?.let { actualizarEstiloTipo(it, false) }
                    tipoSeleccionado?.isChecked = false
                    tipoSeleccionado = null

                    // Limpiar selección de gravedad
                    gravedadSeleccionada?.let { actualizarEstiloGravedad(it, false) }
                    gravedadSeleccionada?.isChecked = false
                    gravedadSeleccionada = null

                    swPersonasVulnerables.isChecked = false
                    containerPersonasVulnerables?.setBackgroundResource(R.drawable.bg_tarjeta_reporte)

                    etDescripcion.text.clear()
                    etDescripcion.setBackgroundResource(R.drawable.bg_descripcion_normal)
                }

                reporteViewModel.limpiarEstadoRegistro()
            }
        }
    }

    private fun actualizarEstiloTipo(boton: RadioButton, seleccionado: Boolean) {
        if (seleccionado) {
            boton.setBackgroundResource(R.drawable.bg_opcion_seleccionada)
            boton.setTextColor(ContextCompat.getColor(requireContext(), R.color.azul_primario))
            boton.setTypeface(null, Typeface.BOLD)
        } else {
            boton.setBackgroundResource(R.drawable.bg_opcion_reporte)
            boton.setTextColor(ContextCompat.getColor(requireContext(), R.color.texto))
            boton.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun actualizarEstiloGravedad(boton: RadioButton, seleccionado: Boolean) {
        val drawableRes: Int
        val colorRes: Int

        if (seleccionado) {
            when (boton.id) {
                R.id.rbBajo -> {
                    drawableRes = R.drawable.bg_opcion_bajo
                    colorRes = R.color.verde
                }
                R.id.rbMedio -> {
                    drawableRes = R.drawable.bg_opcion_medio
                    colorRes = R.color.naranja
                }
                R.id.rbAlto -> {
                    drawableRes = R.drawable.bg_opcion_alto
                    colorRes = R.color.rojo
                }
                else -> {
                    drawableRes = R.drawable.bg_opcion_seleccionada
                    colorRes = R.color.azul_primario
                }
            }
            boton.setBackgroundResource(drawableRes)
            boton.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
            boton.setTypeface(null, Typeface.BOLD)
        } else {
            boton.setBackgroundResource(R.drawable.bg_opcion_reporte)
            boton.setTextColor(ContextCompat.getColor(requireContext(), R.color.texto))
            boton.setTypeface(null, Typeface.NORMAL)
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

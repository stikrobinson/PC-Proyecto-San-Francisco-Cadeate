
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

    // Guardan las opciones seleccionadas
    private var tipoSeleccionado: RadioButton? = null
    private var gravedadSeleccionada: RadioButton? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val usuarioId = (requireActivity() as MainActivity).usuario.id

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

            val reporte = Reporte(
                tipoIncidente = tipoSeleccionado!!.text.toString(),
                gravedad = gravedadSeleccionada!!.text.toString(),
                personasVulnerables = swPersonasVulnerables.isChecked,
                descripcion = etDescripcion.text.toString().trim(),
                fechaRegistro = System.currentTimeMillis(),
                usuarioId = usuarioId
            )

            reporteViewModel.registrarReporte(reporte)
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
}

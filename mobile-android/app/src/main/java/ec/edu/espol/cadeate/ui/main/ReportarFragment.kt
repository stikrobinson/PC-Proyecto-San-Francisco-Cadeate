package ec.edu.espol.cadeate.ui.main

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.location.LocationManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.domain.model.Reporte
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportarFragment : Fragment(R.layout.fragment_reportar) {

    private lateinit var reporteViewModel: ReporteViewModel

    private var reporteIdEdicion: Int? = null

    // Guardan las opciones seleccionadas
    private var tipoSeleccionado: RadioButton? = null
    private var gravedadSeleccionada: RadioButton? = null

    private lateinit var tvFechaAuto: TextView
    private lateinit var tvHoraAuto: TextView
    private lateinit var tvUbicacionAuto: TextView

    private var ultimaLatitud: Double = -1.9312
    private var ultimaLongitud: Double = -80.7458
    private var ultimaUbicacionTexto: String =
        "Comuna San Francisco de Cadeate (-1.9312, -80.7458)"

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->

        if (isGranted) {
            obtenerUbicacionYProcesar()
        } else {
            Toast.makeText(
                requireContext(),
                "Permiso de ubicación denegado. Se registrará con ubicación por defecto.",
                Toast.LENGTH_SHORT
            ).show()

            procesarGuardadoReporte()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        reporteIdEdicion = arguments?.getInt("reporte_id_edicion")
            ?.takeIf { it != 0 }

        tipoSeleccionado = null
        gravedadSeleccionada = null

        val usuario = (requireActivity() as MainActivity).usuario
        val usuarioId = usuario.id

        reporteViewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(requireContext(), usuarioId)
        )[ReporteViewModel::class.java]

        tvFechaAuto = view.findViewById(R.id.tvFechaAuto)
        tvHoraAuto = view.findViewById(R.id.tvHoraAuto)
        tvUbicacionAuto = view.findViewById(R.id.tvUbicacionAuto)

        actualizarFechaHoraUI()

        val swPersonasVulnerables =
            view.findViewById<Switch>(R.id.swPersonasVulnerables)

        val containerPersonasVulnerables =
            swPersonasVulnerables.parent as? View

        val etDescripcion =
            view.findViewById<EditText>(R.id.etDescripcion)

        val btnRegistrar =
            view.findViewById<Button>(R.id.btnRegistrarReporte)

        btnRegistrar.text = if (reporteIdEdicion != null) {
            "Guardar cambios"
        } else {
            "Registrar reporte"
        }

        // Generar dinámicamente las categorías disponibles
        val botonesTipos = configurarTiposIncidente(view)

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

                // Buscar la categoría del reporte entre las opciones dinámicas
                tipoSeleccionado = botonesTipos.firstOrNull {
                    it.text.toString() == reporte.tipoIncidente
                }

                tipoSeleccionado?.isChecked = true

                tipoSeleccionado?.let {
                    actualizarEstiloTipo(it, true)
                }

                // Restaurar gravedad
                val gravedades = mapOf(
                    "Bajo" to R.id.rbBajo,
                    "Medio" to R.id.rbMedio,
                    "Alto" to R.id.rbAlto
                )

                gravedadSeleccionada = gravedades[reporte.gravedad]?.let {
                    view.findViewById<RadioButton>(it)
                }

                gravedadSeleccionada?.isChecked = true

                gravedadSeleccionada?.let {
                    actualizarEstiloGravedad(it, true)
                }

                swPersonasVulnerables.isChecked =
                    reporte.personasVulnerables

                etDescripcion.setText(reporte.descripcion)
            }
        }

        // Configurar selección de gravedad
        val idsGravedad = listOf(
            R.id.rbBajo,
            R.id.rbMedio,
            R.id.rbAlto
        )

        val botonesGravedad =
            idsGravedad.map { view.findViewById<RadioButton>(it) }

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
            swPersonasVulnerables.isChecked =
                !swPersonasVulnerables.isChecked
        }

        swPersonasVulnerables.setOnCheckedChangeListener { _, isChecked ->

            if (isChecked) {
                containerPersonasVulnerables?.setBackgroundResource(
                    R.drawable.bg_vulnerable_seleccionada
                )
            } else {
                containerPersonasVulnerables?.setBackgroundResource(
                    R.drawable.bg_tarjeta_reporte
                )
            }
        }

        // Configurar feedback para Descripción
        etDescripcion.setBackgroundResource(
            R.drawable.bg_descripcion_normal
        )

        val actualizarEstiloDescripcion = {

            val hasFocus = etDescripcion.hasFocus()
            val hasText = etDescripcion.text.isNotEmpty()

            if (hasFocus || hasText) {
                etDescripcion.setBackgroundResource(
                    R.drawable.bg_descripcion_foco
                )
            } else {
                etDescripcion.setBackgroundResource(
                    R.drawable.bg_descripcion_normal
                )
            }
        }

        etDescripcion.setOnFocusChangeListener { _, _ ->
            actualizarEstiloDescripcion()
        }

        etDescripcion.doAfterTextChanged {
            actualizarEstiloDescripcion()
        }

        // Registrar / Actualizar incidente
        btnRegistrar.setOnClickListener {

            if (tipoSeleccionado == null || gravedadSeleccionada == null) {

                Toast.makeText(
                    requireContext(),
                    "Selecciona el tipo de incidente y su gravedad",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            // Solicitar ubicación GPS antes de guardar el reporte
            verificarYPedirPermisoUbicacion()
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
                    tipoSeleccionado?.let {
                        actualizarEstiloTipo(it, false)
                    }

                    tipoSeleccionado?.isChecked = false
                    tipoSeleccionado = null

                    // Limpiar selección de gravedad
                    gravedadSeleccionada?.let {
                        actualizarEstiloGravedad(it, false)
                    }

                    gravedadSeleccionada?.isChecked = false
                    gravedadSeleccionada = null

                    swPersonasVulnerables.isChecked = false

                    containerPersonasVulnerables?.setBackgroundResource(
                        R.drawable.bg_tarjeta_reporte
                    )

                    etDescripcion.text.clear()

                    etDescripcion.setBackgroundResource(
                        R.drawable.bg_descripcion_normal
                    )

                    actualizarFechaHoraUI()
                }

                reporteViewModel.limpiarEstadoRegistro()
            }
        }
    }

    // Conversión de dp a píxeles
    private fun dp(valor: Int): Int {
        return (valor * resources.displayMetrics.density).toInt()
    }

    // Generar las categorías dinámicamente
    private fun configurarTiposIncidente(
        view: View
    ): List<RadioButton> {

        val grupo =
            view.findViewById<LinearLayout>(R.id.rgTipoIncidente)

        grupo.removeAllViews()

        val categorias = CategoriasTemporales.categorias.toList()
        val botones = mutableListOf<RadioButton>()

        categorias.chunked(2).forEachIndexed { indiceFila, filaCategorias ->

            val fila = LinearLayout(requireContext()).apply {

                orientation = LinearLayout.HORIZONTAL

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {

                    if (indiceFila > 0) {
                        topMargin = dp(10)
                    }
                }
            }

            filaCategorias.forEachIndexed { indice, categoria ->

                val boton = RadioButton(requireContext()).apply {

                    id = View.generateViewId()
                    text = categoria
                    textSize = 16f
                    gravity = Gravity.CENTER

                    setButtonDrawable(null)

                    setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            R.color.texto
                        )
                    )

                    setBackgroundResource(
                        R.drawable.bg_opcion_reporte
                    )
                }

                val parametros = if (filaCategorias.size == 1) {

                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(76)
                    )

                } else {

                    LinearLayout.LayoutParams(
                        0,
                        dp(76),
                        1f
                    ).apply {

                        if (indice == 0) {
                            marginEnd = dp(8)
                        } else {
                            marginStart = dp(8)
                        }
                    }
                }

                boton.layoutParams = parametros

                fila.addView(boton)
                botones.add(boton)

                boton.setOnClickListener {

                    // Desmarcar las demás categorías
                    botones.forEach { otro ->
                        otro.isChecked = false
                        actualizarEstiloTipo(otro, false)
                    }

                    // Marcar la categoría seleccionada
                    boton.isChecked = true
                    tipoSeleccionado = boton

                    actualizarEstiloTipo(boton, true)
                }
            }

            grupo.addView(fila)
        }

        return botones
    }

    // Actualizar fecha, hora y ubicación
    private fun actualizarFechaHoraUI() {

        val ahora = Date()

        val formatoFecha =
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        val formatoHora =
            SimpleDateFormat("HH:mm", Locale.getDefault())

        tvFechaAuto.text = formatoFecha.format(ahora)
        tvHoraAuto.text = formatoHora.format(ahora)
        tvUbicacionAuto.text = ultimaUbicacionTexto
    }

    // Verificar y solicitar permiso GPS
    private fun verificarYPedirPermisoUbicacion() {

        val contexto = requireContext()
        val permisoFin = Manifest.permission.ACCESS_FINE_LOCATION

        if (
            ContextCompat.checkSelfPermission(
                contexto,
                permisoFin
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            obtenerUbicacionYProcesar()

        } else {

            AlertDialog.Builder(contexto)
                .setTitle("Uso de ubicación GPS")
                .setMessage(
                    "Necesitamos acceder a tu ubicación GPS para adjuntar " +
                            "automáticamente las coordenadas del incidente y facilitar " +
                            "la respuesta de los equipos de emergencia."
                )
                .setPositiveButton("Continuar") { _, _ ->
                    requestPermissionLauncher.launch(permisoFin)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    // Obtener ubicación
    private fun obtenerUbicacionYProcesar() {

        try {

            val locationManager =
                requireContext().getSystemService(
                    Context.LOCATION_SERVICE
                ) as LocationManager

            val location =
                locationManager.getLastKnownLocation(
                    LocationManager.GPS_PROVIDER
                ) ?: locationManager.getLastKnownLocation(
                    LocationManager.NETWORK_PROVIDER
                )

            if (location != null) {

                ultimaLatitud = location.latitude
                ultimaLongitud = location.longitude

                ultimaUbicacionTexto =
                    "Comuna San Francisco de Cadeate (%.4f, %.4f)"
                        .format(ultimaLatitud, ultimaLongitud)
            }

        } catch (_: SecurityException) {
            // Ignorar
        }

        tvUbicacionAuto.text = ultimaUbicacionTexto

        procesarGuardadoReporte()
    }

    // Guardar o actualizar reporte
    private fun procesarGuardadoReporte() {

        val swPersonasVulnerables =
            view?.findViewById<Switch>(R.id.swPersonasVulnerables)

        val etDescripcion =
            view?.findViewById<EditText>(R.id.etDescripcion)

        val btnRegistrar =
            view?.findViewById<Button>(R.id.btnRegistrarReporte)

        val usuario = (requireActivity() as MainActivity).usuario
        val usuarioId = usuario.id

        val tipo = tipoSeleccionado!!.text.toString()
        val gravedad = gravedadSeleccionada!!.text.toString()

        val vulnerables =
            swPersonasVulnerables?.isChecked ?: false

        val descripcion =
            etDescripcion?.text.toString().trim()

        val idEdicion = reporteIdEdicion

        if (idEdicion != null) {

            btnRegistrar?.isEnabled = false

            reporteViewModel.actualizarReporteBorrador(
                reporteId = idEdicion,
                tipoIncidente = tipo,
                gravedad = gravedad,
                personasVulnerables = vulnerables,
                descripcion = descripcion
            ) { exitoso ->

                btnRegistrar?.isEnabled = true

                if (exitoso) {

                    Toast.makeText(
                        requireContext(),
                        "Reporte actualizado correctamente",
                        Toast.LENGTH_SHORT
                    ).show()

                    requireActivity()
                        .onBackPressedDispatcher
                        .onBackPressed()

                } else {

                    Toast.makeText(
                        requireContext(),
                        "No se pudo actualizar el reporte",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

        } else {

            val reporte = Reporte(
                tipoIncidente = tipo,
                gravedad = gravedad,
                personasVulnerables = vulnerables,
                descripcion = descripcion,
                fechaRegistro = System.currentTimeMillis(),
                usuarioId = usuarioId,

                // Datos del reportante
                codigoComuna = usuario.codigoComuna,
                nombreUsuario = usuario.nombre,
                telefonoUsuario = usuario.telefono,

                // Datos de ubicación
                latitud = ultimaLatitud,
                longitud = ultimaLongitud,
                ubicacionTexto = ultimaUbicacionTexto
            )

            reporteViewModel.registrarReporte(reporte)
        }
    }

    // Estilo de categoría seleccionada
    private fun actualizarEstiloTipo(
        boton: RadioButton,
        seleccionado: Boolean
    ) {

        if (seleccionado) {

            boton.setBackgroundResource(
                R.drawable.bg_opcion_seleccionada
            )

            boton.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.azul_primario
                )
            )

            boton.setTypeface(null, Typeface.BOLD)

        } else {

            boton.setBackgroundResource(
                R.drawable.bg_opcion_reporte
            )

            boton.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.texto
                )
            )

            boton.setTypeface(null, Typeface.NORMAL)
        }
    }

    // Estilo de gravedad seleccionada
    private fun actualizarEstiloGravedad(
        boton: RadioButton,
        seleccionado: Boolean
    ) {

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

            boton.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    colorRes
                )
            )

            boton.setTypeface(null, Typeface.BOLD)

        } else {

            boton.setBackgroundResource(
                R.drawable.bg_opcion_reporte
            )

            boton.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.texto
                )
            )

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

package ec.edu.espol.cadeate.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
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
import androidx.core.content.FileProvider
import androidx.core.location.LocationManagerCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.CacheCategorias
import ec.edu.espol.cadeate.data.repository.Categoria
import ec.edu.espol.cadeate.data.repository.CatalogosRepository
import ec.edu.espol.cadeate.domain.model.Reporte
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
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

    private var ubicacion: Location? = null
    private var ultimaUbicacionTexto = "Se obtendrá la ubicación al registrar"
    private var fotoCapturada: File? = null
    private var fotoEnCaptura: File? = null

    private val tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val archivo = fotoEnCaptura
        fotoEnCaptura = null
        if (archivo == null) return@registerForActivityResult
        if (!tomada || archivo.length() !in 1L..(5L * 1024 * 1024)) {
            archivo.delete()
            if (tomada) mostrarError("La cámara debe guardar una foto de hasta 5 MB.")
            return@registerForActivityResult
        }
        fotoCapturada?.delete()
        fotoCapturada = archivo
        view?.findViewById<Button>(R.id.btnFotoReporte)?.setText(R.string.repetir_foto_reporte)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (view != null && permisoUbicacion()) {
            obtenerUbicacionYProcesar()
        } else {
            mostrarError("Autoriza la ubicación para registrar el incidente.")
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("fotoCapturada", fotoCapturada?.path)
        outState.putString("fotoEnCaptura", fotoEnCaptura?.path)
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

        val btnFoto = view.findViewById<Button>(R.id.btnFotoReporte)
        fotoCapturada = savedInstanceState?.getString("fotoCapturada")?.let(::File) ?: fotoCapturada
        fotoEnCaptura = savedInstanceState?.getString("fotoEnCaptura")?.let(::File) ?: fotoEnCaptura
        if (fotoCapturada != null) btnFoto.setText(R.string.repetir_foto_reporte)
        btnFoto.setOnClickListener { iniciarCaptura() }

        val main = requireActivity() as MainActivity
        val cache = CacheCategorias(requireContext())
        val catalogos = CatalogosRepository(main.api)
        btnRegistrar.isEnabled = false
        operarApi({ cache.actualizar(catalogos) }) { categorias ->
            val botonesTipos = configurarTiposIncidente(view, categorias)
            btnRegistrar.isEnabled = categorias.isNotEmpty()
            if (categorias.isEmpty()) mostrarError("No hay categorías activas.")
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

            if (reporteIdEdicion != null) {
                procesarGuardadoReporte()
            } else if (fotoCapturada == null) {
                mostrarError("Toma una foto para adjuntarla al reporte.")
            } else {
                verificarYPedirPermisoUbicacion()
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

                btnRegistrar.isEnabled = true
                btnFoto.isEnabled = true
                if (estado == "Reporte guardado para enviar") {
                    fotoCapturada = null
                    btnFoto.setText(R.string.tomar_foto_reporte)
                    ubicacion = null
                    ultimaUbicacionTexto = "Se obtendrá la ubicación al registrar"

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
        view: View, categorias: List<Categoria>
    ): List<RadioButton> {

        val grupo =
            view.findViewById<LinearLayout>(R.id.rgTipoIncidente)

        grupo.removeAllViews()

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
                    text = categoria.nombre
                    tag = categoria.id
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

    private fun mostrarError(mensaje: String) {
        context?.let { Toast.makeText(it, mensaje, Toast.LENGTH_LONG).show() }
    }

    private fun iniciarCaptura() {
        val contexto = requireContext()
        val carpeta = File(contexto.filesDir, "fotos-reportes").apply { mkdirs() }
        val archivo = File(carpeta, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fotos", archivo)
        fotoEnCaptura = archivo
        try {
            tomarFoto.launch(uri)
        } catch (_: ActivityNotFoundException) {
            fotoEnCaptura = null
            archivo.delete()
            mostrarError("No se encontró una aplicación de cámara.")
        }
    }

    private fun permisoUbicacion() = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
    ).any { ContextCompat.checkSelfPermission(requireContext(), it) == PackageManager.PERMISSION_GRANTED }

    private fun verificarYPedirPermisoUbicacion() {
        if (permisoUbicacion()) {
            obtenerUbicacionYProcesar()
        } else {
            AlertDialog.Builder(requireContext())
                .setTitle("Uso de ubicación GPS")
                .setMessage("Adjuntaremos la ubicación actual al incidente.")
                .setPositiveButton("Continuar") { _, _ ->
                    requestPermissionLauncher.launch(arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ))
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    @SuppressLint("MissingPermission") // Permisos verificados antes de solicitar la ubicación.
    private fun obtenerUbicacionYProcesar() {
        val contexto = context ?: return
        val boton = view?.findViewById<Button>(R.id.btnRegistrarReporte) ?: return
        boton.isEnabled = false
        val manager = contexto.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val fina = ContextCompat.checkSelfPermission(
            contexto, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val proveedores = if (fina) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val proveedor = proveedores.firstOrNull { manager.isProviderEnabled(it) }
            val posicion = if (proveedor == null) null else withTimeoutOrNull(15000) {
                suspendCancellableCoroutine<Location?> { continuacion ->
                    val cancelacion = CancellationSignal()
                    continuacion.invokeOnCancellation { cancelacion.cancel() }
                    try {
                        LocationManagerCompat.getCurrentLocation(
                            manager, proveedor, cancelacion, ContextCompat.getMainExecutor(contexto)
                        ) { resultado -> continuacion.resume(resultado) }
                    } catch (_: SecurityException) {
                        continuacion.resume(null)
                    }
                }
            }
            if (posicion == null) {
                boton.isEnabled = true
                mostrarError("Activa la ubicación e inténtalo de nuevo.")
            } else {
                ubicacion = posicion
                ultimaUbicacionTexto = "%.4f, %.4f".format(posicion.latitude, posicion.longitude)
                tvUbicacionAuto.text = ultimaUbicacionTexto
                procesarGuardadoReporte()
            }
        }
    }

    // Guardar o actualizar reporte
    private fun procesarGuardadoReporte() {

        val swPersonasVulnerables =
            view?.findViewById<Switch>(R.id.swPersonasVulnerables)

        val etDescripcion =
            view?.findViewById<EditText>(R.id.etDescripcion)

        val btnRegistrar =
            view?.findViewById<Button>(R.id.btnRegistrarReporte)
        val btnFoto = view?.findViewById<Button>(R.id.btnFotoReporte)

        val usuario = (requireActivity() as MainActivity).usuario
        val usuarioId = usuario.id

        val categoria = tipoSeleccionado ?: return
        val tipo = categoria.text.toString()
        val categoriaId = categoria.tag as Int
        val gravedad = gravedadSeleccionada!!.text.toString()

        val vulnerables =
            swPersonasVulnerables?.isChecked ?: false

        val descripcion =
            etDescripcion?.text.toString().trim()

        val idEdicion = reporteIdEdicion

        if (idEdicion != null) {

            btnRegistrar?.isEnabled = false
            btnFoto?.isEnabled = false

            reporteViewModel.actualizarReporteBorrador(
                reporteId = idEdicion,
                tipoIncidente = tipo,
                categoriaId = categoriaId,
                gravedad = gravedad,
                personasVulnerables = vulnerables,
                descripcion = descripcion,
                fotoLocal = fotoCapturada?.path
            ) { exitoso ->

                btnRegistrar?.isEnabled = true
                btnFoto?.isEnabled = true

                if (exitoso) {
                    fotoCapturada = null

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
            val gps = ubicacion ?: return
            val foto = fotoCapturada ?: return
            val reporte = Reporte(
                tipoIncidente = tipo,
                categoriaId = categoriaId,
                gravedad = gravedad,
                personasVulnerables = vulnerables,
                descripcion = descripcion,
                fechaRegistro = System.currentTimeMillis(),
                usuarioId = usuarioId,
                // Datos del ciudadano
                nombreUsuario = usuario.nombre,
                telefonoUsuario = usuario.telefono,
                codigoComuna = usuario.codigoComuna,
                // Estado y ubicación
                estadoSincronizacion = "PENDIENTE_ENVIO",
                latitud = gps.latitude,
                longitud = gps.longitude,
                ubicacionTexto = ultimaUbicacionTexto,
                // Identificación y fotografía
                uuid = UUID.randomUUID().toString(),
                fotoLocal = foto.path
            )

            btnFoto?.isEnabled = false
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

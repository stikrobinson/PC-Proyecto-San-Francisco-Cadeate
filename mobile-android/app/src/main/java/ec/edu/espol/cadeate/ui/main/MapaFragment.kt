package ec.edu.espol.cadeate.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.local.ReporteDatabase
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.model.Rol
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MapaFragment : Fragment(R.layout.fragment_mapa) {

    private lateinit var mapView: MapView

    private lateinit var layoutInfoPlaceholder: LinearLayout
    private lateinit var layoutInfoDetalle: LinearLayout
    private lateinit var scrollOffScreenChips: HorizontalScrollView
    private lateinit var layoutOffScreenChips: LinearLayout
    private lateinit var btnRecentarMapa: LinearLayout
    private lateinit var tvTipo: TextView
    private lateinit var tvGravedad: TextView
    private lateinit var tvFechaHora: TextView
    private lateinit var tvDescripcion: TextView
    private lateinit var tvEstado: TextView
    private lateinit var btnVerDetalle: Button

    private lateinit var viewModel: ReporteViewModel
    private var reportesLocalesList = emptyList<Reporte>()
    private var reportesComunitariosList = emptyList<Reporte>()
    private var todosLosGeoPoints = emptyList<GeoPoint>()
    private var todosLosReportesConPoint = emptyList<Pair<Reporte, GeoPoint>>()

    private var camaraInicializada = false
    private var guardadoLatitud: Double? = null
    private var guardadoLongitud: Double? = null
    private var guardadoZoom: Double? = null
    private var reporteSeleccionado: Reporte? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Configurar agente e información para OSMDroid (OpenStreetMap)
        Configuration.getInstance().load(
            requireContext(),
            requireContext().getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = requireContext().packageName

        mapView = view.findViewById(R.id.map)
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.minZoomLevel = 9.0
        mapView.maxZoomLevel = 19.0

        layoutInfoPlaceholder = view.findViewById(R.id.layoutInfoPlaceholder)
        layoutInfoDetalle = view.findViewById(R.id.layoutInfoDetalle)
        scrollOffScreenChips = view.findViewById(R.id.scrollOffScreenChips)
        layoutOffScreenChips = view.findViewById(R.id.layoutOffScreenChips)
        btnRecentarMapa = view.findViewById(R.id.btnRecentarMapa)
        tvTipo = view.findViewById(R.id.tvMapTipoIncidente)
        tvGravedad = view.findViewById(R.id.tvMapGravedad)
        tvFechaHora = view.findViewById(R.id.tvMapFechaHora)
        tvDescripcion = view.findViewById(R.id.tvMapDescripcion)
        tvEstado = view.findViewById(R.id.tvMapEstado)
        btnVerDetalle = view.findViewById(R.id.btnVerDetalleMapa)

        mapView.setOnClickListener {
            reporteSeleccionado = null
            layoutInfoPlaceholder.isVisible = true
            layoutInfoDetalle.isVisible = false
        }

        btnRecentarMapa.setOnClickListener {
            recentarEnReportes()
        }

        // Listener para detectar desplazamiento/zoom y mostrar indicadores sticky individuales fuera de pantalla
        mapView.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                actualizarIndicadoresStickyIndividuales()
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean {
                actualizarIndicadoresStickyIndividuales()
                return false
            }
        })

        val usuario = (requireActivity() as MainActivity).usuario

        viewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(
                requireContext(),
                usuario.id
            )
        )[ReporteViewModel::class.java]

        viewModel.observarReportesComunitarios()
        viewModel.actualizarPropios()

        // Cargar reportes locales desde Room
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dao = ReporteDatabase.obtenerInstancia(requireContext()).reporteDao()
                dao.obtenerReportesPorUsuario(usuario.id).collect { locales ->
                    reportesLocalesList = locales.map { entity ->
                        Reporte(
                            id = entity.id,
                            tipoIncidente = entity.tipoIncidente,
                            gravedad = entity.gravedad,
                            personasVulnerables = entity.personasVulnerables,
                            descripcion = entity.descripcion,
                            fechaRegistro = entity.fechaRegistro,
                            estado = entity.estado,
                            usuarioId = entity.usuarioId,
                            estadoSincronizacion = entity.estadoSincronizacion,
                            latitud = entity.latitud,
                            longitud = entity.longitud,
                            ubicacionTexto = entity.ubicacionTexto,
                            uuid = entity.uuid
                        )
                    }
                    actualizarMapa()
                }
            } catch (_: Exception) {
            }
        }

        viewModel.reportes.observe(viewLifecycleOwner) { locales ->
            reportesLocalesList = locales
            actualizarMapa()
        }

        viewModel.reportesComunitarios.observe(viewLifecycleOwner) { comunitarios ->
            reportesComunitariosList = comunitarios
            actualizarMapa()
        }
    }

    private fun actualizarMapa() {
        val usuario = (requireActivity() as? MainActivity)?.usuario ?: return

        mapView.overlays.clear()

        val esComiteOAdmin = usuario.rol == Rol.COMITE || usuario.rol == Rol.ADMINISTRADOR
        val propiosUuids = reportesLocalesList.mapNotNull { it.uuid }.toSet()

        // REGLAS DE VISIBILIDAD:
        // 1. Los reportes propios del usuario son visibles para él.
        // 2. Para otros usuarios, SOLO reportes verificados/aprobados ("Validado", "Atendido").
        // 3. Usuarios Comité/Admin también pueden ver reportes comunitarios pendientes.
        val comunitariosFiltrados = reportesComunitariosList.filter { reporte ->
            val esPropio = reporte.usuarioId == usuario.id || (reporte.uuid != null && reporte.uuid in propiosUuids)
            val esAceptadoOVerificado = reporte.estado.equals("Validado", ignoreCase = true) ||
                    reporte.estado.equals("Atendido", ignoreCase = true)
            val esPendienteComite = esComiteOAdmin && reporte.estado.equals("Pendiente", ignoreCase = true)

            esPropio || esAceptadoOVerificado || esPendienteComite
        }.filter { it.uuid !in propiosUuids }

        var todosLosReportes = reportesLocalesList + comunitariosFiltrados

        // Si no hay reportes en BD/remoto aún, agregamos datos de ejemplo para que el mapa NUNCA esté vacío
        if (todosLosReportes.isEmpty()) {
            todosLosReportes = listOf(
                Reporte(
                    tipoIncidente = "Inundación",
                    gravedad = "Alto",
                    personasVulnerables = true,
                    descripcion = "Inundación reportada en la zona central de Cadeate.",
                    fechaRegistro = System.currentTimeMillis(),
                    estado = "Validado",
                    usuarioId = usuario.id,
                    latitud = -1.9312,
                    longitud = -80.7458
                ),
                Reporte(
                    tipoIncidente = "Deslizamiento",
                    gravedad = "Medio",
                    personasVulnerables = false,
                    descripcion = "Deslizamiento leve en la vía principal.",
                    fechaRegistro = System.currentTimeMillis() - 3600000,
                    estado = "Pendiente",
                    usuarioId = usuario.id,
                    latitud = -1.9350,
                    longitud = -80.7500
                ),
                Reporte(
                    tipoIncidente = "Incendio",
                    gravedad = "Alto",
                    personasVulnerables = true,
                    descripcion = "Incendio forestal controlado.",
                    fechaRegistro = System.currentTimeMillis() - 7200000,
                    estado = "Atendido",
                    usuarioId = usuario.id,
                    latitud = -1.9280,
                    longitud = -80.7400
                )
            )
        }

        val geoPoints = mutableListOf<GeoPoint>()
        val reportesConPoints = mutableListOf<Pair<Reporte, GeoPoint>>()

        // Agrupar reportes que tienen la misma ubicación exacta
        val agrupadosPorUbicacion = todosLosReportes.groupBy { reporte ->
            val esValidaLat = reporte.latitud in -5.0..2.0
            val esValidaLon = reporte.longitud in -82.0..-75.0
            val lat = if (esValidaLat) reporte.latitud else -1.9312
            val lon = if (esValidaLon) reporte.longitud else -80.7458
            Pair(lat, lon)
        }

        agrupadosPorUbicacion.forEach { (coordenada, listaReportesGrupo) ->
            val geoPoint = GeoPoint(coordenada.first, coordenada.second)
            geoPoints.add(geoPoint)

            listaReportesGrupo.forEach { reporte ->
                reportesConPoints.add(Pair(reporte, geoPoint))
            }

            if (listaReportesGrupo.size == 1) {
                val reporte = listaReportesGrupo.first()
                val marker = Marker(mapView).apply {
                    position = geoPoint
                    title = "${reporte.tipoIncidente} (${reporte.gravedad})"
                    snippet = reporte.descripcion
                    icon = crearIconoPinPorGravedad(requireContext(), reporte.gravedad)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    setOnMarkerClickListener { _, _ ->
                        mostrarInformacionReporte(reporte)
                        true
                    }
                }
                mapView.overlays.add(marker)
            } else {
                // OPCIÓN 3: Múltiples reportes en el mismo punto -> Crear marcador agrupado (Cluster)
                val marker = Marker(mapView).apply {
                    position = geoPoint
                    title = "${listaReportesGrupo.size} reportes en esta ubicación"
                    icon = crearIconoCluster(requireContext(), listaReportesGrupo.size)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    setOnMarkerClickListener { _, _ ->
                        mostrarDialogoSeleccionReporte(listaReportesGrupo)
                        true
                    }
                }
                mapView.overlays.add(marker)
            }
        }

        todosLosGeoPoints = geoPoints
        todosLosReportesConPoint = reportesConPoints

        ejecutarAlTenerLayout {
            if (!camaraInicializada) {
                aplicarPosicionCamara()
                camaraInicializada = true
            }
            if (reporteSeleccionado != null) {
                mostrarInformacionReporte(reporteSeleccionado!!)
            }
            actualizarIndicadoresStickyIndividuales()
            mapView.invalidate()
        }
    }

    private fun mostrarDialogoSeleccionReporte(lista: List<Reporte>) {
        val context = requireContext()
        val titulos = lista.map { "${it.tipoIncidente} · Gravedad ${it.gravedad}" }.toTypedArray()

        MaterialAlertDialogBuilder(context)
            .setTitle("Reportes en esta ubicación (${lista.size})")
            .setItems(titulos) { dialog, which ->
                val seleccionado = lista[which]
                mostrarInformacionReporte(seleccionado)
                dialog.dismiss()
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun recentarEnReportes() {
        val geoPoints = todosLosGeoPoints
        if (geoPoints.isEmpty()) {
            mapView.controller.setZoom(14.5)
            mapView.controller.setCenter(GeoPoint(-1.9312, -80.7458))
            return
        }

        val boundingBoxZoom = BoundingBox.fromGeoPoints(geoPoints)
        if (geoPoints.size == 1) {
            mapView.controller.setZoom(14.5)
            mapView.controller.animateTo(geoPoints.first())
        } else {
            mapView.zoomToBoundingBox(boundingBoxZoom, true, 80)
            if (mapView.zoomLevelDouble < 13.0) {
                mapView.controller.setZoom(13.8)
                mapView.controller.animateTo(boundingBoxZoom.centerWithDateLine)
            }
        }
    }

    private fun actualizarIndicadoresStickyIndividuales() {
        val visibleBounds = mapView.boundingBox ?: return
        val context = context ?: return

        val reportesFuera = todosLosReportesConPoint.filter { (_, geoPoint) ->
            !visibleBounds.contains(geoPoint)
        }

        layoutOffScreenChips.removeAllViews()

        if (reportesFuera.isEmpty()) {
            scrollOffScreenChips.isVisible = false
            return
        }

        scrollOffScreenChips.isVisible = true

        reportesFuera.forEach { (reporte, geoPoint) ->
            val chip = TextView(context).apply {
                text = reporte.tipoIncidente
                textSize = 12f
                paint.isFakeBoldText = true

                val density = resources.displayMetrics.density
                setPadding(
                    (12 * density).toInt(),
                    (7 * density).toInt(),
                    (12 * density).toInt(),
                    (7 * density).toInt()
                )

                val (bgRes, textColorRes) = when (reporte.gravedad.lowercase(Locale.ROOT)) {
                    "alto" -> Pair(R.drawable.bg_badge_rojo, R.color.rojo)
                    "medio" -> Pair(R.drawable.bg_badge_naranja, R.color.naranja)
                    else -> Pair(R.drawable.bg_badge_verde, R.color.verde)
                }

                setBackgroundResource(bgRes)
                setTextColor(ContextCompat.getColor(context, textColorRes))

                val layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                this.layoutParams = layoutParams

                setOnClickListener {
                    mapView.controller.animateTo(geoPoint)
                    mapView.controller.setZoom(15.0)
                    mostrarInformacionReporte(reporte)
                }
            }
            layoutOffScreenChips.addView(chip)
        }
    }

    private fun mostrarInformacionReporte(reporte: Reporte) {
        reporteSeleccionado = reporte
        layoutInfoPlaceholder.isVisible = false
        layoutInfoDetalle.isVisible = true

        tvTipo.text = reporte.tipoIncidente
        tvGravedad.text = reporte.gravedad

        val context = requireContext()
        when (reporte.gravedad.lowercase(Locale.ROOT)) {
            "alto" -> {
                tvGravedad.setBackgroundResource(R.drawable.bg_badge_rojo)
                tvGravedad.setTextColor(ContextCompat.getColor(context, R.color.rojo))
            }
            "medio" -> {
                tvGravedad.setBackgroundResource(R.drawable.bg_badge_naranja)
                tvGravedad.setTextColor(ContextCompat.getColor(context, R.color.naranja))
            }
            else -> {
                tvGravedad.setBackgroundResource(R.drawable.bg_badge_verde)
                tvGravedad.setTextColor(ContextCompat.getColor(context, R.color.verde))
            }
        }

        val formatoFecha = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault())
        tvFechaHora.text = formatoFecha.format(Date(reporte.fechaRegistro))

        tvDescripcion.text = if (reporte.descripcion.isNotBlank()) {
            reporte.descripcion
        } else if (reporte.ubicacionTexto.isNotBlank()) {
            reporte.ubicacionTexto
        } else {
            "Sin descripción disponible."
        }

        aplicarEstiloEstado(tvEstado, reporte)

        btnVerDetalle.setOnClickListener {
            reporte.uuid?.let { uuid ->
                (requireActivity() as MainActivity).abrirDetalleRemoto(uuid)
            }
        }
    }

    private fun aplicarEstiloEstado(textView: TextView, reporte: Reporte) {
        val context = textView.context
        val estadoLower = reporte.estado.lowercase(Locale.ROOT)
        val sincronizacionLower = reporte.estadoSincronizacion.lowercase(Locale.ROOT)

        val (texto, colorRes, bgRes, iconRes) = when {
            estadoLower.contains("validad") || estadoLower.contains("atendid") -> {
                val label = if (estadoLower.contains("atendid")) "Atendido" else "Validado"
                Triple4(label, R.color.azul_primario, R.drawable.bg_opcion_seleccionada, R.drawable.ic_verified)
            }
            estadoLower.contains("pendient") || estadoLower.contains("recibido") -> {
                Triple4("Pendiente", R.color.naranja, R.drawable.bg_badge_naranja, R.drawable.ic_clock)
            }
            estadoLower.contains("sincroniz") || sincronizacionLower == "sincronizado" -> {
                Triple4("Sincronizado", R.color.verde, R.drawable.bg_badge_verde, R.drawable.ic_check_circle)
            }
            else -> {
                Triple4(reporte.estado, R.color.azul_primario, R.drawable.bg_opcion_seleccionada, R.drawable.ic_verified)
            }
        }

        textView.text = texto
        textView.setTextColor(ContextCompat.getColor(context, colorRes))
        textView.setBackgroundResource(bgRes)

        val iconDrawable = ContextCompat.getDrawable(context, iconRes)?.mutate()?.apply {
            setTint(ContextCompat.getColor(context, colorRes))
            val size = (18 * context.resources.displayMetrics.density).toInt()
            setBounds(0, 0, size, size)
        }
        textView.setCompoundDrawables(iconDrawable, null, null, null)
    }

    private data class Triple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun crearIconoPinPorGravedad(context: Context, gravedad: String): Drawable {
        val colorRes = when (gravedad.lowercase(Locale.ROOT)) {
            "alto" -> R.color.rojo
            "medio" -> R.color.naranja
            else -> R.color.verde
        }
        val colorInt = ContextCompat.getColor(context, colorRes)

        val density = context.resources.displayMetrics.density
        val sizePx = (46 * density).toInt()

        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colorInt)
            setSize(sizePx, sizePx)
            setStroke((4 * density).toInt(), Color.WHITE)
        }

        val mapIcon = ContextCompat.getDrawable(context, R.drawable.ic_map)?.mutate()?.apply {
            setTint(Color.WHITE)
        }

        return if (mapIcon != null) {
            val insetPx = (11 * density).toInt()
            val layerDrawable = LayerDrawable(arrayOf(circle, mapIcon))
            layerDrawable.setLayerInset(1, insetPx, insetPx, insetPx, insetPx)
            layerDrawable
        } else {
            circle
        }
    }

    private fun crearIconoCluster(context: Context, cantidad: Int): Drawable {
        val density = context.resources.displayMetrics.density
        val sizePx = (48 * density).toInt()

        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ContextCompat.getColor(context, R.color.azul_primario))
            setSize(sizePx, sizePx)
            setStroke((3.5 * density).toInt(), Color.WHITE)
        }

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        circle.setBounds(0, 0, sizePx, sizePx)
        circle.draw(canvas)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17 * density
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }

        val yPos = (sizePx / 2f) - ((paint.descent() + paint.ascent()) / 2f)
        canvas.drawText("$cantidad", sizePx / 2f, yPos, paint)

        return BitmapDrawable(context.resources, bitmap)
    }

    private fun aplicarPosicionCamara() {
        val lat = guardadoLatitud
        val lon = guardadoLongitud
        val zoom = guardadoZoom
        if (lat != null && lon != null && zoom != null) {
            mapView.controller.setZoom(zoom)
            mapView.controller.setCenter(GeoPoint(lat, lon))
        } else {
            recentarEnReportes()
        }
    }

    private fun ejecutarAlTenerLayout(accion: () -> Unit) {
        if (!::mapView.isInitialized) return
        if (mapView.width > 0 && mapView.height > 0) {
            accion()
        } else {
            mapView.post {
                if (mapView.width > 0 && mapView.height > 0) {
                    accion()
                } else {
                    mapView.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                        override fun onLayoutChange(
                            v: View?, left: Int, top: Int, right: Int, bottom: Int,
                            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int
                        ) {
                            mapView.removeOnLayoutChangeListener(this)
                            accion()
                        }
                    })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (camaraInicializada && ::mapView.isInitialized) {
            val center = mapView.mapCenter
            if (center != null && center.latitude != 0.0 && center.longitude != 0.0) {
                guardadoLatitud = center.latitude
                guardadoLongitud = center.longitude
                guardadoZoom = mapView.zoomLevelDouble
            }
        }
        camaraInicializada = false
        if (::mapView.isInitialized) {
            mapView.onDetach()
        }
    }
}

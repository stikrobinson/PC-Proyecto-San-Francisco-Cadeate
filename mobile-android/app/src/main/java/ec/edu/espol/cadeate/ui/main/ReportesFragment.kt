package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.domain.model.Reporte
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportesFragment : Fragment(R.layout.fragment_reportes) {

    private lateinit var reporteViewModel: ReporteViewModel
    private lateinit var contenedorReportes: LinearLayout
    private lateinit var tvCantidad: TextView
    private lateinit var tvSinReportes: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val usuarioId = (requireActivity() as MainActivity).usuario.id

        reporteViewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(requireContext(), usuarioId)
        )[ReporteViewModel::class.java]

        contenedorReportes = view.findViewById(R.id.llListaReportes)
        tvCantidad = view.findViewById(R.id.tvCantidadReportes)
        tvSinReportes = view.findViewById(R.id.tvSinReportes)

        reporteViewModel.reportes.observe(viewLifecycleOwner) { reportes ->
            mostrarReportes(reportes)
        }

        reporteViewModel.cantidadReportes.observe(viewLifecycleOwner) { cantidad ->
            tvCantidad.text = "$cantidad reportes registrados"
        }
    }

    private fun mostrarReportes(reportes: List<Reporte>) {

        contenedorReportes.removeAllViews()

        tvSinReportes.visibility =
            if (reportes.isEmpty()) View.VISIBLE else View.GONE

        reportes.forEach { reporte ->
            contenedorReportes.addView(crearTarjeta(reporte))
        }
    }

    private fun crearTarjeta(reporte: Reporte): LinearLayout {

        val contexto = requireContext()

        val tarjeta = LinearLayout(contexto).apply {
            orientation = LinearLayout.VERTICAL

            setOnClickListener {
                (requireActivity() as MainActivity).abrirDetalleReporte(reporte.id)
            }

            setPadding(36, 36, 36, 36)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 28f
            }
            elevation = 5f

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 36
            }
        }

        val titulo = TextView(contexto).apply {
            text = reporte.tipoIncidente
            textSize = 20f
            setTextColor(ContextCompat.getColor(contexto, R.color.texto))
            setTypeface(null, Typeface.BOLD)
        }

        val formatoFecha = SimpleDateFormat(
            "dd/MM/yyyy · HH:mm",
            Locale.getDefault()
        )

        val fecha = TextView(contexto).apply {
            text = formatoFecha.format(Date(reporte.fechaRegistro))
            textSize = 16f
            setTextColor(
                ContextCompat.getColor(contexto, R.color.texto_secundario)
            )
            setPadding(0, 20, 0, 24)
        }

        val filaEtiquetas = LinearLayout(contexto).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val (colorGravedad, fondoGravedad) = when (
            reporte.gravedad.lowercase(Locale.ROOT)
        ) {
            "alto" -> Pair(R.color.rojo, R.color.rojo_claro)
            "medio" -> Pair(R.color.naranja, R.color.naranja_claro)
            else -> Pair(R.color.verde, R.color.verde_claro)
        }

        val etiquetaGravedad = crearEtiqueta(
            "Gravedad: ${reporte.gravedad}",
            colorGravedad,
            fondoGravedad
        )

        val etiquetaEstado = crearEtiqueta(
            "◷  ${reporte.estado}",
            R.color.naranja,
            R.color.naranja_claro
        )

        filaEtiquetas.addView(etiquetaGravedad)

        val espacio = View(contexto).apply {
            layoutParams = LinearLayout.LayoutParams(16, 1)
        }

        filaEtiquetas.addView(espacio)
        filaEtiquetas.addView(etiquetaEstado)

        tarjeta.addView(titulo)
        tarjeta.addView(fecha)
        tarjeta.addView(filaEtiquetas)

        if (reporte.descripcion.isNotBlank()) {
            val descripcion = TextView(contexto).apply {
                text = reporte.descripcion
                textSize = 14f
                setTextColor(
                    ContextCompat.getColor(contexto, R.color.texto_secundario)
                )
                setPadding(0, 24, 0, 0)
            }
            tarjeta.addView(descripcion)
        }

        if (reporte.personasVulnerables) {
            val vulnerables = TextView(contexto).apply {
                text = "Personas vulnerables reportadas"
                textSize = 14f
                setTextColor(
                    ContextCompat.getColor(contexto, R.color.rojo)
                )
                setPadding(0, 16, 0, 0)
            }
            tarjeta.addView(vulnerables)
        }

        return tarjeta
    }

    private fun crearEtiqueta(
        texto: String,
        colorTexto: Int,
        colorFondo: Int
    ): TextView {

        return TextView(requireContext()).apply {
            this.text = texto
            textSize = 14f
            setTextColor(ContextCompat.getColor(requireContext(), colorTexto))
            setPadding(20, 20, 20, 20)

            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(requireContext(), colorFondo))
                cornerRadius = 24f
            }
        }
    }
}

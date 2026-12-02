
package ec.edu.espol.cadeate.ui.main

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.domain.model.Reporte
import java.text.DateFormat
import java.util.Date

class PendientesFragment : Fragment(R.layout.fragment_pendientes) {

    override fun onResume() {
        super.onResume()

        val vista = view ?: return
        val main = requireActivity() as MainActivity
        val incidentes = IncidentesRepository(main.api)

        val cantidad = vista.findViewById<TextView>(R.id.tvCantidadReportes)
        val lista = vista.findViewById<LinearLayout>(R.id.llListaReportes)
        val sinReportes = vista.findViewById<TextView>(R.id.tvSinReportes)

        cantidad.setText(R.string.cargando_reportes)
        lista.removeAllViews()
        sinReportes.visibility = View.GONE

        operarApi({ incidentes.pendientes() }) { reportes ->

            lista.removeAllViews()

            cantidad.text = resources.getQuantityString(
                R.plurals.reportes_por_revisar,
                reportes.size,
                reportes.size
            )

            if (reportes.isEmpty()) {
                sinReportes.visibility = View.VISIBLE
            } else {
                sinReportes.visibility = View.GONE

                reportes.forEach { reporte ->
                    lista.addView(crearTarjeta(reporte, main))
                }
            }
        }
    }

    private fun crearTarjeta(
        reporte: Reporte,
        main: MainActivity
    ): LinearLayout {

        val tarjeta = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))

            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(220, 225, 232))
            }

            elevation = dp(3).toFloat()
            isClickable = true
            isFocusable = true

            setOnClickListener {
                reporte.uuid?.let(main::abrirDetalleRemoto)
            }
        }

        val encabezado = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val titulo = TextView(requireContext()).apply {
            text = reporte.tipoIncidente
            textSize = 18f
            setTextColor(Color.rgb(22, 39, 62))
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val gravedad = TextView(requireContext()).apply {
            text = reporte.gravedad
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(10), dp(6), dp(10), dp(6))

            val colorFondo = when (reporte.gravedad.lowercase()) {
                "alto" -> Color.rgb(255, 220, 220)
                "medio" -> Color.rgb(255, 237, 204)
                else -> Color.rgb(218, 242, 225)
            }

            val colorTexto = when (reporte.gravedad.lowercase()) {
                "alto" -> Color.rgb(170, 35, 35)
                "medio" -> Color.rgb(160, 95, 0)
                else -> Color.rgb(30, 120, 70)
            }

            setTextColor(colorTexto)

            background = GradientDrawable().apply {
                setColor(colorFondo)
                cornerRadius = dp(20).toFloat()
            }
        }

        encabezado.addView(titulo)
        encabezado.addView(gravedad)
        tarjeta.addView(encabezado)

        val ubicacion = reporte.ubicacionTexto.ifBlank {
            if (reporte.latitud != 0.0 || reporte.longitud != 0.0) {
                "%.5f, %.5f".format(reporte.latitud, reporte.longitud)
            } else {
                "Ubicación no disponible"
            }
        }

        tarjeta.addView(crearTexto(
            "📍 $ubicacion",
            14f,
            Color.rgb(91, 110, 132)
        ))

        val fecha = DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT
        ).format(Date(reporte.fechaRegistro))

        tarjeta.addView(crearTexto(
            "Fecha: $fecha",
            13f,
            Color.rgb(110, 120, 135)
        ))

        tarjeta.addView(crearTexto(
            "Ver detalle del incidente  →",
            14f,
            Color.rgb(0, 91, 153),
            true
        ))

        val parametros = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(14)
        }

        tarjeta.layoutParams = parametros

        return tarjeta
    }

    private fun crearTexto(
        contenido: String,
        tamano: Float,
        color: Int,
        negrita: Boolean = false
    ): TextView {
        return TextView(requireContext()).apply {
            text = contenido
            textSize = tamano
            setTextColor(color)

            if (negrita) {
                setTypeface(null, Typeface.BOLD)
            }

            setPadding(0, dp(8), 0, 0)
        }
    }

    private fun dp(valor: Int): Int {
        return (valor * resources.displayMetrics.density).toInt()
    }
}

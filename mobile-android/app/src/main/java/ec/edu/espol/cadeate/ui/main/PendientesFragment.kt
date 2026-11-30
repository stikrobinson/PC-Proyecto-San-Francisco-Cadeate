package ec.edu.espol.cadeate.ui.main

import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.IncidentesRepository

class PendientesFragment : Fragment(R.layout.fragment_reportes) {
    override fun onResume() {
        super.onResume()
        val vista = view ?: return
        val main = requireActivity() as MainActivity
        val incidentes = IncidentesRepository(main.api)
        val cantidad = vista.findViewById<TextView>(R.id.tvCantidadReportes)
        val lista = vista.findViewById<LinearLayout>(R.id.llListaReportes)
        cantidad.setText(R.string.cargando_reportes)
        operarApi({ incidentes.pendientes() }) { reportes ->
            lista.removeAllViews()
            cantidad.text = resources.getQuantityString(
                R.plurals.reportes_por_revisar, reportes.size, reportes.size
            )
            reportes.forEach { reporte ->
                val fila = Button(requireContext()).apply {
                    text = getString(R.string.fila_incidente, reporte.tipoIncidente, reporte.gravedad)
                    setOnClickListener { reporte.uuid?.let(main::abrirDetalleRemoto) }
                }
                lista.addView(fila)
            }
        }
    }
}

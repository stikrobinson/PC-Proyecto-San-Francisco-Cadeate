package ec.edu.espol.cadeate.ui.main

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import ec.edu.espol.cadeate.R
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetalleReporteFragment : Fragment(R.layout.fragment_detalle_reporte) {

    companion object {
        private const val ARG_REPORTE_ID = "reporte_id"

        fun nueva(reporteId: Int): DetalleReporteFragment {
            return DetalleReporteFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_REPORTE_ID, reporteId)
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val reporteId = requireArguments().getInt(ARG_REPORTE_ID)
        val usuarioId = (requireActivity() as MainActivity).usuario.id

        val tvTipo = view.findViewById<TextView>(R.id.tvDetalleTipo)
        val tvFecha = view.findViewById<TextView>(R.id.tvDetalleFecha)
        val tvGravedad = view.findViewById<TextView>(R.id.tvDetalleGravedad)
        val tvEstado = view.findViewById<TextView>(R.id.tvDetalleEstado)
        val tvDescripcion = view.findViewById<TextView>(R.id.tvDetalleDescripcion)
        val tvVulnerables = view.findViewById<TextView>(R.id.tvDetalleVulnerables)

        val database = ec.edu.espol.cadeate.data.local.ReporteDatabase
            .obtenerInstancia(requireContext())

        val repository = ec.edu.espol.cadeate.data.repository.ReporteRepositoryImpl(
            database.reporteDao()
        )

        viewLifecycleOwner.lifecycleScope.launch {
            val reporte = repository.obtenerReportePorId(reporteId, usuarioId)

            if (reporte != null) {
                tvTipo.text = reporte.tipoIncidente
                tvFecha.text = SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale.getDefault()
                ).format(Date(reporte.fechaRegistro))
                tvGravedad.text = reporte.gravedad
                tvEstado.text = reporte.estado
                tvDescripcion.text = reporte.descripcion
                tvVulnerables.text =
                    if (reporte.personasVulnerables) "Sí" else "No"
            } else {
                tvTipo.text = "No se encontró el reporte"
            }
        }
    }
}

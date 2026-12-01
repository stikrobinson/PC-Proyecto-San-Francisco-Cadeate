
package ec.edu.espol.cadeate.ui.main

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.R
import androidx.lifecycle.Observer
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

class MapaFragment : Fragment(R.layout.fragment_mapa) {

    private lateinit var listaReportes: LinearLayout
    private lateinit var cantidadReportes: TextView
    private lateinit var mensajeVacio: TextView

    private lateinit var viewModel: ReporteViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        listaReportes = view.findViewById(R.id.llListaReportesComunidad)
        cantidadReportes = view.findViewById(R.id.tvCantidadReportesComunidad)
        mensajeVacio = view.findViewById(R.id.tvSinReportesComunidad)

        val usuario = (requireActivity() as MainActivity).usuario

        viewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(
                requireContext(),
                usuario.id
            )
        )[ReporteViewModel::class.java]

        viewModel.observarReportesComunitarios()

        viewModel.reportesComunitarios.observe(viewLifecycleOwner, Observer { reportes ->

            listaReportes.removeAllViews()

            cantidadReportes.text =
                "${reportes.size} reportes registrados en tu comunidad"

            mensajeVacio.visibility =
                if (reportes.isEmpty()) View.VISIBLE else View.GONE

            reportes.forEach { reporte ->

                val tarjeta = TextView(requireContext()).apply {
                    text = """
                ${reporte.tipoIncidente}
                ${reporte.descripcion}

                ${reporte.estado} · ${reporte.gravedad}
            """.trimIndent()

                    textSize = 16f
                    setTextColor(resources.getColor(R.color.texto, null))
                    setPadding(32, 28, 32, 28)
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = 28f
                    }
                    elevation = 5f
                    setOnClickListener {
                        reporte.uuid?.let((requireActivity() as MainActivity)::abrirDetalleRemoto)
                    }
                }

                val parametros = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 24
                }

                listaReportes.addView(tarjeta, parametros)
            }
        })
    }
}

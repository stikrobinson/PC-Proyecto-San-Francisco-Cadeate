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
import androidx.core.content.ContextCompat
import android.net.Uri
import android.widget.ImageView
import java.io.File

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
        val ivFoto = view.findViewById<ImageView>(R.id.ivDetalleFoto)
        val tvTipo = view.findViewById<TextView>(R.id.tvDetalleTipo)
        val tvFecha = view.findViewById<TextView>(R.id.tvDetalleFecha)
        val tvUbicacion = view.findViewById<TextView>(R.id.tvDetalleUbicacion)
        val flexEtiquetas = view.findViewById<
                com.google.android.flexbox.FlexboxLayout
                >(R.id.flexDetalleEtiquetas)
        val tvDescripcion = view.findViewById<TextView>(R.id.tvDetalleDescripcion)
        val tvVulnerables = view.findViewById<TextView>(R.id.tvDetalleVulnerables)

        val tvNombreUsuario = view.findViewById<TextView>(
            R.id.tvDetalleNombreUsuario
        )

        val tvTelefonoUsuario = view.findViewById<TextView>(
            R.id.tvDetalleTelefonoUsuario
        )

        val tvCodigoComuna = view.findViewById<TextView>(
            R.id.tvDetalleCodigoComuna
        )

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
                    "dd/MM/yyyy · HH:mm",
                    Locale.getDefault()
                ).format(Date(reporte.fechaRegistro))

                tvUbicacion.text = if (reporte.ubicacionTexto.isNotBlank()) {
                    reporte.ubicacionTexto
                } else {
                    "Comuna San Francisco de Cadeate (%.4f, %.4f)".format(reporte.latitud, reporte.longitud)
                }
                // Mostrar fotografía guardada localmente
                val archivoFoto = reporte.fotoLocal?.let(::File)

                if (archivoFoto != null && archivoFoto.isFile) {
                    ivFoto.setImageURI(Uri.fromFile(archivoFoto))
                    ivFoto.visibility = View.VISIBLE
                } else {
                    ivFoto.visibility = View.GONE
                }

                flexEtiquetas.removeAllViews()

                // Etiqueta de gravedad
                val (colorGravedad, fondoGravedad) = when (
                    reporte.gravedad.lowercase(Locale.ROOT)
                ) {
                    "alto" -> Pair(R.color.rojo, R.color.rojo_claro)
                    "medio" -> Pair(R.color.naranja, R.color.naranja_claro)
                    else -> Pair(R.color.verde, R.color.verde_claro)
                }

                agregarEtiqueta(
                    flexEtiquetas,
                    "Gravedad: ${reporte.gravedad}",
                    colorGravedad,
                    fondoGravedad
                )

                // Etiqueta del estado del reporte
                val (textoEstado, colorEstado, fondoEstado) = when (reporte.estado) {
                    "Pendiente" -> Triple("Por revisar", R.color.naranja, R.color.naranja_claro)
                    "En revisión" -> Triple("En revisión", R.color.azul_primario, R.color.azul_claro)
                    "Validado" -> Triple("Reporte confirmado", R.color.verde, R.color.verde_claro)
                    "Rechazado" -> Triple("No aceptado", R.color.rojo, R.color.rojo_claro)
                    else -> Triple(reporte.estado, R.color.texto_secundario, R.color.borde_campo)
                }

                agregarEtiqueta(
                    flexEtiquetas,
                    textoEstado,
                    colorEstado,
                    fondoEstado
                )

                // Etiqueta del estado de envío
                // Etiqueta del estado de envío
                val (textoEnvio, colorEnvio, fondoEnvio) =
                    when (reporte.estadoSincronizacion) {
                        "BORRADOR" -> Triple(
                            "Guardado en este celular",
                            R.color.azul_primario,
                            R.color.azul_claro
                        )
                        "PENDIENTE_ENVIO" -> Triple(
                            "Pendiente de envío",
                            R.color.naranja,
                            R.color.naranja_claro
                        )
                        "ENVIANDO" -> Triple(
                            "Enviando reporte...",
                            R.color.naranja,
                            R.color.naranja_claro
                        )
                        "SINCRONIZADO" -> Triple(
                            "Recibido por la parroquia",
                            R.color.verde,
                            R.color.verde_claro
                        )
                        "ERROR_ENVIO" -> Triple(
                            "No se pudo enviar",
                            R.color.rojo,
                            R.color.rojo_claro
                        )
                        else -> Triple(
                            "Estado desconocido",
                            R.color.texto_secundario,
                            R.color.borde_campo
                        )
                    }
                agregarEtiqueta(
                    flexEtiquetas,
                    textoEnvio,
                    colorEnvio,
                    fondoEnvio
                )
                tvDescripcion.text = reporte.descripcion
                tvVulnerables.text =
                    if (reporte.personasVulnerables) "Sí" else "No"

                tvNombreUsuario.text =
                    reporte.nombreUsuario.ifBlank { "No disponible" }

                tvTelefonoUsuario.text =
                    reporte.telefonoUsuario.ifBlank { "No disponible" }

                tvCodigoComuna.text =
                    reporte.codigoComuna.ifBlank { "No disponible" }

            } else {
                tvTipo.text = "No se encontró el reporte"
            }
        }
    }

    private fun agregarEtiqueta(
        contenedor: com.google.android.flexbox.FlexboxLayout,
        texto: String,
        colorTexto: Int,
        colorFondo: Int
    ) {
        val etiqueta = TextView(requireContext()).apply {
            text = texto
            textSize = 14f
            setTextColor(ContextCompat.getColor(requireContext(), colorTexto))
            setPadding(20, 14, 20, 14)

            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(ContextCompat.getColor(requireContext(), colorFondo))
                cornerRadius = 24f
            }
        }

        val parametros =
            com.google.android.flexbox.FlexboxLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 12, 12)
            }

        etiqueta.layoutParams = parametros
        contenedor.addView(etiqueta)
    }
}

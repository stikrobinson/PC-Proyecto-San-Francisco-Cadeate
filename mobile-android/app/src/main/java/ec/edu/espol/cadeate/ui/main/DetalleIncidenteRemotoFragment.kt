package ec.edu.espol.cadeate.ui.main

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.model.Rol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class DetalleIncidenteRemotoFragment : Fragment(R.layout.fragment_detalle_incidente_remoto) {
    private val uuid get() = requireNotNull(requireArguments().getString(ARG_UUID))

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = requireActivity() as MainActivity
        val repositorio = IncidentesRepository(main.api)
        operarApi({ repositorio.detalle(uuid) }) { reporte ->
            mostrar(view, reporte, main.usuario.rol, repositorio)
            if (reporte.tieneFoto) mostrarFoto(view, repositorio)
        }
    }

    private fun mostrar(view: View, reporte: Reporte, rol: Rol, repositorio: IncidentesRepository) {
        val fecha = DateFormat.getDateTimeInstance().format(Date(reporte.fechaRegistro))
        val ubicacion = reporte.ubicacionTexto.ifBlank {
            "%.5f, %.5f".format(reporte.latitud, reporte.longitud)
        }
        val resumen = getString(
            R.string.detalle_incidente_resumen,
            reporte.tipoIncidente, reporte.estado, reporte.gravedad, fecha
        )
        view.findViewById<TextView>(R.id.tvResumenIncidente).text = resumen
        view.findViewById<TextView>(R.id.tvUbicacionIncidente).text = ubicacion
        view.findViewById<TextView>(R.id.tvDescripcionIncidente).apply {
            text = reporte.descripcion
            visibility = if (reporte.descripcion.isBlank()) View.GONE else View.VISIBLE
        }
        view.findViewById<TextView>(R.id.tvVulnerablesIncidente).setText(
            if (reporte.personasVulnerables) R.string.incidente_afecta_vulnerables
            else R.string.incidente_sin_vulnerables
        )
        view.findViewById<Button>(R.id.btnCompartirIncidente).apply {
            visibility = if (reporte.estado in listOf("Validado", "Atendido")) View.VISIBLE else View.GONE
            setOnClickListener {
                val envio = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, resumen)
                startActivity(Intent.createChooser(envio, getString(R.string.compartir_incidente)))
            }
        }
        view.findViewById<Button>(R.id.btnModerarIncidente).apply {
            visibility = if (rol == Rol.COMITE && reporte.estado in listOf("Pendiente", "Validado")) {
                View.VISIBLE
            } else View.GONE
            setOnClickListener { dialogoModeracion(view, reporte, rol, repositorio) }
        }
    }

    private fun mostrarFoto(view: View, repositorio: IncidentesRepository) {
        operarApi({
            val datos = repositorio.foto(uuid)
            withContext(Dispatchers.Default) {
                val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(datos, 0, datos.size, opciones)
                opciones.inSampleSize = maxOf(1, maxOf(opciones.outWidth, opciones.outHeight) / 1000)
                opciones.inJustDecodeBounds = false
                BitmapFactory.decodeByteArray(datos, 0, datos.size, opciones)
            }
        }) { foto ->
            if (foto != null) view.findViewById<ImageView>(R.id.ivEvidenciaIncidente).apply {
                setImageBitmap(foto)
                visibility = View.VISIBLE
            }
        }
    }

    private fun dialogoModeracion(
        view: View, reporte: Reporte, rol: Rol, repositorio: IncidentesRepository
    ) {
        val estados = if (reporte.estado == "Pendiente") {
            listOf(null, "validado", "rechazado")
        } else listOf(null, "atendido")
        val etiquetas = if (reporte.estado == "Pendiente") {
            listOf("Conservar estado", "Validar", "Rechazar")
        } else listOf("Conservar estado", "Marcar como atendido")
        val niveles = listOf("Bajo", "Medio", "Alto")
        val panel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        val estado = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, etiquetas)
        }
        val gravedad = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, niveles)
            setSelection(niveles.indexOf(reporte.gravedad).coerceAtLeast(0))
        }
        panel.addView(estado)
        panel.addView(gravedad)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.moderar_incidente)
            .setView(panel)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                operarApi({
                    repositorio.moderar(uuid, estados[estado.selectedItemPosition], niveles[gravedad.selectedItemPosition])
                }) { actualizado -> mostrar(view, actualizado, rol, repositorio) }
            }.show()
    }

    companion object {
        private const val ARG_UUID = "uuid"

        fun nueva(uuid: String) = DetalleIncidenteRemotoFragment().apply {
            arguments = bundleOf(ARG_UUID to uuid)
        }
    }
}

package ec.edu.espol.cadeate.ui.main

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.data.remote.resultadoApi
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.data.repository.etiquetaEstado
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

        val usuario = (requireActivity() as MainActivity).usuario

        reporteViewModel = ViewModelProvider(
            this,
            ReporteViewModelFactory(
                requireContext(),
                usuario.id
            )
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

    override fun onResume() {
        super.onResume()
        reporteViewModel.actualizarPropios()
        val main = requireActivity() as MainActivity
        val aviso = view?.findViewById<Button>(R.id.btnNotificacionesReportes) ?: return
        val repositorio = IncidentesRepository(main.api)
        operarApi({
            resultadoApi { repositorio.notificaciones() }.getOrNull().orEmpty()
        }) { cambios ->
            aviso.visibility = if (cambios.isEmpty()) View.GONE else View.VISIBLE
            aviso.setOnClickListener {
                val etiquetas = cambios.map { evento ->
                    getString(
                        R.string.notificacion_reporte,
                        evento.getString("id_incidente").take(8),
                        etiquetaEstado(evento.getString("estado_anterior")),
                        etiquetaEstado(evento.getString("estado_nuevo"))
                    )
                }
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.notificaciones_reportes)
                    .setItems(etiquetas.toTypedArray()) { _, indice ->
                        main.abrirDetalleRemoto(cambios[indice].getString("id_incidente"))
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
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
                val main = requireActivity() as MainActivity
                if (reporte.estadoSincronizacion == "SINCRONIZADO" && reporte.uuid != null) {
                    main.abrirDetalleRemoto(reporte.uuid)
                } else {
                    main.abrirDetalleReporte(reporte.id)
                }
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

        val filaTitulo = LinearLayout(contexto).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val titulo = TextView(contexto).apply {
            text = reporte.tipoIncidente
            textSize = 20f
            setTextColor(ContextCompat.getColor(contexto, R.color.texto))
            setTypeface(null, Typeface.BOLD)

            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        filaTitulo.addView(titulo)

        if (
            reporte.estadoSincronizacion == "BORRADOR" ||
            reporte.estadoSincronizacion == "PENDIENTE_ENVIO"
        ) {

            val btnOpciones = TextView(contexto).apply {
                text = "⋮"
                textSize = 28f
                setTextColor(ContextCompat.getColor(contexto, R.color.texto))
                setPadding(20, 0, 8, 8)
            }

            btnOpciones.setOnClickListener {
                val menu = PopupMenu(contexto, btnOpciones)

                menu.menu.add("Editar reporte")
                menu.menu.add("Eliminar reporte")

                menu.setOnMenuItemClickListener { item ->
                    when (item.title.toString()) {

                        "Editar reporte" -> {
                            (requireActivity() as MainActivity)
                                .abrirEdicionReporte(reporte.id)
                            true
                        }

                        "Eliminar reporte" -> {
                            AlertDialog.Builder(contexto)
                                .setTitle("Eliminar reporte")
                                .setMessage("¿Estás seguro de que deseas eliminar este reporte?")
                                .setNegativeButton("Cancelar", null)
                                .setPositiveButton("Eliminar") { _, _ ->
                                    reporteViewModel.eliminarReporteBorrador(reporte.id) { exitoso ->
                                        val mensaje = if (exitoso) {
                                            "Reporte eliminado correctamente"
                                        } else {
                                            "No se pudo eliminar el reporte"
                                        }

                                        Toast.makeText(
                                            contexto,
                                            mensaje,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .show()
                            true
                        }

                        else -> false
                    }
                }

                menu.show()
            }

            filaTitulo.addView(btnOpciones)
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

        val filaEtiquetas = com.google.android.flexbox.FlexboxLayout(contexto).apply {
            flexDirection = com.google.android.flexbox.FlexDirection.ROW
            flexWrap = com.google.android.flexbox.FlexWrap.WRAP
            alignItems = com.google.android.flexbox.AlignItems.CENTER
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

        val (textoEstado, colorEstado, fondoEstado) = when (reporte.estado) {
            "Pendiente" -> Triple(
                "Por revisar",
                R.color.naranja,
                R.color.naranja_claro
            )

            "En revisión" -> Triple(
                "En revisión",
                R.color.azul_primario,
                R.color.azul_claro
            )

            "Validado" -> Triple(
                "Reporte confirmado",
                R.color.verde,
                R.color.verde_claro
            )

            "Rechazado" -> Triple(
                "No aceptado",
                R.color.rojo,
                R.color.rojo_claro
            )

            else -> Triple(
                reporte.estado,
                R.color.texto_secundario,
                R.color.borde_campo
            )
        }

        val etiquetaEstado = crearEtiqueta(
            "◷  $textoEstado",
            colorEstado,
            fondoEstado
        )

        val (textoSincronizacion, colorTextoSync, colorFondoSync) =
            when (reporte.estadoSincronizacion) {

                "BORRADOR" -> Triple(
                    reporte.problemaEnvio ?: "Guardado en mi dispositivo",
                    R.color.azul_primario,
                    R.color.azul_claro
                )

                "PENDIENTE_ENVIO" -> Triple(
                    "Pendiente de envío",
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
                    "Estado del envío desconocido",
                    R.color.texto_secundario,
                    R.color.borde_campo
                )
            }

        val etiquetaSincronizacion = crearEtiqueta(
            textoSincronizacion,
            colorTextoSync,
            colorFondoSync
        )

        fun agregarEtiqueta(etiqueta: TextView) {
            val parametros = com.google.android.flexbox.FlexboxLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 12, 12)
            }

            etiqueta.layoutParams = parametros
            filaEtiquetas.addView(etiqueta)
        }

        agregarEtiqueta(etiquetaGravedad)
        agregarEtiqueta(etiquetaEstado)
        agregarEtiqueta(etiquetaSincronizacion)

        tarjeta.addView(filaTitulo)
        tarjeta.addView(fecha)
        tarjeta.addView(filaEtiquetas)

        val indicadorDetalles = TextView(contexto).apply {
            text = "Ver detalles   ›"
            textSize = 13f
            setTextColor(
                ContextCompat.getColor(contexto, R.color.azul_primario)
            )
            gravity = android.view.Gravity.END
            setPadding(0, 8, 0, 0)
        }

        tarjeta.addView(indicadorDetalles)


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

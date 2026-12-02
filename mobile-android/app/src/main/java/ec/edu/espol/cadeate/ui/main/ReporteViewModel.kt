
package ec.edu.espol.cadeate.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.espol.cadeate.data.remote.resultadoApi
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch


class ReporteViewModel(
    private val repository: ReporteRepository,
    private val usuarioId: String,
    private val remotos: IncidentesRepository,
    private val programarEnvio: () -> Unit
) : ViewModel() {
    private val _estadoRegistro = MutableLiveData<String?>()
    val estadoRegistro: LiveData<String?> = _estadoRegistro

    private val _reportes = MutableLiveData<List<Reporte>>()
    val reportes: LiveData<List<Reporte>> = _reportes

    private val _reportesComunitarios = MutableLiveData<List<Reporte>>()
    val reportesComunitarios: LiveData<List<Reporte>> = _reportesComunitarios

    private val _cantidadReportes = MutableLiveData<Int>()
    val cantidadReportes: LiveData<Int> = _cantidadReportes

    private val propiosRemotos = MutableStateFlow(emptyList<Reporte>())

    init {
        observarReportes()
    }

    fun registrarReporte(reporte: Reporte) {
        viewModelScope.launch {
            repository.registrarReporte(reporte).fold(
                onSuccess = {
                    programarEnvio()
                    _estadoRegistro.value = "Reporte guardado para enviar"
                },
                onFailure = {
                    _estadoRegistro.value = "No se pudo registrar el reporte"
                }
            )
        }
    }

    private fun observarReportes() {
        viewModelScope.launch {
            combine(repository.obtenerReportes(usuarioId), propiosRemotos) { locales, recibidos ->
                val recibidosPorUuid = recibidos.associateBy { it.uuid }
                val localesPorUuid = locales.mapNotNull { it.uuid }.toSet()
                val combinados = locales.map { local ->
                    val remoto = recibidosPorUuid[local.uuid]
                    if (remoto != null) {
                        remoto.copy(
                            id = local.id,
                            nombreUsuario = local.nombreUsuario,
                            telefonoUsuario = local.telefonoUsuario,
                            latitud = if (remoto.latitud != 0.0) remoto.latitud else local.latitud,
                            longitud = if (remoto.longitud != 0.0) remoto.longitud else local.longitud,
                            ubicacionTexto = if (remoto.latitud == 0.0 && local.latitud != 0.0) local.ubicacionTexto else remoto.ubicacionTexto
                        )
                    } else local
                } + recibidos.filter { it.uuid !in localesPorUuid }
                combinados.sortedByDescending { it.fechaRegistro }
            }.collect { lista ->
                _reportes.value = lista
                _cantidadReportes.value = lista.size
            }
        }
    }

    fun actualizarPropios() {
        viewModelScope.launch {
            resultadoApi { remotos.propios(usuarioId) }.onSuccess {
                propiosRemotos.value = it
            }
        }
    }

    fun observarReportesComunitarios() {
        viewModelScope.launch {
            resultadoApi { remotos.comunitarios() }.onSuccess {
                _reportesComunitarios.value = it
            }
        }
    }

    fun actualizarReporteBorrador(
        reporteId: Int,
        tipoIncidente: String,
        categoriaId: Int,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String,
        fotoLocal: String?,
        alFinalizar: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val resultado = repository.actualizarReporteBorrador(
                reporteId = reporteId,
                usuarioId = usuarioId,
                tipoIncidente = tipoIncidente,
                categoriaId = categoriaId,
                gravedad = gravedad,
                personasVulnerables = personasVulnerables,
                descripcion = descripcion,
                fotoLocal = fotoLocal
            )

            if (resultado.isSuccess) programarEnvio()
            alFinalizar(resultado.isSuccess)
        }
    }

    fun eliminarReporteBorrador(
        reporteId: Int,
        alFinalizar: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val resultado = repository.eliminarReporteBorrador(
                reporteId = reporteId,
                usuarioId = usuarioId
            )

            alFinalizar(resultado.isSuccess)
        }
    }

    fun limpiarEstadoRegistro() {
        _estadoRegistro.value = null
    }

    fun cargarReporteParaEditar(
        reporteId: Int,
        alCargar: (Reporte?) -> Unit
    ) {
        viewModelScope.launch {
            val reporte = repository.obtenerReportePorId(
                reporteId = reporteId,
                usuarioId = usuarioId
            )

            alCargar(reporte)
        }
    }
}

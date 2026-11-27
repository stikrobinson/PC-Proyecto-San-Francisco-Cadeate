
package ec.edu.espol.cadeate.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ec.edu.espol.cadeate.domain.model.Rol


class ReporteViewModel(
    private val repository: ReporteRepository,
    private val usuarioId: String,
    private val codigoComuna: String,
    private val rol: Rol
) : ViewModel() {
    private val _estadoRegistro = MutableLiveData<String?>()
    val estadoRegistro: LiveData<String?> = _estadoRegistro

    private val _reportes = MutableLiveData<List<Reporte>>()
    val reportes: LiveData<List<Reporte>> = _reportes

    private val _reportesComunitarios = MutableLiveData<List<Reporte>>()
    val reportesComunitarios: LiveData<List<Reporte>> = _reportesComunitarios

    private val _cantidadReportes = MutableLiveData<Int>()
    val cantidadReportes: LiveData<Int> = _cantidadReportes

    init {
        observarReportes()
        observarCantidad()
    }

    fun registrarReporte(reporte: Reporte) {
        viewModelScope.launch {
            repository.registrarReporte(reporte).fold(
                onSuccess = {
                    _estadoRegistro.value = "Reporte registrado correctamente"
                },
                onFailure = {
                    _estadoRegistro.value = "No se pudo registrar el reporte"
                }
            )
        }
    }

    private fun observarReportes() {
        viewModelScope.launch {
            repository.obtenerReportes(usuarioId).collect { lista ->
                _reportes.value = lista
            }
        }
    }

    fun observarReportesComunitarios(codigoComuna: String) {
        viewModelScope.launch {
            repository.obtenerReportesPorComunidad(codigoComuna).collect { lista ->
                _reportesComunitarios.value = lista
            }
        }
    }

    private fun observarCantidad() {
        viewModelScope.launch {
            repository.contarReportes(usuarioId).collect { cantidad ->
                _cantidadReportes.value = cantidad
            }
        }
    }

    fun actualizarReporteBorrador(
        reporteId: Int,
        tipoIncidente: String,
        gravedad: String,
        personasVulnerables: Boolean,
        descripcion: String,
        alFinalizar: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val resultado = repository.actualizarReporteBorrador(
                reporteId = reporteId,
                usuarioId = usuarioId,
                tipoIncidente = tipoIncidente,
                gravedad = gravedad,
                personasVulnerables = personasVulnerables,
                descripcion = descripcion
            )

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

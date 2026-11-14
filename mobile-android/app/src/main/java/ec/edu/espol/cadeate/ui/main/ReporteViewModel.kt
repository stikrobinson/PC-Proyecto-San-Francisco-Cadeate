
package ec.edu.espol.cadeate.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.espol.cadeate.domain.model.Reporte
import ec.edu.espol.cadeate.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class ReporteViewModel(
    private val repository: ReporteRepository,
    private val usuarioId: String
) : ViewModel() {

    private val _estadoRegistro = MutableLiveData<String?>()
    val estadoRegistro: LiveData<String?> = _estadoRegistro

    private val _reportes = MutableLiveData<List<Reporte>>()
    val reportes: LiveData<List<Reporte>> = _reportes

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

    private fun observarCantidad() {
        viewModelScope.launch {
            repository.contarReportes(usuarioId).collect { cantidad ->
                _cantidadReportes.value = cantidad
            }
        }
    }

    fun limpiarEstadoRegistro() {
        _estadoRegistro.value = null
    }
}

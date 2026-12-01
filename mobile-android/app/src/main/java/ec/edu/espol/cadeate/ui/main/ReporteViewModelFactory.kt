package ec.edu.espol.cadeate.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.data.local.ReporteDatabase
import ec.edu.espol.cadeate.data.remote.CadeateApi
import ec.edu.espol.cadeate.data.repository.IncidentesRepository
import ec.edu.espol.cadeate.data.repository.ReporteRepositoryImpl
import ec.edu.espol.cadeate.data.repository.SincronizarReportes
import ec.edu.espol.cadeate.util.SesionManager

class ReporteViewModelFactory(
    private val context: Context,
    private val usuarioId: String
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReporteViewModel::class.java)) {

            val database = ReporteDatabase.obtenerInstancia(context)
            val repository = ReporteRepositoryImpl(database.reporteDao())
            val sesion = SesionManager(context).obtener()
            val remotos = IncidentesRepository(CadeateApi(sesion?.token))

            @Suppress("UNCHECKED_CAST")
            return ReporteViewModel(
                repository,
                usuarioId,
                remotos,
                { SincronizarReportes.programar(context, usuarioId, nuevoReporte = true) }
            ) as T
        }

        throw IllegalArgumentException("ViewModel desconocido")
    }
}

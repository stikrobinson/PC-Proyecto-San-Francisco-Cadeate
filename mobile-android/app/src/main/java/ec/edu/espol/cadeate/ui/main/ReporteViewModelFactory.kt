package ec.edu.espol.cadeate.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ec.edu.espol.cadeate.data.local.ReporteDatabase
import ec.edu.espol.cadeate.data.repository.ReporteRepositoryImpl
import ec.edu.espol.cadeate.domain.model.Rol

class ReporteViewModelFactory(
    private val context: Context,
    private val usuarioId: String,
    private val codigoComuna: String = "",
    private val rol: Rol = Rol.CIUDADANO
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReporteViewModel::class.java)) {

            val database = ReporteDatabase.obtenerInstancia(context)
            val repository = ReporteRepositoryImpl(database.reporteDao())

            @Suppress("UNCHECKED_CAST")
            return ReporteViewModel(
                repository,
                usuarioId,
                codigoComuna,
                rol
            ) as T
        }

        throw IllegalArgumentException("ViewModel desconocido")
    }
}
package ec.edu.espol.cadeate.ui.main

import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import ec.edu.espol.cadeate.data.remote.ApiException
import ec.edu.espol.cadeate.data.remote.resultadoApi
import kotlinx.coroutines.launch

internal fun <T> Fragment.operarApi(
    operacion: suspend () -> T,
    alCompletar: (T) -> Unit
) {
    viewLifecycleOwner.lifecycleScope.launch {
        resultadoApi(operacion).fold(
            onSuccess = alCompletar,
            onFailure = { error ->
                val actual = activity as? MainActivity ?: return@fold
                if (error is ApiException && error.status == 401) {
                    actual.cerrarSesionVencida()
                } else {
                    val mensaje = (error as? ApiException)?.message
                        ?: "No se pudo conectar con Cadeate. Revisa tu conexión."
                    Toast.makeText(actual, mensaje, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

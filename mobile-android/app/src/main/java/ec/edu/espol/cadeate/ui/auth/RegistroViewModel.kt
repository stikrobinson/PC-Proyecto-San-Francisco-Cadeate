package ec.edu.espol.cadeate.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.espol.cadeate.data.repository.AuthRepositoryFake
import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.usecase.RegistrarUsuarioUseCase
import kotlinx.coroutines.launch

// TODO: inyectar el caso de uso (Hilt/Factory) cuando se reemplace el repositorio fake.
class RegistroViewModel(
    private val registrarUsuario: RegistrarUsuarioUseCase = RegistrarUsuarioUseCase(AuthRepositoryFake())
) : ViewModel() {

    private val _estado = MutableLiveData<EstadoAuth>(EstadoAuth.Inactivo)
    val estado: LiveData<EstadoAuth> = _estado

    fun crearCuenta(nombre: String, telefono: String, codigoComuna: String) {
        if (_estado.value is EstadoAuth.Cargando) return
        _estado.value = EstadoAuth.Cargando
        viewModelScope.launch {
            registrarUsuario(nombre, telefono, codigoComuna).fold(
                onSuccess = { _estado.value = EstadoAuth.Exito(it) },
                onFailure = {
                    _estado.value = EstadoAuth.Error(
                        (it as? AuthException)?.error ?: ErrorAuth.DESCONOCIDO
                    )
                }
            )
        }
    }
}


package ec.edu.espol.cadeate.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.espol.cadeate.data.repository.AuthRepositoryFake
import ec.edu.espol.cadeate.domain.model.AuthException
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.domain.usecase.IniciarSesionUseCase
import kotlinx.coroutines.launch

class LoginViewModel(
    private val iniciarSesion: IniciarSesionUseCase =
        IniciarSesionUseCase(AuthRepositoryFake())
) : ViewModel() {

    private val _estado = MutableLiveData<EstadoAuth>(EstadoAuth.Inactivo)
    val estado: LiveData<EstadoAuth> = _estado

    fun ingresar(telefono: String, codigoComuna: String) {
        if (_estado.value is EstadoAuth.Cargando) return

        _estado.value = EstadoAuth.Cargando

        viewModelScope.launch {
            iniciarSesion(telefono, codigoComuna).fold(
                onSuccess = {
                    _estado.value = EstadoAuth.Exito(it)
                },
                onFailure = { error ->
                    _estado.value = when {
                        error is IllegalStateException &&
                                error.message?.contains("desactivada", true) == true -> {
                            EstadoAuth.ErrorPersonalizado(
                                "Tu cuenta se encuentra desactivada. " +
                                        "Comunícate con el administrador de la plataforma."
                            )
                        }

                        error is AuthException -> {
                            EstadoAuth.Error(error.error)
                        }

                        else -> {
                            EstadoAuth.Error(ErrorAuth.DESCONOCIDO)
                        }
                    }
                }
            )
        }
    }
}

package ec.edu.espol.cadeate.domain.repository

import ec.edu.espol.cadeate.domain.model.Usuario

interface AuthRepository {
    suspend fun iniciarSesion(
        telefono: String, codigoComuna: String, password: String = ""
    ): Result<Usuario>
    suspend fun registrar(nombre: String, telefono: String, codigoComuna: String): Result<Usuario>
}

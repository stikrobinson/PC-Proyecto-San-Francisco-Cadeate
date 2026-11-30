package ec.edu.espol.cadeate.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import ec.edu.espol.cadeate.data.local.ReporteDatabase
import ec.edu.espol.cadeate.data.remote.ApiException
import ec.edu.espol.cadeate.data.remote.CadeateApi
import ec.edu.espol.cadeate.util.SesionManager
import java.io.File
import java.io.IOException

class SincronizarReportes(context: Context, parametros: WorkerParameters) :
    CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        val usuarioId = inputData.getString(USUARIO_ID) ?: return Result.failure()
        val sesion = SesionManager(applicationContext)
        val usuario = sesion.obtener()?.takeIf { it.id == usuarioId } ?: return Result.success()
        val repositorio = IncidentesRepository(CadeateApi(usuario.token))
        val dao = ReporteDatabase.obtenerInstancia(applicationContext).reporteDao()

        for (reporte in dao.pendientes(usuarioId)) {
            if (sesion.obtener()?.token != usuario.token) return Result.success()
            val foto = reporte.fotoLocal?.let(::File)
            if (foto == null || !foto.isFile) {
                dao.marcarError(reporte.id, usuarioId, "Falta la fotografía del reporte.")
                continue
            }
            val confirmacion = try {
                repositorio.enviar(reporte, foto)
            } catch (error: ApiException) {
                when (error.status) {
                    401 -> return Result.success()
                    408, 429, in 500..599 -> return Result.retry()
                    else -> {
                        dao.marcarError(reporte.id, usuarioId, error.message.orEmpty())
                        continue
                    }
                }
            } catch (_: IOException) {
                return Result.retry()
            }

            val actualizado = dao.confirmar(
                reporte.id, usuarioId, confirmacion.estado, confirmacion.fechaRegistro
            )
            if (actualizado == 1) foto.delete()
        }
        return Result.success()
    }

    companion object {
        private const val USUARIO_ID = "usuario_id"

        fun programar(context: Context, usuarioId: String, nuevoReporte: Boolean = false) {
            val solicitud = OneTimeWorkRequestBuilder<SincronizarReportes>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(workDataOf(USUARIO_ID to usuarioId))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "reportes-$usuarioId",
                if (nuevoReporte) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP,
                solicitud
            )
        }
    }
}

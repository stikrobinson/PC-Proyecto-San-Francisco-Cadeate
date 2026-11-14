
package ec.edu.espol.cadeate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReporteDao {

    @Insert
    suspend fun insertarReporte(reporte: ReporteEntity)

    @Query("SELECT * FROM reportes ORDER BY fechaRegistro DESC")
    fun obtenerTodosLosReportes(): Flow<List<ReporteEntity>>

    @Query("SELECT COUNT(*) FROM reportes")
    fun contarReportes(): Flow<Int>
}


package ec.edu.espol.cadeate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ReporteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ReporteDatabase : RoomDatabase() {

    abstract fun reporteDao(): ReporteDao

    companion object {

        @Volatile
        private var INSTANCE: ReporteDatabase? = null

        fun obtenerInstancia(context: Context): ReporteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    ReporteDatabase::class.java,
                    "cadeate_reportes_db"
                ).build()

                INSTANCE = instancia
                instancia
            }
        }
    }
}

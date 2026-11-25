package ec.edu.espol.cadeate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReporteEntity::class],
    version = 4,
    exportSchema = false
)
abstract class ReporteDatabase : RoomDatabase() {

    abstract fun reporteDao(): ReporteDao

    companion object {

        @Volatile
        private var INSTANCE: ReporteDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN usuarioId TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN estadoSincronizacion TEXT NOT NULL DEFAULT 'BORRADOR'"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reportes ADD COLUMN latitud REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE reportes ADD COLUMN longitud REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE reportes ADD COLUMN ubicacionTexto TEXT NOT NULL DEFAULT ''")
            }
        }

        fun obtenerInstancia(context: Context): ReporteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    ReporteDatabase::class.java,
                    "cadeate_reportes_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()

                INSTANCE = instancia
                instancia
            }
        }
    }
}

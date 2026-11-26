
package ec.edu.espol.cadeate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReporteEntity::class],
    version = 5,
    exportSchema = false
)
abstract class ReporteDatabase : RoomDatabase() {

    abstract fun reporteDao(): ReporteDao

    companion object {

        @Volatile
        private var INSTANCE: ReporteDatabase? = null

        // Migración de la versión 1 a la 2
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN usuarioId TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        // Migración de la versión 2 a la 3
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN estadoSincronizacion TEXT NOT NULL DEFAULT 'BORRADOR'"
                )
            }
        }

        // Migración de la versión 3 a la 4
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN codigoComuna TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        // Migración de la versión 4 a la 5
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN nombreUsuario TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN telefonoUsuario TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun obtenerInstancia(context: Context): ReporteDatabase {
            return INSTANCE ?: synchronized(this) {

                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    ReporteDatabase::class.java,
                    "cadeate_reportes_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5
                    )
                    .build()

                INSTANCE = instancia
                instancia
            }
        }
    }
}

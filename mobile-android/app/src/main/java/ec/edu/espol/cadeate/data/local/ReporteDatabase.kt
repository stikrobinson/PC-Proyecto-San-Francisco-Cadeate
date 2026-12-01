
package ec.edu.espol.cadeate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReporteEntity::class],
    version = 7,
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
        // Conserva los campos de comunidad y ubicación.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN codigoComuna TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN latitud REAL NOT NULL DEFAULT 0.0"
                )

                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN longitud REAL NOT NULL DEFAULT 0.0"
                )

                db.execSQL(
                    "ALTER TABLE reportes ADD COLUMN ubicacionTexto TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        // Migración de la versión 4 a la 5
        // Agrega los datos del reportante.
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

        // Comprueba si una columna existe en la tabla.
        private fun existeColumna(
            db: SupportSQLiteDatabase,
            columna: String
        ): Boolean {

            val cursor = db.query("PRAGMA table_info(reportes)")

            cursor.use {
                val indiceNombre = it.getColumnIndex("name")

                while (it.moveToNext()) {
                    if (it.getString(indiceNombre) == columna) {
                        return true
                    }
                }
            }

            return false
        }

        // Migración de la versión 5 a la 6.
        // Completa las columnas que puedan faltar según
        // cuál de las dos ramas originó la base de datos.
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {

                if (!existeColumna(db, "codigoComuna")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN codigoComuna TEXT NOT NULL DEFAULT ''"
                    )
                }

                if (!existeColumna(db, "nombreUsuario")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN nombreUsuario TEXT NOT NULL DEFAULT ''"
                    )
                }

                if (!existeColumna(db, "telefonoUsuario")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN telefonoUsuario TEXT NOT NULL DEFAULT ''"
                    )
                }

                if (!existeColumna(db, "latitud")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN latitud REAL NOT NULL DEFAULT 0.0"
                    )
                }

                if (!existeColumna(db, "longitud")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN longitud REAL NOT NULL DEFAULT 0.0"
                    )
                }

                if (!existeColumna(db, "ubicacionTexto")) {
                    db.execSQL(
                        "ALTER TABLE reportes ADD COLUMN ubicacionTexto TEXT NOT NULL DEFAULT ''"
                    )
                }
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reportes ADD COLUMN uuid TEXT")
                db.execSQL("ALTER TABLE reportes ADD COLUMN categoriaId INTEGER")
                db.execSQL("ALTER TABLE reportes ADD COLUMN fotoLocal TEXT")
                db.execSQL("ALTER TABLE reportes ADD COLUMN problemaEnvio TEXT")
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
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()

                INSTANCE = instancia
                instancia
            }
        }
    }
}

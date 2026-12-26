package com.example.latienditamanager.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.latienditamanager.data.local.dao.MovimientoDao
import com.example.latienditamanager.data.local.dao.ProductoDao
import com.example.latienditamanager.data.local.dao.ProductoProveedorDao
import com.example.latienditamanager.data.local.dao.ProveedorDao
import com.example.latienditamanager.data.local.dao.UltimaImportacionDao
import com.example.latienditamanager.data.local.entity.MovimientoEntity
import com.example.latienditamanager.data.local.entity.ProductoEntity
import com.example.latienditamanager.data.local.entity.ProductoProveedorEntity
import com.example.latienditamanager.data.local.entity.ProveedorEntity
import com.example.latienditamanager.data.local.entity.UltimaImportacionEntity

@Database(
    entities = [
        ProductoEntity::class,
        ProveedorEntity::class,
        ProductoProveedorEntity::class,
        MovimientoEntity::class,
        UltimaImportacionEntity::class,
    ],
    version = 7,                // ← era 6
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDao(): ProductoDao
    abstract fun proveedorDao(): ProveedorDao
    abstract fun productoProveedorDao(): ProductoProveedorDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun ultimaImportacionDao(): UltimaImportacionDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE productos ADD COLUMN impuesto REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE productos ADD COLUMN precioCompra REAL NOT NULL DEFAULT 0.0"
                )
                database.execSQL(
                    "ALTER TABLE productos ADD COLUMN precioVenta REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE productos ADD COLUMN ignorarAlertaStock INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE movimientos ADD COLUMN loteImportacionId TEXT"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS ultima_importacion (
                id INTEGER NOT NULL PRIMARY KEY,
                loteImportacionId TEXT NOT NULL,
                productosNuevosJson TEXT NOT NULL
            )
            """
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE productos ADD COLUMN rutaImagen TEXT"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "latienditamanager.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)   // ← añadida 6_7
                    .build().also { INSTANCE = it }
            }
        }
    }
}
package com.example.latienditamanager.data.local.dao

import androidx.room.*
import com.example.latienditamanager.data.local.entity.UltimaImportacionEntity

@Dao
interface UltimaImportacionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(registro: UltimaImportacionEntity)

    @Query("SELECT * FROM ultima_importacion WHERE id = 1")
    suspend fun obtener(): UltimaImportacionEntity?

    @Query("DELETE FROM ultima_importacion WHERE id = 1")
    suspend fun limpiar()
}
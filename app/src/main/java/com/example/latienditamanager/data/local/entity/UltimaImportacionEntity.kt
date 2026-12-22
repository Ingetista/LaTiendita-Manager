package com.example.latienditamanager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Tabla de una sola fila (id siempre = 1) que recuerda el último lote
// importado, para que "deshacer" sobreviva a cerrar la app.
@Entity(tableName = "ultima_importacion")
data class UltimaImportacionEntity(
    @PrimaryKey
    val id: Int = 1,
    val loteImportacionId: String,
    val productosNuevosJson: String   // lista de códigos de barras separados por "|"
)
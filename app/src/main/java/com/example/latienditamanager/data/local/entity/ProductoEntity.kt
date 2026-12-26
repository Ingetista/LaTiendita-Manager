package com.example.latienditamanager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey
    val codigoBarras: String,
    val nombre: String,
    val categoria: String = "",
    val stockActual: Double = 0.0,
    val stockMinimo: Double = 0.0,
    val unidadMedida: String = "ud",
    val fechaCaducidad: Long? = null,
    val activo: Boolean = true,
    val impuesto: Double = 0.0,
    val precioCompra: Double = 0.0,
    val precioVenta: Double = 0.0,
    val ignorarAlertaStock: Boolean = false,
    val rutaImagen: String? = null
)
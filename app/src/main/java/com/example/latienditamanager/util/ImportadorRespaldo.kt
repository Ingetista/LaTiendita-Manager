package com.example.latienditamanager.util

import android.content.Context
import android.net.Uri
import com.example.latienditamanager.data.local.entity.ProductoEntity
import java.text.SimpleDateFormat
import java.util.*

data class ResultadoRespaldo(
    val productos: List<ProductoEntity>,
    val proveedoresNombre: Map<String, String>  // codigoBarras → nombre proveedor
)

object ImportadorRespaldo {

    fun importar(context: Context, uri: Uri): Result<ResultadoRespaldo> {
        return try {
            val lineas = context.contentResolver
                .openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.readLines()
                ?: return Result.failure(Exception("No se pudo leer el archivo"))

            if (lineas.size < 2)
                return Result.failure(Exception("El archivo está vacío"))

            val productos      = mutableListOf<ProductoEntity>()
            val proveedoresMap = mutableMapOf<String, String>()

            lineas.drop(1).forEach { linea ->
                if (linea.isBlank()) return@forEach
                val cols = parsearLineaCsv(linea)
                if (cols.size < 10) return@forEach

                val codigoBarras = cols[0].ifBlank { cols[1] }
                val fechaCad     = parsearFecha(cols[8])
                val proveedor    = cols[9].trim()

                productos.add(
                    ProductoEntity(
                        codigoBarras   = codigoBarras,
                        nombre         = cols[1],
                        stockActual    = cols[2].toDoubleOrNull() ?: 0.0,
                        unidadMedida   = cols[3].ifBlank { "ud" },
                        stockMinimo    = cols[4].toDoubleOrNull() ?: 0.0,
                        precioCompra   = cols[5].toDoubleOrNull() ?: 0.0,
                        precioVenta    = cols[6].toDoubleOrNull() ?: 0.0,
                        impuesto       = cols[7].toDoubleOrNull() ?: 0.0,
                        fechaCaducidad = fechaCad,
                        activo         = true
                    )
                )

                if (proveedor.isNotBlank()) {
                    proveedoresMap[codigoBarras] = proveedor
                }
            }

            Result.success(ResultadoRespaldo(productos, proveedoresMap))

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Parser CSV que maneja campos entre comillas
    private fun parsearLineaCsv(linea: String): List<String> {
        val resultado = mutableListOf<String>()
        var campo     = StringBuilder()
        var enComillas = false

        for (char in linea) {
            when {
                char == '"' -> enComillas = !enComillas
                char == ',' && !enComillas -> {
                    resultado.add(campo.toString())
                    campo = StringBuilder()
                }
                else -> campo.append(char)
            }
        }
        resultado.add(campo.toString())
        return resultado
    }

    private fun parsearFecha(texto: String): Long? {
        if (texto.isBlank()) return null
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(texto)?.time
        } catch (e: Exception) { null }
    }
}
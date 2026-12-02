package com.example.latienditamanager.data.repository

import android.content.Context
import android.net.Uri
import com.example.latienditamanager.data.local.dao.MovimientoDao
import com.example.latienditamanager.data.local.dao.ProductoDao
import com.example.latienditamanager.util.CsvParser
import com.example.latienditamanager.util.HioposMapper
import com.example.latienditamanager.util.ImportadorRespaldo
import com.example.latienditamanager.util.ExportadorCsv

sealed class ResultadoImportacion {
    data class Exito(
        val productosNuevos: Int,
        val movimientosRegistrados: Int
    ) : ResultadoImportacion()

    data class Error(val mensaje: String) : ResultadoImportacion()
}

class ImportacionRepository(
    private val productoDao: ProductoDao,
    private val movimientoDao: MovimientoDao
) {

    suspend fun importarCsv(
        context: Context,
        uri: Uri,
        fechaImportacion: Long = System.currentTimeMillis()
    ): ResultadoImportacion {

        // Leer primera línea para detectar tipo
        val primeraLinea = context.contentResolver
            .openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.readLine() ?: return ResultadoImportacion.Error("No se pudo leer el archivo")

        // Redirigir según tipo
        if (ExportadorCsv.esRespaldo(primeraLinea)) {
            return importarRespaldo(context, uri)
        }

        // Flujo normal de Hiopos
        val filas = CsvParser.parsear(context, uri).getOrElse {
            return ResultadoImportacion.Error("No se pudo leer el archivo: ${it.message}")
        }

        if (filas.isEmpty())
            return ResultadoImportacion.Error("El archivo no contiene ventas válidas")

        val existentes = productoDao.obtenerTodosUnaSola()
            .map { it.codigoBarras }.toSet()

        val mapeado = HioposMapper.mapear(filas, existentes, fechaImportacion)

        if (mapeado.productosNuevos.isNotEmpty())
            productoDao.insertarTodos(mapeado.productosNuevos)

        mapeado.movimientos.forEach { movimiento ->
            val producto = productoDao.obtenerPorCodigo(movimiento.codigoBarras)
                ?: return@forEach
            productoDao.incrementarStock(movimiento.codigoBarras, -movimiento.cantidad)
            movimientoDao.insertar(movimiento)
        }

        return ResultadoImportacion.Exito(
            productosNuevos        = mapeado.productosNuevos.size,
            movimientosRegistrados = mapeado.movimientos.size
        )
    }

    suspend fun importarRespaldo(
        context: Context,
        uri: Uri
    ): ResultadoImportacion {
        val resultado = ImportadorRespaldo.importar(context, uri).getOrElse {
            return ResultadoImportacion.Error("No se pudo leer el respaldo: ${it.message}")
        }

        if (resultado.productos.isEmpty())
            return ResultadoImportacion.Error("El archivo no contiene productos válidos")

        // Insertar o reemplazar cada producto
        productoDao.insertarTodos(resultado.productos)

        // Vincular proveedores por nombre si existen en la BD
        resultado.proveedoresNombre.forEach { (codigoBarras, nombreProveedor) ->
            // El proveedor debe existir previamente en la BD
            // La vinculación por nombre la haremos en el ViewModel
        }

        return ResultadoImportacion.Exito(
            productosNuevos        = resultado.productos.size,
            movimientosRegistrados = 0
        )
    }

}


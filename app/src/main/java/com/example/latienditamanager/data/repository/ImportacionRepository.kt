package com.example.latienditamanager.data.repository

import android.content.Context
import android.net.Uri
import com.example.latienditamanager.data.local.dao.MovimientoDao
import com.example.latienditamanager.data.local.dao.ProductoDao
import com.example.latienditamanager.data.local.dao.UltimaImportacionDao
import com.example.latienditamanager.data.local.entity.UltimaImportacionEntity
import com.example.latienditamanager.util.CsvParser
import com.example.latienditamanager.util.HioposMapper
import com.example.latienditamanager.util.ImportadorRespaldo
import com.example.latienditamanager.util.ExportadorCsv

sealed class ResultadoImportacion {
    data class Exito(
        val productosNuevos: Int,
        val movimientosRegistrados: Int,
        val loteImportacionId: String? = null
    ) : ResultadoImportacion()

    data class Error(val mensaje: String) : ResultadoImportacion()
}

sealed class ResultadoDeshacer {
    data class Exito(val productosEliminados: Int, val movimientosEliminados: Int) : ResultadoDeshacer()
    data class Error(val mensaje: String) : ResultadoDeshacer()
}

class ImportacionRepository(
    private val productoDao: ProductoDao,
    private val movimientoDao: MovimientoDao,
    private val ultimaImportacionDao: UltimaImportacionDao
) {

    suspend fun importarCsv(
        context: Context,
        uri: Uri,
        fechaImportacion: Long = System.currentTimeMillis()
    ): ResultadoImportacion {

        val primeraLinea = context.contentResolver
            .openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.readLine() ?: return ResultadoImportacion.Error("No se pudo leer el archivo")

        if (ExportadorCsv.esRespaldo(primeraLinea)) {
            return importarRespaldo(context, uri)
        }

        val filas = CsvParser.parsear(context, uri).getOrElse {
            return ResultadoImportacion.Error("No se pudo leer el archivo: ${it.message}")
        }

        if (filas.isEmpty())
            return ResultadoImportacion.Error("El archivo no contiene ventas válidas")

        val todosLosProductos = productoDao.obtenerTodosUnaSola()
        val existentes = todosLosProductos.map { it.codigoBarras }.toSet()
        val nombrePorCodigo = todosLosProductos.associate { it.codigoBarras to it.nombre }

        val mapeado = HioposMapper.mapear(filas, existentes, nombrePorCodigo, fechaImportacion)

        if (mapeado.productosNuevos.isNotEmpty())
            productoDao.insertarTodos(mapeado.productosNuevos)

        mapeado.movimientos.forEach { movimiento ->
            val producto = productoDao.obtenerPorCodigo(movimiento.codigoBarras)
                ?: return@forEach
            productoDao.incrementarStock(movimiento.codigoBarras, -movimiento.cantidad)
            movimientoDao.insertar(movimiento)
        }

        // Persistir en Room el registro de "última importación" para que
        // sobreviva a cerrar la app
        ultimaImportacionDao.guardar(
            UltimaImportacionEntity(
                loteImportacionId   = mapeado.loteImportacionId,
                productosNuevosJson = mapeado.productosNuevos
                    .joinToString("|") { it.codigoBarras }
            )
        )

        return ResultadoImportacion.Exito(
            productosNuevos         = mapeado.productosNuevos.size,
            movimientosRegistrados  = mapeado.movimientos.size,
            loteImportacionId       = mapeado.loteImportacionId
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

        productoDao.insertarTodos(resultado.productos)

        resultado.proveedoresNombre.forEach { (codigoBarras, nombreProveedor) ->
            // La vinculación por nombre la hacemos en el ViewModel
        }

        // Un respaldo no genera lote deshacer — limpiamos cualquier registro previo
        ultimaImportacionDao.limpiar()

        return ResultadoImportacion.Exito(
            productosNuevos        = resultado.productos.size,
            movimientosRegistrados = 0,
            loteImportacionId      = null
        )
    }

    // ¿Hay algo que se pueda deshacer? Ahora consulta Room, no memoria.
    suspend fun hayImportacionParaDeshacer(): Boolean =
        ultimaImportacionDao.obtener() != null

    suspend fun deshacerUltimaImportacion(): ResultadoDeshacer {
        val registro = ultimaImportacionDao.obtener()
            ?: return ResultadoDeshacer.Error("No hay ninguna importación reciente para deshacer")

        val movimientosDelLote = movimientoDao.obtenerPorLote(registro.loteImportacionId)

        if (movimientosDelLote.isEmpty()) {
            ultimaImportacionDao.limpiar()
            return ResultadoDeshacer.Error("Esta importación ya no tiene movimientos que deshacer")
        }

        // 1. Revertir el stock de cada movimiento
        movimientosDelLote.forEach { movimiento ->
            productoDao.incrementarStock(movimiento.codigoBarras, movimiento.cantidad)
        }

        // 2. Eliminar los movimientos del lote
        movimientoDao.eliminarPorLote(registro.loteImportacionId)

        // 3. Eliminar por completo los productos creados en esa importación
        val productosNuevos = registro.productosNuevosJson
            .split("|")
            .filter { it.isNotBlank() }

        var productosEliminados = 0
        productosNuevos.forEach { codigoBarras ->
            productoDao.obtenerPorCodigo(codigoBarras)?.let { producto ->
                productoDao.eliminar(producto)
                productosEliminados++
            }
        }

        val resultado = ResultadoDeshacer.Exito(
            productosEliminados    = productosEliminados,
            movimientosEliminados  = movimientosDelLote.size
        )

        // Limpiar el registro — ya no hay nada que deshacer
        ultimaImportacionDao.limpiar()

        return resultado
    }
}
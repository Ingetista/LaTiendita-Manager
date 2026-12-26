package com.example.latienditamanager.util

import com.example.latienditamanager.data.local.entity.MovimientoEntity
import com.example.latienditamanager.data.local.entity.ProductoEntity
import com.example.latienditamanager.data.local.entity.TipoMovimiento
import java.util.UUID

data class ResultadoMapeo(
    val productosNuevos: List<ProductoEntity>,
    val movimientos: List<MovimientoEntity>,         // ventas del día
    val loteImportacionId: String                    // identificador único de esta importación
)

object HioposMapper {

    /* Normaliza un nombre para comparar: minúsculas, sin espacios extra al
       inicio/final, y espacios internos múltiples colapsados a uno solo.
       Esto evita duplicados por "Coca Cola" vs " coca cola " vs "Coca  Cola". */

    private fun normalizarNombre(nombre: String): String =
        nombre.trim().lowercase().replace(Regex("\\s+"), " ")

    /* productosExistentes:        códigos de barras que ya están en Room
       nombrePorCodigoExistente:   codigoBarras -> nombre de cada producto existente, usado para resolver fusión por nombre
       fechaImportacion:           epoch millis del día que se importa */

    fun mapear(
        filas: List<FilaCsv>,
        productosExistentes: Set<String>,
        nombrePorCodigoExistente: Map<String, String> = emptyMap(),
        fechaImportacion: Long = System.currentTimeMillis()
    ): ResultadoMapeo {

        val loteId = UUID.randomUUID().toString()

        val productosNuevos = mutableListOf<ProductoEntity>()
        val movimientos     = mutableListOf<MovimientoEntity>()

        /*  Índice inverso: nombre normalizado -> codigoBarras ya conocido.
            Se construye una vez y se actualiza a medida que se crean productos
            nuevos dentro del mismo archivo, para que dos filas del mismo CSV
            con el mismo nombre pero distinto código también se fusionen entre sí.
        */

        val codigoPorNombreNormalizado = nombrePorCodigoExistente
            .entries
            .associate { (codigo, nombre) -> normalizarNombre(nombre) to codigo }
            .toMutableMap()

        filas.forEach { fila ->
            val codigoDelCsv = fila.codigoBarras ?: fila.nombre
            val nombreNormalizado = normalizarNombre(fila.nombre)

            /* Resolver la clave real del producto:
             1. Si el código que trae el CSV ya existe tal cual, es el mismo de siempre
             2. Si no, pero el NOMBRE ya existe con otro código, fusionamos:
                usamos el código viejo y descartamos el nuevo que trajo el CSV
             3. Si ni el código ni el nombre existen, es un producto genuinamente nuevo
            */

            val clave: String = when {
                codigoDelCsv in productosExistentes -> codigoDelCsv
                codigoPorNombreNormalizado.containsKey(nombreNormalizado) ->
                    codigoPorNombreNormalizado.getValue(nombreNormalizado)
                else -> codigoDelCsv
            }

            val esProductoNuevo = clave !in productosExistentes &&
                    productosNuevos.none { it.codigoBarras == clave }

            if (esProductoNuevo) {
                productosNuevos.add(
                    ProductoEntity(
                        codigoBarras = clave,
                        nombre       = fila.nombre,
                        stockActual  = 0.0
                    )
                )
                /* Registrar este nombre en el índice para que otras filas
                   del mismo CSV con el mismo nombre se fusionen con este */
                codigoPorNombreNormalizado[nombreNormalizado] = clave
            }

            movimientos.add(
                MovimientoEntity(
                    codigoBarras       = clave,
                    tipo               = TipoMovimiento.VENTA,
                    cantidad           = fila.unidades.toDouble(),
                    fecha              = fechaImportacion,
                    notas              = "Importado desde Hiopos",
                    origenCsv          = true,
                    loteImportacionId  = loteId
                )
            )
        }

        return ResultadoMapeo(
            productosNuevos    = productosNuevos,
            movimientos        = movimientos,
            loteImportacionId  = loteId
        )
    }
}
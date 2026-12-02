package com.example.latienditamanager.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.latienditamanager.data.local.entity.ProductoEntity
import com.example.latienditamanager.data.local.entity.ProveedorEntity
import com.example.latienditamanager.data.local.entity.ProductoProveedorEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object ExportadorCsv {

    private val ENCABEZADO = "codigoBarras,nombre,stockActual,unidadMedida," +
            "stockMinimo,precioCompra,precioVenta,impuesto,fechaCaducidad,proveedor"

    fun exportar(
        context: Context,
        productos: List<ProductoEntity>,
        proveedores: List<ProveedorEntity>,
        relaciones: List<ProductoProveedorEntity>
    ) {
        val contenido = buildString {
            appendLine(ENCABEZADO)
            productos.forEach { producto ->
                val proveedorNombre = relaciones
                    .filter { it.codigoBarras == producto.codigoBarras }
                    .mapNotNull { rel -> proveedores.find { it.id == rel.proveedorId }?.nombre }
                    .firstOrNull() ?: ""

                val fechaCad = producto.fechaCaducidad?.let {
                    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
                } ?: ""

                appendLine(
                    listOf(
                        escaparCsv(producto.codigoBarras),
                        escaparCsv(producto.nombre),
                        producto.stockActual.toString(),
                        escaparCsv(producto.unidadMedida),
                        producto.stockMinimo.toString(),
                        producto.precioCompra.toString(),
                        producto.precioVenta.toString(),
                        producto.impuesto.toString(),
                        fechaCad,
                        escaparCsv(proveedorNombre)
                    ).joinToString(",")
                )
            }
        }

        // Guardar en caché y compartir
        val fecha = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val archivo = File(context.cacheDir, "respaldo_inventario_$fecha.csv")
        archivo.writeText(contenido, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivo
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type    = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Respaldo inventario La Tiendita $fecha")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Exportar inventario"))
    }

    // Escapa campos que contienen comas o comillas
    private fun escaparCsv(valor: String): String {
        return if (valor.contains(",") || valor.contains("\"") || valor.contains("\n"))
            "\"${valor.replace("\"", "\"\"")}\""
        else valor
    }

    // Para que el importador pueda identificar este formato
    fun esRespaldo(primeraLinea: String): Boolean {
        return primeraLinea.trim() == ENCABEZADO
    }
}
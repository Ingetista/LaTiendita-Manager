package com.example.latienditamanager.ui.screens.proveedores

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.latienditamanager.data.local.entity.ProductoProveedorEntity
import com.example.latienditamanager.data.local.entity.ProveedorEntity
import com.example.latienditamanager.ui.theme.RojoAlerta
import com.example.latienditamanager.ui.theme.VerdeStock
import com.example.latienditamanager.ui.theme.AmarilloAviso
import java.text.SimpleDateFormat
import com.example.latienditamanager.viewmodel.MovimientoViewModel
import com.example.latienditamanager.viewmodel.ProductoViewModel
import com.example.latienditamanager.viewmodel.ProveedorViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoProveedor(
    proveedor: ProveedorEntity,
    esNuevo: Boolean,
    proveedorViewModel: ProveedorViewModel,
    productoViewModel: ProductoViewModel,
    movimientoViewModel: MovimientoViewModel,
    onGuardar: (ProveedorEntity) -> Unit,
    onEliminar: () -> Unit,
    onDismiss: () -> Unit
) {
    var nombre   by remember { mutableStateOf(proveedor.nombre) }
    var telefono by remember { mutableStateOf(proveedor.telefono) }
    var email    by remember { mutableStateOf(proveedor.email) }
    var notas    by remember { mutableStateOf(proveedor.notas) }

    var periodoSeleccionado by remember { mutableStateOf(Periodo.ESTE_MES) }
    val (desde, hasta) = periodoSeleccionado.rango()

    val productosRelacion by proveedorViewModel
        .proveedorViewModel_productosDeProveedor(proveedor.id)
        .collectAsState(initial = emptyList())

    val todosLosProductos by productoViewModel.productos.collectAsState()

    var mostrarConfirmEliminar  by remember { mutableStateOf(false) }
    var mostrarVincularProducto by remember { mutableStateOf(false) }

    if (mostrarConfirmEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmEliminar = false },
            title = { Text("Eliminar proveedor") },
            text  = { Text("¿Eliminar \"${proveedor.nombre}\"? Se eliminarán también sus vínculos con productos.") },
            confirmButton = {
                TextButton(
                    onClick = { onEliminar() },
                    colors  = ButtonDefaults.textButtonColors(contentColor = RojoAlerta)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmEliminar = false }) {
                    Text("Cancelar")
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text       = if (esNuevo) "Nuevo proveedor" else proveedor.nombre,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // — Datos del proveedor —
                OutlinedTextField(
                    value         = nombre,
                    onValueChange = { nombre = it },
                    label         = { Text("Nombre *") },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true
                )
                OutlinedTextField(
                    value         = telefono,
                    onValueChange = { telefono = it },
                    label         = { Text("Teléfono") },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true
                )
                OutlinedTextField(
                    value         = email,
                    onValueChange = { email = it },
                    label         = { Text("Email") },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true
                )
                OutlinedTextField(
                    value         = notas,
                    onValueChange = { notas = it },
                    label         = { Text("Notas") },
                    modifier      = Modifier.fillMaxWidth(),
                    minLines      = 2
                )

                // — Análisis de ventas — solo en edición con productos —
                if (!esNuevo && productosRelacion.isNotEmpty()) {
                    HorizontalDivider()

                    Text(
                        text       = "Ventas por producto",
                        style      = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Selector de periodo
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Periodo.values().forEach { periodo ->
                            FilterChip(
                                selected = periodoSeleccionado == periodo,
                                onClick  = { periodoSeleccionado = periodo },
                                label    = {
                                    Text(
                                        text     = periodo.etiqueta,
                                        style    = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }

                    // — Cabecera de tabla —
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text      = "Producto",
                            style     = MaterialTheme.typography.labelSmall,
                            color     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier  = Modifier.weight(1f)
                        )
                        Text(
                            text      = "Stock",
                            style     = MaterialTheme.typography.labelSmall,
                            color     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier  = Modifier.width(52.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text      = "Vendidas",
                            style     = MaterialTheme.typography.labelSmall,
                            color     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier  = Modifier.width(60.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text      = "¿Pedir?",
                            style     = MaterialTheme.typography.labelSmall,
                            color     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier  = Modifier.width(52.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    // — Filas de productos —
                    productosRelacion.forEach { relacion ->
                        val producto = todosLosProductos
                            .find { it.codigoBarras == relacion.codigoBarras }

                        val totalVendido by movimientoViewModel
                            .ventasDeProductoEnRango(relacion.codigoBarras, desde, hasta)
                            .collectAsState(initial = 0.0)

                        FilaProductoAnalisis(
                            nombre         = producto?.nombre ?: relacion.codigoBarras,
                            stockActual    = producto?.stockActual ?: 0.0,
                            stockMinimo    = producto?.stockMinimo ?: 0.0,
                            unidad         = producto?.unidadMedida ?: "ud",
                            totalVendido   = totalVendido,
                            fechaCaducidad = producto?.fechaCaducidad,
                            onDesvincular  = {
                                proveedorViewModel.desvincularProducto(relacion)
                            }
                        )
                    }
                }

                // — Botón vincular producto — solo en edición
                if (!esNuevo) {
                    OutlinedButton(
                        onClick  = { mostrarVincularProducto = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Vincular producto")
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!esNuevo) {
                    IconButton(onClick = { mostrarConfirmEliminar = true }) {
                        Icon(
                            imageVector        = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint               = RojoAlerta
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
                Row {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (nombre.isBlank()) return@Button
                            onGuardar(
                                proveedor.copy(
                                    nombre   = nombre.trim(),
                                    telefono = telefono.trim(),
                                    email    = email.trim(),
                                    notas    = notas.trim()
                                )
                            )
                        }
                    ) { Text("Guardar") }
                }
            }
        }
    )

    // — Diálogo vincular productos — FUERA del AlertDialog principal
    if (mostrarVincularProducto) {
        // Códigos ya vinculados para excluirlos
        val yaVinculados = productosRelacion.map { it.codigoBarras }.toSet()
        val disponibles  = todosLosProductos
            .filter { it.codigoBarras !in yaVinculados }
            .map    { it.codigoBarras to it.nombre }

        DialogoVincularProductos(
            todosLosProductos = disponibles,
            onVincular        = { codigosSeleccionados ->
                codigosSeleccionados.forEach { codigo ->
                    proveedorViewModel.vincularProducto(
                        ProductoProveedorEntity(
                            codigoBarras = codigo,
                            proveedorId  = proveedor.id,
                            precioCompra = 0.0,
                            precioVenta  = 0.0,
                            esPrincipal  = productosRelacion.isEmpty()
                        )
                    )
                }
                mostrarVincularProducto = false
            },
            onDismiss = { mostrarVincularProducto = false }
        )
    }
}

// — Fila con swipe to dismiss —
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaProductoAnalisis(
    nombre: String,
    stockActual: Double,
    stockMinimo: Double,
    unidad: String,
    totalVendido: Double,
    fechaCaducidad: Long?,
    onDesvincular: () -> Unit
) {
    val convienePedir = stockActual <= 1.5 * stockMinimo

    val estado = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onDesvincular()
                true
            } else false
        },
        positionalThreshold = { it * 0.4f }
    )

    SwipeToDismissBox(
        state                       = estado,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent           = {
            val color by animateColorAsState(
                targetValue = if (estado.dismissDirection == SwipeToDismissBoxValue.StartToEnd)
                    RojoAlerta else androidx.compose.ui.graphics.Color.Transparent,
                label = "swipe_color"
            )
            Row(
                modifier              = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(start = 16.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector        = Icons.Default.Delete,
                    contentDescription = "Desvincular",
                    tint               = androidx.compose.ui.graphics.Color.White,
                    modifier           = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text       = "Desvincular",
                    style      = MaterialTheme.typography.labelMedium,
                    color      = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nombre + fecha de caducidad
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text       = nombre,
                        style      = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color      = if (convienePedir) RojoAlerta
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines   = 2,
                        overflow   = TextOverflow.Ellipsis
                    )
                    fechaCaducidad?.let { epoch ->
                        val diasRestantes = (epoch - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
                        val colorFecha = when {
                            diasRestantes < 0   -> RojoAlerta
                            diasRestantes <= 7  -> RojoAlerta
                            diasRestantes <= 30 -> AmarilloAviso
                            else                -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val textoFecha = when {
                            diasRestantes < 0   -> "Vencido"
                            diasRestantes == 0L -> "Caduca hoy"
                            else -> "Cad. ${SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault()).format(java.util.Date(epoch))}"
                        }
                        Text(
                            text  = textoFecha,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorFecha
                        )
                    }
                }
                // Stock
                Text(
                    text      = formatearDecimal(stockActual),
                    style     = MaterialTheme.typography.bodySmall,
                    color     = if (convienePedir) RojoAlerta else VerdeStock,
                    modifier  = Modifier.width(52.dp),
                    textAlign = TextAlign.Center
                )
                // Vendidas
                Text(
                    text      = formatearDecimal(totalVendido),
                    style     = MaterialTheme.typography.bodySmall,
                    color     = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier  = Modifier.width(60.dp),
                    textAlign = TextAlign.Center
                )
                // ¿Pedir?
                Text(
                    text       = if (convienePedir) "✓" else "✗",
                    style      = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color      = if (convienePedir) VerdeStock else RojoAlerta,
                    modifier   = Modifier.width(52.dp),
                    textAlign  = TextAlign.Center
                )
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
}

// — Enum de periodos —
enum class Periodo(val etiqueta: String) {
    HOY("Hoy"),
    SEMANA("7 días"),
    ESTE_MES("30 días"),
    TRES_MESES("90 días");

    fun rango(): Pair<Long, Long> {
        val hasta = System.currentTimeMillis()
        val desde = when (this) {
            HOY -> Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            SEMANA     -> hasta - (7L * 24 * 60 * 60 * 1000)
            ESTE_MES   -> Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            TRES_MESES -> hasta - (90L * 24 * 60 * 60 * 1000)
        }
        return desde to hasta
    }
}

private fun formatearDecimal(valor: Double): String =
    if (valor == valor.toLong().toDouble()) valor.toLong().toString()
    else String.format("%.2f", valor)

// — Diálogo vincular MÚLTIPLES productos con checkboxes y búsqueda —
@Composable
private fun DialogoVincularProductos(
    todosLosProductos: List<Pair<String, String>>,
    onVincular: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val seleccionados = remember { mutableStateListOf<String>() }
    var textoBusqueda by remember { mutableStateOf("") }

    val productosFiltrados = remember(textoBusqueda) {
        if (textoBusqueda.isBlank()) todosLosProductos
        else todosLosProductos.filter { (_, nombre) ->
            nombre.contains(textoBusqueda, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Vincular productos", fontWeight = FontWeight.Bold)
                if (seleccionados.isNotEmpty()) {
                    Text(
                        text  = "${seleccionados.size} seleccionado${if (seleccionados.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                // Búsqueda
                OutlinedTextField(
                    value         = textoBusqueda,
                    onValueChange = { textoBusqueda = it },
                    label         = { Text("Buscar producto") },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true,
                    trailingIcon  = {
                        if (textoBusqueda.isNotBlank()) {
                            IconButton(onClick = { textoBusqueda = "" }) {
                                Icon(
                                    imageVector        = Icons.Default.Close,
                                    contentDescription = "Limpiar"
                                )
                            }
                        }
                    }
                )

                // Lista con checkboxes
                Column(
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (productosFiltrados.isEmpty()) {
                        Text(
                            text     = if (todosLosProductos.isEmpty())
                                "Todos los productos ya están vinculados"
                            else
                                "Sin resultados",
                            style    = MaterialTheme.typography.bodySmall,
                            color    = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        productosFiltrados.forEach { (codigo, nombre) ->
                            val estaSeleccionado = codigo in seleccionados
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked         = estaSeleccionado,
                                    onCheckedChange = {
                                        if (estaSeleccionado) seleccionados.remove(codigo)
                                        else seleccionados.add(codigo)
                                    }
                                )
                                Text(
                                    text     = nombre,
                                    style    = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick  = { if (seleccionados.isNotEmpty()) onVincular(seleccionados.toList()) },
                    enabled  = seleccionados.isNotEmpty()
                ) {
                    Text("Vincular (${seleccionados.size})")
                }
            }
        }
    )
}
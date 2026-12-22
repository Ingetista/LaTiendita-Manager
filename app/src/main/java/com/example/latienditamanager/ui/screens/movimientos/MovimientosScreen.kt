package com.example.latienditamanager.ui.screens.movimientos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.latienditamanager.data.local.entity.MovimientoEntity
import com.example.latienditamanager.data.local.entity.TipoMovimiento
import com.example.latienditamanager.ui.components.AppTopBar
import com.example.latienditamanager.ui.theme.*
import com.example.latienditamanager.viewmodel.MovimientoViewModel
import com.example.latienditamanager.viewmodel.ProductoViewModel
import java.text.SimpleDateFormat
import java.util.*

private enum class ModoSeccionMovimientos(val etiqueta: String) {
    HISTORIAL("Historial"),
    MAS_VENDIDOS("Más vendidos")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimientosScreen(
    movimientoViewModel: MovimientoViewModel,
    productoViewModel: ProductoViewModel,
    onNavigateBack: () -> Unit
) {
    val movimientos  by movimientoViewModel.movimientos.collectAsState()
    val masVendidos  by movimientoViewModel.masVendidos.collectAsState()
    val desde        by movimientoViewModel.desde.collectAsState()
    val hasta        by movimientoViewModel.hasta.collectAsState()
    val productos by productoViewModel.productos.collectAsState()
    var textoBusqueda by remember { mutableStateOf("") }
    var mostrarDialogoFechas by remember { mutableStateOf(false) }
    val nombrePorCodigo = remember(productos) {
        productos.associate { it.codigoBarras to it.nombre }
    }
    val movimientosFiltrados = remember(movimientos, textoBusqueda, nombrePorCodigo) {
        if (textoBusqueda.isBlank()) movimientos
        else movimientos.filter { movimiento ->
            val nombre = nombrePorCodigo[movimiento.codigoBarras] ?: movimiento.codigoBarras
            nombre.contains(textoBusqueda, ignoreCase = true)
        }
    }
    var modoSeccion by remember { mutableStateOf(ModoSeccionMovimientos.HISTORIAL) }
    val masVendidosFiltrados = remember(masVendidos, textoBusqueda, nombrePorCodigo) {
        val base = if (textoBusqueda.isBlank()) masVendidos
        else masVendidos.filter { resumen ->
            val nombre = nombrePorCodigo[resumen.codigoBarras] ?: resumen.codigoBarras
            nombre.contains(textoBusqueda, ignoreCase = true)
        }
        base.sortedByDescending { it.totalVendido }
    }

    // — Modo selección —
    var modoSeleccion by remember { mutableStateOf(false) }
    val idsSeleccionados = remember { mutableStateListOf<Int>() }

    // Suma de cantidades de los movimientos seleccionados (en valor absoluto,
    // para que ventas y entradas sumen como unidades positivas)
    val totalSeleccionado = remember(idsSeleccionados.toList(), movimientosFiltrados) {
        val ids = idsSeleccionados.toSet()
        movimientosFiltrados
            .filter { it.id in ids }
            .sumOf { kotlin.math.abs(it.cantidad) }
    }

    fun salirDeModoSeleccion() {
        modoSeleccion = false
        idsSeleccionados.clear()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                titulo         = if (modoSeleccion) "${idsSeleccionados.size} seleccionados" else "Movimientos",
                onNavigateBack = if (modoSeleccion) ({ salirDeModoSeleccion() }) else onNavigateBack,
                acciones = {
                    if (modoSeleccion) {
                        IconButton(onClick = { salirDeModoSeleccion() }) {
                            Icon(
                                imageVector        = Icons.Default.Close,
                                contentDescription = "Cancelar selección",
                                tint               = TextoBlanco
                            )
                        }
                    } else {
                        IconButton(onClick = { modoSeleccion = true }) {
                            Icon(
                                imageVector        = Icons.Default.CheckCircle,
                                contentDescription = "Seleccionar movimientos",
                                tint               = TextoBlanco
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (modoSeleccion && idsSeleccionados.isNotEmpty()) {
                Surface(
                    modifier       = Modifier.navigationBarsPadding(),
                    color          = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text  = "${idsSeleccionados.size} seleccionados",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                            Text(
                                text       = "Total: ${formatearDecimal(totalSeleccionado)} ud",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color      = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        TextButton(onClick = { idsSeleccionados.clear() }) {
                            Text("Limpiar")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {

            // — Selector de rango de fechas —
            item {
                Card(
                    onClick  = { mostrarDialogoFechas = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment      = Alignment.CenterVertically,
                            horizontalArrangement  = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector        = Icons.Default.DateRange,
                                contentDescription = null,
                                tint               = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column {
                                Text(
                                    text  = "Periodo seleccionado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                        .copy(alpha = 0.7f)
                                )
                                Text(
                                    text  = "${formatearFecha(desde)}  →  ${formatearFecha(hasta)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Icon(
                            imageVector        = Icons.Default.Edit,
                            contentDescription = "Cambiar fechas",
                            tint               = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // — Barra de búsqueda —
            item {
                OutlinedTextField(
                    value         = textoBusqueda,
                    onValueChange = { textoBusqueda = it },
                    modifier      = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder   = { Text("Buscar producto...") },
                    leadingIcon   = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon  = {
                        if (textoBusqueda.isNotBlank()) {
                            IconButton(onClick = { textoBusqueda = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    shape      = MaterialTheme.shapes.medium
                )
            }

            // — Checkbox maestro: seleccionar todos los resultados de la búsqueda —
            // Solo aparece en modo selección y dentro de la pestaña Historial,
            // que es donde tiene sentido sumar cantidades.
            if (modoSeleccion && modoSeccion == ModoSeccionMovimientos.HISTORIAL && movimientosFiltrados.isNotEmpty()) {
                item {
                    val todosSeleccionados = movimientosFiltrados.all { it.id in idsSeleccionados }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = todosSeleccionados,
                            onCheckedChange = { marcar ->
                                if (marcar) {
                                    val idsNuevos = movimientosFiltrados.map { it.id }
                                    idsSeleccionados.clear()
                                    idsSeleccionados.addAll(idsNuevos)
                                } else {
                                    idsSeleccionados.clear()
                                }
                            }
                        )
                        Text(
                            text  = if (textoBusqueda.isBlank())
                                "Seleccionar todos (${movimientosFiltrados.size})"
                            else
                                "Seleccionar todos los resultados (${movimientosFiltrados.size})",
                            style      = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // — Ranking más vendidos — se oculta en modo selección para no estorbar —
            if (!modoSeleccion && masVendidos.isNotEmpty()) {
                item {
                    Text(
                        text       = "Más vendidos en el periodo",
                        style      = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier   = Modifier.padding(
                            horizontal = 16.dp,
                            vertical   = 4.dp
                        )
                    )
                }
                item {
                    LazyRow(
                        contentPadding        = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(masVendidos.take(10)) { index, resumen ->
                            CardMasVendido(
                                posicion      = index + 1,
                                nombre       = nombrePorCodigo[resumen.codigoBarras] ?: resumen.codigoBarras,
                                totalVendido  = resumen.totalVendido
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // — Selector de vista: Historial vs. Todos los más vendidos —
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    ModoSeccionMovimientos.entries.forEach { modo ->
                        FilterChip(
                            selected = modoSeccion == modo,
                            onClick  = { modoSeccion = modo },
                            label    = { Text(modo.etiqueta) }
                        )
                    }
                }
            }

            when (modoSeccion) {
                ModoSeccionMovimientos.HISTORIAL -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                text       = "Historial",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text  = "${movimientosFiltrados.size} registros",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (movimientosFiltrados.isEmpty()) {
                        item {
                            Box(
                                modifier         = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text  = if (textoBusqueda.isBlank())
                                        "No hay movimientos en este periodo."
                                    else
                                        "No se encontró \"$textoBusqueda\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = movimientosFiltrados,
                            key   = { it.id }
                        ) { movimiento ->
                            FilaMovimiento(
                                movimiento        = movimiento,
                                nombreProducto    = nombrePorCodigo[movimiento.codigoBarras] ?: movimiento.codigoBarras,
                                modoSeleccion     = modoSeleccion,
                                estaSeleccionado  = movimiento.id in idsSeleccionados,
                                onToggleSeleccion = {
                                    if (movimiento.id in idsSeleccionados)
                                        idsSeleccionados.remove(movimiento.id)
                                    else
                                        idsSeleccionados.add(movimiento.id)
                                },
                                onClickFila = {
                                    if (modoSeleccion) {
                                        if (movimiento.id in idsSeleccionados)
                                            idsSeleccionados.remove(movimiento.id)
                                        else
                                            idsSeleccionados.add(movimiento.id)
                                    } else {
                                        modoSeleccion = true
                                        idsSeleccionados.add(movimiento.id)
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                ModoSeccionMovimientos.MAS_VENDIDOS -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                text       = "Todos los más vendidos",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text  = "${masVendidosFiltrados.size} productos",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (masVendidosFiltrados.isEmpty()) {
                        item {
                            Box(
                                modifier         = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text  = if (textoBusqueda.isBlank())
                                        "No hay ventas registradas en este periodo."
                                    else
                                        "No se encontró \"$textoBusqueda\" entre los vendidos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = masVendidosFiltrados,
                            key   = { index, resumen -> "top_${index}_${resumen.codigoBarras}" }
                        ) { indice, resumen ->
                            FilaProductoMasVendido(
                                posicion       = indice + 1,
                                nombreProducto = nombrePorCodigo[resumen.codigoBarras] ?: resumen.codigoBarras,
                                totalVendido   = resumen.totalVendido,
                                modifier       = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // — Diálogo selector de fechas —
    if (mostrarDialogoFechas) {
        DialogoRangoFechas(
            desdeInicial = desde,
            hastaInicial = hasta,
            onConfirmar  = { nuevoDesde, nuevoHasta ->
                movimientoViewModel.cambiarRango(nuevoDesde, nuevoHasta)
                mostrarDialogoFechas = false
            },
            onDismiss = { mostrarDialogoFechas = false }
        )
    }
}

// — Card ranking más vendidos —
@Composable
private fun CardMasVendido(
    posicion: Int,
    nombre: String,
    totalVendido: Double
) {
    Card(
        modifier = Modifier.width(130.dp),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text       = "#$posicion",
                style      = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color      = MaterialTheme.colorScheme.primary
            )
            Text(
                text       = nombre,
                style      = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines   = 2
            )
            Text(
                text  = "${formatearDecimal(totalVendido)} ud vendidas",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// — Fila de movimiento individual —
@Composable
private fun FilaMovimiento(
    movimiento: MovimientoEntity,
    nombreProducto: String,
    modoSeleccion: Boolean = false,
    estaSeleccionado: Boolean = false,
    onToggleSeleccion: () -> Unit = {},
    onClickFila: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val esEntrada = movimiento.tipo == TipoMovimiento.ENTRADA ||
            movimiento.tipo == TipoMovimiento.AJUSTE_MANUAL

    val colorTipo = when (movimiento.tipo) {
        TipoMovimiento.VENTA         -> RojoAlerta
        TipoMovimiento.ENTRADA       -> VerdeStock
        TipoMovimiento.AJUSTE_MANUAL -> AzulPrincipal
        TipoMovimiento.CADUCIDAD     -> AmarilloAviso
    }

    val iconoTipo = when (movimiento.tipo) {
        TipoMovimiento.VENTA         -> Icons.Default.KeyboardArrowDown
        TipoMovimiento.ENTRADA       -> Icons.Default.KeyboardArrowUp
        TipoMovimiento.AJUSTE_MANUAL -> Icons.Default.Edit
        TipoMovimiento.CADUCIDAD     -> Icons.Default.Warning
    }

    val etiquetaTipo = when (movimiento.tipo) {
        TipoMovimiento.VENTA         -> "Venta"
        TipoMovimiento.ENTRADA       -> "Entrada"
        TipoMovimiento.AJUSTE_MANUAL -> "Ajuste"
        TipoMovimiento.CADUCIDAD     -> "Caducidad"
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (modoSeleccion)
                    it.clickableSinRipple { onClickFila() }
                else
                    it
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // — Checkbox — solo visible en modo selección —
        if (modoSeleccion) {
            Checkbox(
                checked         = estaSeleccionado,
                onCheckedChange = { onToggleSeleccion() }
            )
        }

        // Icono tipo
        Surface(
            shape = MaterialTheme.shapes.small,
            color = colorTipo.copy(alpha = 0.12f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector        = iconoTipo,
                    contentDescription = etiquetaTipo,
                    tint               = colorTipo,
                    modifier           = Modifier.size(20.dp)
                )
            }
        }

        // Datos del movimiento
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text       = etiquetaTipo,
                    style      = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color      = colorTipo
                )
                if (movimiento.origenCsv) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text     = "CSV",
                            style    = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            color    = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            Text(
                text  = nombreProducto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (movimiento.notas.isNotBlank()) {
                Text(
                    text  = movimiento.notas,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Cantidad y fecha
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text       = "${if (esEntrada) "+" else "-"}${formatearDecimal(movimiento.cantidad)}",
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color      = colorTipo
            )
            Text(
                text  = formatearFecha(movimiento.fecha),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilaProductoMasVendido(
    posicion: Int,
    nombreProducto: String,
    totalVendido: Double,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

    Row(
        modifier              = modifier.fillMaxWidth(),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape    = MaterialTheme.shapes.small,
            color    = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text       = "#$posicion",
                    style      = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color      = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            text       = nombreProducto,
            style      = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier   = Modifier.weight(1f)
        )

        Text(
            text       = "${formatearDecimal(totalVendido)} ud",
            style      = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color      = VerdeStock
        )
    }
}

// — Helpers —
private fun formatearFecha(epoch: Long): String =
    SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(epoch))

private fun formatearDecimal(valor: Double): String =
    if (valor == valor.toLong().toDouble())
        valor.toLong().toString()
    else String.format("%.2f", valor)

// Clickable sin el efecto ripple — usado en modo selección para que el toque
// en cualquier parte de la fila (no solo el checkbox) alterne la selección
@Composable
private fun Modifier.clickableSinRipple(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
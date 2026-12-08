package com.example.latienditamanager.ui.screens.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.latienditamanager.R
import com.example.latienditamanager.navigation.Rutas
import com.example.latienditamanager.ui.theme.*
import com.example.latienditamanager.viewmodel.MovimientoViewModel
import com.example.latienditamanager.viewmodel.ProductoViewModel
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.example.latienditamanager.ui.theme.AzulOscuro
import com.example.latienditamanager.ui.theme.AzulPrincipal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    productoViewModel: ProductoViewModel,
    movimientoViewModel: MovimientoViewModel,
    onNavigate: (String) -> Unit
) {
    val stockBajo by productoViewModel.stockBajo.collectAsState()
    val proximosACaducar by productoViewModel.proximosACaducar.collectAsState()
    var mostrarDialogoStockBajo    by remember { mutableStateOf(false) }
    var mostrarDialogoCaducidad    by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier.background(
                    Brush.linearGradient(
                        colors = listOf(AzulPrincipal, AzulOscuro),
                        start  = Offset(0f, 0f),
                        end    = Offset(Float.POSITIVE_INFINITY, 0f)
                    )
                )
            ) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment      = Alignment.CenterVertically,
                            horizontalArrangement  = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter            = painterResource(id = R.drawable.logo_tiendita),
                                contentDescription = "Logo La Tiendita",
                                modifier           = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale       = ContentScale.Crop
                            )
                            Column {
                                Text(
                                    text       = "La Tiendita",
                                    style      = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text  = "Panel de inventario",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor    = androidx.compose.ui.graphics.Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // — Sección de alertas —
            Text(
                text = "Estado del inventario",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaAlerta(
                    modifier    = Modifier.weight(1f),
                    icono       = Icons.Default.Warning,
                    cantidad    = stockBajo.size,
                    etiqueta    = "Stock bajo",
                    colorFondo  = RojoAlerta.copy(alpha = 0.1f),
                    colorIcono  = RojoAlerta,
                    colorTexto  = RojoAlerta,
                    onClick     = { mostrarDialogoStockBajo = true }
                )
                TarjetaAlerta(
                    modifier    = Modifier.weight(1f),
                    icono       = Icons.Default.DateRange,
                    cantidad    = proximosACaducar.size,
                    etiqueta    = "Próx. caducidad",
                    colorFondo  = AmarilloAviso.copy(alpha = 0.1f),
                    colorIcono  = AmarilloAviso,
                    colorTexto  = AmarilloAviso,
                    onClick     = { mostrarDialogoCaducidad = true }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // — Sección de navegación —
            Text(
                text = "Acceso rápido",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BotonNavegacion(
                        modifier  = Modifier.weight(1f),
                        icono     = Icons.Default.List,
                        etiqueta  = "Productos",
                        onClick   = { onNavigate(Rutas.PRODUCTOS) }
                    )
                    BotonNavegacion(
                        modifier  = Modifier.weight(1f),
                        icono     = Icons.Default.Person,
                        etiqueta  = "Proveedores",
                        onClick   = { onNavigate(Rutas.PROVEEDORES) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BotonNavegacion(
                        modifier  = Modifier.weight(1f),
                        icono     = Icons.Default.Menu,
                        etiqueta  = "Movimientos",
                        onClick   = { onNavigate(Rutas.MOVIMIENTOS) }
                    )
                    BotonNavegacion(
                        modifier  = Modifier.weight(1f),
                        icono     = Icons.Default.Add,
                        etiqueta  = "Importar CSV",
                        esAccion  = true,
                        onClick   = { onNavigate(Rutas.IMPORTACION) }
                    )
                }
            }
        }
    }
    if (mostrarDialogoStockBajo) {
        DialogoProductosAlerta(
            titulo    = "Productos con stock bajo",
            productos = stockBajo.map { it.nombre },
            colorTitulo = RojoAlerta,
            onDismiss = { mostrarDialogoStockBajo = false }
        )
    }

    if (mostrarDialogoCaducidad) {
        DialogoProductosAlerta(
            titulo    = "Próximos a caducar",
            productos = proximosACaducar.map {
                val dias = ((it.fechaCaducidad ?: 0L) - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
                val diasTexto = when {
                    dias < 0  -> "Vencido"
                    dias == 0L -> "Hoy"
                    else      -> "En $dias días"
                }
                "${it.nombre}  ·  $diasTexto"
            },
            colorTitulo = AmarilloAviso,
            onDismiss = { mostrarDialogoCaducidad = false }
        )
    }
}

// — Componentes internos —

@Composable
private fun TarjetaAlerta(
    modifier: Modifier = Modifier,
    icono: ImageVector,
    cantidad: Int,
    etiqueta: String,
    colorFondo: androidx.compose.ui.graphics.Color,
    colorIcono: androidx.compose.ui.graphics.Color,
    colorTexto: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier,
        onClick  = onClick,
        colors   = CardDefaults.cardColors(containerColor = colorFondo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = etiqueta,
                tint = colorIcono,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text  = cantidad.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colorTexto
            )
            Text(
                text  = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                color = colorTexto
            )
        }
    }
}

@Composable
private fun BotonNavegacion(
    modifier: Modifier = Modifier,
    icono: ImageVector,
    etiqueta: String,
    esAccion: Boolean = false,
    onClick: () -> Unit
) {
    val colorFondo = if (esAccion)
        MaterialTheme.colorScheme.secondary
    else
        MaterialTheme.colorScheme.primaryContainer

    val colorContenido = if (esAccion)
        MaterialTheme.colorScheme.onSecondary
    else
        MaterialTheme.colorScheme.onPrimaryContainer

    Card(
        modifier = modifier,
        onClick  = onClick,
        colors   = CardDefaults.cardColors(containerColor = colorFondo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector        = icono,
                contentDescription = etiqueta,
                tint               = colorContenido,
                modifier           = Modifier.size(32.dp)
            )
            Text(
                text  = etiqueta,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = colorContenido
            )
        }
    }
}
@Composable
private fun DialogoProductosAlerta(
    titulo: String,
    productos: List<String>,
    colorTitulo: androidx.compose.ui.graphics.Color,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text       = titulo,
                fontWeight = FontWeight.Bold,
                color      = colorTitulo
            )
        },
        text = {
            if (productos.isEmpty()) {
                Text(
                    text  = "No hay productos en esta condición.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    productos.forEach { texto ->
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorTitulo.copy(alpha = 0.15f),
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Text(
                                text  = texto,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
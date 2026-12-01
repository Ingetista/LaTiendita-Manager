package com.example.latienditamanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.latienditamanager.ui.theme.AzulOscuro
import com.example.latienditamanager.ui.theme.AzulPrincipal
import com.example.latienditamanager.ui.theme.TextoBlanco

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    titulo: String,
    onNavigateBack: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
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
                Text(
                    text       = titulo,
                    fontWeight = FontWeight.Bold,
                    color      = TextoBlanco
                )
            },
            navigationIcon = {
                if (onNavigateBack != null) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector        = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint               = TextoBlanco
                        )
                    }
                }
            },
            actions       = acciones,
            colors        = TopAppBarDefaults.topAppBarColors(
                containerColor             = androidx.compose.ui.graphics.Color.Transparent,
                titleContentColor          = TextoBlanco,
                navigationIconContentColor = TextoBlanco,
                actionIconContentColor     = TextoBlanco
            )
        )
    }
}
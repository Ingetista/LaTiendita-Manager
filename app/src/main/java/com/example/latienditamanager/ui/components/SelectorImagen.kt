package com.example.latienditamanager.ui.components

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.UUID
import kotlin.math.max

// Tamaño máximo del lado mayor, para que las imágenes pesen poco
private const val LADO_MAXIMO_PX = 800

@Composable
fun SelectorImagenProducto(
    rutaImagenActual: String?,
    onImagenSeleccionada: (String) -> Unit,
    onImagenEliminada: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var uriTemporalCamara by remember { mutableStateOf<Uri?>(null) }

    fun procesarResultado(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            cargando = true
            error = null
            val rutaFinal = guardarImagenDesdeUri(context, uri)
            cargando = false
            if (rutaFinal != null) onImagenSeleccionada(rutaFinal)
            else error = "No se pudo procesar la imagen"
        }
    }

    // — Launcher de cámara — solo se lanza DESPUÉS de tener permiso —
    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito -> if (exito) procesarResultado(uriTemporalCamara) }

    fun lanzarCamara() {
        val archivo = File(context.cacheDir, "foto_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", archivo
        )
        uriTemporalCamara = uri
        launcherCamara.launch(uri)
    }

    // — Solicitud de permiso de cámara en runtime —
    val launcherPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) lanzarCamara()
        else error = "Sin permiso de cámara no se puede tomar la foto"
    }

    fun solicitarCamaraConPermiso() {
        val yaConcedido = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (yaConcedido) lanzarCamara()
        else launcherPermisoCamara.launch(Manifest.permission.CAMERA)
    }

    // — Launcher de galería —
    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> procesarResultado(uri) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

        // — Miniatura actual —
        if (rutaImagenActual != null) {
            Box {
                val bitmap = remember(rutaImagenActual) {
                    BitmapFactory.decodeFile(rutaImagenActual)?.asImageBitmap()
                }
                if (bitmap != null) {
                    Image(
                        bitmap             = bitmap,
                        contentDescription = "Imagen del producto",
                        modifier           = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale       = ContentScale.Crop
                    )
                    IconButton(
                        onClick  = onImagenEliminada,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(28.dp)
                    ) {
                        Icon(
                            imageVector        = Icons.Default.Close,
                            contentDescription = "Quitar imagen",
                            tint               = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // — Botón cámara —
            OutlinedButton(
                onClick  = { solicitarCamaraConPermiso() },
                modifier = Modifier.weight(1f),
                enabled  = !cargando
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
            }

            // — Botón galería —
            OutlinedButton(
                onClick  = { launcherGaleria.launch("image/*") },
                modifier = Modifier.weight(1f),
                enabled  = !cargando
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            }

            // — Botón pegar desde portapapeles (imagen o URL de texto) —
            OutlinedButton(
                onClick = {
                    scope.launch {
                        cargando = true
                        error = null

                        val resultado = pegarDesdePortapapeles(context)

                        when (resultado) {
                            is ResultadoPegado.Imagen -> {
                                val ruta = guardarBitmap(context, resultado.bitmap)
                                cargando = false
                                onImagenSeleccionada(ruta)
                            }
                            is ResultadoPegado.Url -> {
                                val ruta = descargarImagenDesdeUrl(context, resultado.url)
                                cargando = false
                                if (ruta != null) onImagenSeleccionada(ruta)
                                else error = "No se pudo descargar la imagen del enlace"
                            }
                            ResultadoPegado.Vacio -> {
                                cargando = false
                                error = "El portapapeles está vacío o no contiene una imagen"
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled  = !cargando
            ) {
                if (cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        Text(
            text  = "Cámara · Galería · Pegar imagen copiada",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        error?.let {
            Text(
                text  = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

// — Qué había en el portapapeles —
private sealed class ResultadoPegado {
    data class Imagen(val bitmap: Bitmap) : ResultadoPegado()
    data class Url(val url: String) : ResultadoPegado()
    object Vacio : ResultadoPegado()
}

// Lee el portapapeles del sistema (no el de Compose) para poder inspeccionar
// el ClipData completo, incluyendo un content URI de tipo imagen.
private suspend fun pegarDesdePortapapeles(context: Context): ResultadoPegado {
    return withContext(Dispatchers.IO) {
        try {
            val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager

            val clip = clipboardManager.primaryClip ?: return@withContext ResultadoPegado.Vacio
            if (clip.itemCount == 0) return@withContext ResultadoPegado.Vacio

            val item = clip.getItemAt(0)

            // Caso 1 — el portapapeles trae una imagen (content URI)
            item.uri?.let { uri ->
                val bitmap = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
                if (bitmap != null) return@withContext ResultadoPegado.Imagen(bitmap)
            }

            // Caso 2 — el portapapeles trae texto (posible URL)
            val texto = item.text?.toString()?.trim()
            if (!texto.isNullOrBlank() && texto.startsWith("http")) {
                return@withContext ResultadoPegado.Url(texto)
            }

            ResultadoPegado.Vacio
        } catch (e: Exception) {
            ResultadoPegado.Vacio
        }
    }
}

// — Descarga una imagen desde una URL de texto —
private suspend fun descargarImagenDesdeUrl(context: Context, url: String): String? {
    return withContext(Dispatchers.IO) {
        try {
            val conexion = URL(url).openConnection()
            conexion.connectTimeout = 10_000
            conexion.readTimeout = 10_000
            val bitmap = BitmapFactory.decodeStream(conexion.getInputStream())
                ?: return@withContext null
            guardarBitmap(context, bitmap)
        } catch (e: Exception) {
            null
        }
    }
}

// — Procesa una imagen venida de cámara o galería (ambas llegan como Uri) —
private suspend fun guardarImagenDesdeUri(context: Context, uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            val bitmapCrudo = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return@withContext null

            val bitmap = corregirRotacion(context, uri, bitmapCrudo)
            guardarBitmap(context, bitmap)
        } catch (e: Exception) {
            null
        }
    }
}

// Lee el ángulo de rotación guardado en los metadatos EXIF de la foto
// (la cámara guarda el píxel "acostado" y solo anota cómo debe verse)
// y aplica esa rotación al Bitmap para que se muestre derecho.
private fun corregirRotacion(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    val angulo = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90  -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (e: Exception) {
        0f
    }

    if (angulo == 0f) return bitmap

    val matriz = Matrix().apply { postRotate(angulo) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
}

// — Redimensiona (si hace falta) y guarda el Bitmap comprimido en disco —
private fun guardarBitmap(context: Context, bitmapOriginal: Bitmap): String {
    val bitmap = redimensionarSiNecesario(bitmapOriginal)

    val carpeta = File(context.filesDir, "imagenes_productos")
    if (!carpeta.exists()) carpeta.mkdirs()

    val archivo = File(carpeta, "producto_${UUID.randomUUID()}.jpg")
    archivo.outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
    }
    return archivo.absolutePath
}

// Reduce la imagen si su lado mayor excede LADO_MAXIMO_PX, manteniendo proporción.
// Esto es lo que mantiene el peso de cada imagen entre 50-150 KB aproximadamente.
private fun redimensionarSiNecesario(bitmap: Bitmap): Bitmap {
    val ladoMayor = max(bitmap.width, bitmap.height)
    if (ladoMayor <= LADO_MAXIMO_PX) return bitmap

    val factor = LADO_MAXIMO_PX.toFloat() / ladoMayor
    val nuevoAncho = (bitmap.width * factor).toInt()
    val nuevoAlto = (bitmap.height * factor).toInt()

    return Bitmap.createScaledBitmap(bitmap, nuevoAncho, nuevoAlto, true)
}
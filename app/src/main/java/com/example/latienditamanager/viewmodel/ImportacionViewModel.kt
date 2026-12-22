package com.example.latienditamanager.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.latienditamanager.data.repository.ImportacionRepository
import com.example.latienditamanager.data.repository.ResultadoDeshacer
import com.example.latienditamanager.data.repository.ResultadoImportacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class EstadoImportacion {
    object Inactivo   : EstadoImportacion()
    object Cargando   : EstadoImportacion()
    data class Exito(
        val productosNuevos: Int,
        val movimientosRegistrados: Int,
        val sePuedeDeshacer: Boolean = false
    ) : EstadoImportacion()
    data class Error(val mensaje: String) : EstadoImportacion()
}

sealed class EstadoDeshacer {
    object Inactivo : EstadoDeshacer()
    object Deshaciendo : EstadoDeshacer()
    data class Exito(val productosEliminados: Int, val movimientosEliminados: Int) : EstadoDeshacer()
    data class Error(val mensaje: String) : EstadoDeshacer()
}

class ImportacionViewModel(
    private val importacionRepository: ImportacionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoImportacion>(EstadoImportacion.Inactivo)
    val estado: StateFlow<EstadoImportacion> = _estado.asStateFlow()

    private val _estadoDeshacer = MutableStateFlow<EstadoDeshacer>(EstadoDeshacer.Inactivo)
    val estadoDeshacer: StateFlow<EstadoDeshacer> = _estadoDeshacer.asStateFlow()

    init {
        viewModelScope.launch {
            if (importacionRepository.hayImportacionParaDeshacer()) {
                _estado.value = EstadoImportacion.Exito(
                    productosNuevos        = 0,
                    movimientosRegistrados = 0,
                    sePuedeDeshacer        = true
                )
            }
        }
    }

    fun importar(context: Context, uri: Uri) = viewModelScope.launch {
        _estado.value = EstadoImportacion.Cargando
        _estadoDeshacer.value = EstadoDeshacer.Inactivo   // limpiar resultado de un deshacer anterior

        val resultado = importacionRepository.importarCsv(context, uri)

        _estado.value = when (resultado) {
            is ResultadoImportacion.Exito -> EstadoImportacion.Exito(
                productosNuevos        = resultado.productosNuevos,
                movimientosRegistrados = resultado.movimientosRegistrados,
                sePuedeDeshacer        = resultado.loteImportacionId != null
            )
            is ResultadoImportacion.Error -> EstadoImportacion.Error(resultado.mensaje)
        }
    }

    fun deshacerUltimaImportacion() = viewModelScope.launch {
        _estadoDeshacer.value = EstadoDeshacer.Deshaciendo

        when (val resultado = importacionRepository.deshacerUltimaImportacion()) {
            is ResultadoDeshacer.Exito -> {
                _estadoDeshacer.value = EstadoDeshacer.Exito(
                    productosEliminados    = resultado.productosEliminados,
                    movimientosEliminados  = resultado.movimientosEliminados
                )
                // La importación ya no se puede volver a deshacer
                _estado.value = EstadoImportacion.Inactivo
            }
            is ResultadoDeshacer.Error -> {
                _estadoDeshacer.value = EstadoDeshacer.Error(resultado.mensaje)
            }
        }
    }

    fun resetearEstado() {
        _estado.value = EstadoImportacion.Inactivo
    }

    fun resetearEstadoDeshacer() {
        _estadoDeshacer.value = EstadoDeshacer.Inactivo
    }
}
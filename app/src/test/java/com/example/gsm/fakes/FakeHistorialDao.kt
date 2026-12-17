package com.example.gsm.fakes

import com.example.gsm.data.local.dao.HistorialDao
import com.example.gsm.data.local.entity.HistorialEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlin.math.abs

/**
 * Fake en memoria para HistorialDao usado en pruebas JVM unitarias.
 */
class FakeHistorialDao : HistorialDao {

    val eventos = mutableListOf<HistorialEntity>()
    private val _flow = MutableStateFlow<List<HistorialEntity>>(emptyList())
    private var nextId = 1

    private fun emitir() {
        _flow.value = eventos.toList()
    }

    override suspend fun insertarHistorial(historial: HistorialEntity): Long {
        val id = if (historial.id > 0) historial.id else nextId++
        eventos.add(historial.copy(id = id))
        emitir()
        return id.toLong()
    }

    override fun obtenerHistorialCompleto(solicitudId: Int): Flow<List<HistorialEntity>> =
        _flow.asStateFlow().map { lista ->
            lista.filter { it.solicitudId == solicitudId }.sortedBy { it.fechaCambio }
        }

    override fun obtenerHistorialVisibleCliente(solicitudId: Int): Flow<List<HistorialEntity>> =
        _flow.asStateFlow().map { lista ->
            lista.filter { it.solicitudId == solicitudId && !it.esComentarioInterno }
                .sortedBy { it.fechaCambio }
        }

    override fun obtenerHistorialPorUsuario(usuarioId: Int): Flow<List<HistorialEntity>> =
        _flow.asStateFlow().map { lista ->
            lista.filter { it.usuarioId == usuarioId }.sortedByDescending { it.fechaCambio }
        }

    override suspend fun obtenerUltimaActualizacion(solicitudId: Int): HistorialEntity? =
        eventos.filter { it.solicitudId == solicitudId }.maxByOrNull { it.fechaCambio }

    override suspend fun obtenerPendientesSubida(): List<HistorialEntity> =
        eventos.filter {
            val ev = it.evidenciaAdjunta
            !ev.isNullOrBlank() && !ev.startsWith("http") && !ev.startsWith("file:///demo")
        }

    override suspend fun actualizarEvidencia(id: Int, urlNube: String) {
        val idx = eventos.indexOfFirst { it.id == id }
        if (idx != -1) {
            eventos[idx] = eventos[idx].copy(evidenciaAdjunta = urlNube)
            emitir()
        }
    }

    override suspend fun contarMensajesDuplicados(
        solicitudId: Int,
        fechaCambio: Long,
        comentario: String
    ): Int = eventos.count {
        it.solicitudId == solicitudId &&
            it.comentario == comentario &&
            abs(it.fechaCambio - fechaCambio) < 5000L
    }
}

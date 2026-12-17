package com.example.gsm.fakes

import com.example.gsm.data.local.dao.NotificacionDao
import com.example.gsm.data.local.entity.NotificacionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/**
 * Fake en memoria para NotificacionDao usado en pruebas JVM unitarias.
 */
class FakeNotificacionDao : NotificacionDao {

    val notificaciones = mutableListOf<NotificacionEntity>()
    private val _flow = MutableStateFlow<List<NotificacionEntity>>(emptyList())
    private var nextId = 1

    private fun emitir() {
        _flow.value = notificaciones.toList()
    }

    override suspend fun insertar(notificacion: NotificacionEntity): Long {
        val id = if (notificacion.id > 0) notificacion.id else nextId++
        notificaciones.add(notificacion.copy(id = id))
        emitir()
        return id.toLong()
    }

    override fun obtenerPorUsuario(usuarioId: Int): Flow<List<NotificacionEntity>> =
        _flow.asStateFlow().map { lista ->
            lista.filter { it.usuarioDestinoId == usuarioId }.sortedByDescending { it.fechaCreacion }
        }

    override fun contarNoLeidas(usuarioId: Int): Flow<Int> =
        _flow.asStateFlow().map { lista ->
            lista.count { it.usuarioDestinoId == usuarioId && !it.leida }
        }

    override suspend fun marcarComoLeida(id: Int) {
        val idx = notificaciones.indexOfFirst { it.id == id }
        if (idx != -1) {
            notificaciones[idx] = notificaciones[idx].copy(leida = true)
            emitir()
        }
    }

    override suspend fun marcarTodasComoLeidas(usuarioId: Int) {
        notificaciones.replaceAll {
            if (it.usuarioDestinoId == usuarioId) it.copy(leida = true) else it
        }
        emitir()
    }
}

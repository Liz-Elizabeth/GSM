package com.example.gsm.viewmodel

import com.example.gsm.data.local.entity.SolicitudEntity
import com.example.gsm.data.local.entity.UsuarioEntity
import com.example.gsm.data.model.CategoriaSolicitud
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.data.model.RolUsuario
import com.example.gsm.data.model.Usuario
import com.example.gsm.data.repository.GsmRepository
import com.example.gsm.data.repository.HistorialRepository
import com.example.gsm.data.repository.NotificacionRepository
import com.example.gsm.data.repository.SolicitudLocalRepository
import com.example.gsm.data.repository.UsuarioRepository
import com.example.gsm.fakes.FakeHistorialDao
import com.example.gsm.fakes.FakeNotificacionDao
import com.example.gsm.fakes.FakeSolicitudDao
import com.example.gsm.fakes.FakeUsuarioDao
import com.example.gsm.ui.viewmodel.DetalleSolicitudViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de DetalleSolicitudViewModel: carga de detalle, edición de referencia y transiciones.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DetalleSolicitudViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var solicitudDao: FakeSolicitudDao
    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var vm: DetalleSolicitudViewModel

    private val cliente = Usuario(id = 1, nombre = "Camila", correo = "c@pyme.cl", password = "1", rol = RolUsuario.CLIENTE)
    private val admin = Usuario(id = 2, nombre = "Roberto", correo = "a@gsm.cl", password = "1", rol = RolUsuario.ADMINISTRADOR)
    private val tecnico = Usuario(id = 3, nombre = "Diego", correo = "t@gsm.cl", password = "1", rol = RolUsuario.TECNICO)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        solicitudDao = FakeSolicitudDao()
        usuarioDao = FakeUsuarioDao()
        runBlocking {
            usuarioDao.insertarUsuario(UsuarioEntity(id = 3, nombre = "Diego", correo = "t@gsm.cl", password = "1", rol = "TECNICO"))
            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 5,
                    codigoSeguimiento = "SOL-2026-1005",
                    titulo = "Falla impresora red",
                    descripcion = "Sin respuesta TCP 9100",
                    categoria = CategoriaSolicitud.INCIDENTE_TECNICO.name,
                    clienteId = 1,
                    estado = EstadoSolicitud.RECIBIDA.name,
                    prioridad = PrioridadSolicitud.MEDIA.name,
                    referencia = "Oficina 2"
                )
            )
        }
        val repo = GsmRepository(
            localRepo = SolicitudLocalRepository(solicitudDao, usuarioDao),
            historialRepo = HistorialRepository(FakeHistorialDao()),
            notificacionRepo = NotificacionRepository(FakeNotificacionDao()),
            usuarioDao = usuarioDao
        )
        vm = DetalleSolicitudViewModel(repo, UsuarioRepository(usuarioDao))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargarDetalle_yActualizarReferenciaRefrescaEstado() = runTest(testDispatcher) {
        vm.cargarDetalle(5, RolUsuario.CLIENTE)
        advanceUntilIdle()

        assertFalse(vm.cargando)
        assertNotNull(vm.solicitud)
        assertEquals("Oficina 2", vm.solicitud?.referencia)
        assertEquals(1, vm.tecnicosDisponibles.size)

        vm.actualizarInformacion(
            solicitudId = 5,
            nuevoTitulo = "Falla impresora red actualizada",
            nuevaDescripcion = "Sigue sin responder TCP 9100",
            usuario = cliente,
            nuevaReferencia = "Sucursal Norte · Caja 4"
        )
        advanceUntilIdle()

        assertEquals("Solicitud actualizada correctamente.", vm.mensaje)
        assertEquals("Sucursal Norte · Caja 4", vm.solicitud?.referencia)
        assertEquals("Falla impresora red actualizada", vm.solicitud?.titulo)
    }

    @Test
    fun clasificarYResolverDesdeViewModelActualizaEstadoYHistorial() = runTest(testDispatcher) {
        vm.clasificarYPriorizar(5, CategoriaSolicitud.CONSULTA, PrioridadSolicitud.URGENTE, admin)
        advanceUntilIdle()
        assertEquals(EstadoSolicitud.EN_REVISION, vm.solicitud?.estado)
        assertEquals(PrioridadSolicitud.URGENTE, vm.solicitud?.prioridad)

        vm.registrarResolucion(5, tecnico, "Cola de impresión reiniciada")
        advanceUntilIdle()
        assertEquals(EstadoSolicitud.RESUELTA, vm.solicitud?.estado)
        assertEquals(2, vm.historial.size)
    }
}

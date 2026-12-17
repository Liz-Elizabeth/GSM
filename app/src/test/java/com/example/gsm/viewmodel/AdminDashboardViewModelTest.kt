package com.example.gsm.viewmodel

import com.example.gsm.data.local.entity.SolicitudEntity
import com.example.gsm.data.local.entity.UsuarioEntity
import com.example.gsm.data.model.CategoriaSolicitud
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.data.model.RolUsuario
import com.example.gsm.data.repository.GsmRepository
import com.example.gsm.data.repository.HistorialRepository
import com.example.gsm.data.repository.NotificacionRepository
import com.example.gsm.data.repository.SolicitudLocalRepository
import com.example.gsm.data.repository.UsuarioRepository
import com.example.gsm.fakes.FakeHistorialDao
import com.example.gsm.fakes.FakeNotificacionDao
import com.example.gsm.fakes.FakeSolicitudDao
import com.example.gsm.fakes.FakeUsuarioDao
import com.example.gsm.ui.viewmodel.AdminDashboardViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de AdminDashboardViewModel: conteo de métricas SLA y alta del 4.o rol Supervisor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminDashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var solicitudDao: FakeSolicitudDao
    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var vm: AdminDashboardViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        solicitudDao = FakeSolicitudDao()
        usuarioDao = FakeUsuarioDao()
        val pasado = System.currentTimeMillis() - 3600_000L
        runBlocking {
            usuarioDao.insertarUsuario(UsuarioEntity(id = 2, nombre = "Admin", correo = "a@gsm.cl", password = "1", rol = "ADMINISTRADOR"))
            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 1, codigoSeguimiento = "SOL-1", titulo = "A", descripcion = "d",
                    categoria = CategoriaSolicitud.DESARROLLO_WEB.name, clienteId = 1,
                    estado = EstadoSolicitud.RECIBIDA.name, prioridad = PrioridadSolicitud.URGENTE.name,
                    fechaLimite = pasado
                )
            )
            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 2, codigoSeguimiento = "SOL-2", titulo = "B", descripcion = "d",
                    categoria = CategoriaSolicitud.HOSTING.name, clienteId = 1,
                    estado = EstadoSolicitud.CERRADA.name, prioridad = PrioridadSolicitud.MEDIA.name,
                    calificacionCliente = 5
                )
            )
        }
        val repo = GsmRepository(
            localRepo = SolicitudLocalRepository(solicitudDao, usuarioDao),
            historialRepo = HistorialRepository(FakeHistorialDao()),
            notificacionRepo = NotificacionRepository(FakeNotificacionDao()),
            usuarioDao = usuarioDao
        )
        vm = AdminDashboardViewModel(repo, UsuarioRepository(usuarioDao))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun metricasInicialesYCreacionUsuarioSupervisorFuncionan() = runTest(testDispatcher) {
        advanceUntilIdle()

        assertEquals(1, vm.recibidas)
        assertEquals(1, vm.cerradas)
        assertEquals(1, vm.atrasadas)
        assertEquals(1, vm.prioridadUrgente)
        assertEquals(1, vm.prioridadMedia)
        assertEquals(5.0, vm.promedioCsat ?: 0.0, 0.01)

        var callbackOk = false
        vm.crearUsuario(
            nombre = "Sofía Auditoría",
            correo = "sofia.auditor@gsm.cl",
            rol = RolUsuario.SUPERVISOR,
            empresa = "GSM Calidad",
            telefono = "+56912345678",
            onExito = { callbackOk = true }
        )
        advanceUntilIdle()

        assertTrue(callbackOk)
        assertTrue(vm.listaUsuarios.any { it.correo == "sofia.auditor@gsm.cl" && it.rol == RolUsuario.SUPERVISOR })
    }
}

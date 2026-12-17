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
import com.example.gsm.fakes.FakeHistorialDao
import com.example.gsm.fakes.FakeNotificacionDao
import com.example.gsm.fakes.FakeSolicitudDao
import com.example.gsm.fakes.FakeUsuarioDao
import com.example.gsm.ui.viewmodel.SolicitudViewModel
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de SolicitudViewModel: filtrado RBAC para los 4 roles, búsqueda y estados activos/archivados.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SolicitudViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var solicitudDao: FakeSolicitudDao
    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var vm: SolicitudViewModel

    private val clienteAlfa = Usuario(id = 1, nombre = "Camila", correo = "c1@alfa.cl", password = "1", rol = RolUsuario.CLIENTE, empresa = "Alfa")
    private val tecnico = Usuario(id = 3, nombre = "Diego", correo = "t1@gsm.cl", password = "1", rol = RolUsuario.TECNICO)
    private val admin = Usuario(id = 2, nombre = "Roberto", correo = "a@gsm.cl", password = "1", rol = RolUsuario.ADMINISTRADOR)
    private val supervisor = Usuario(id = 6, nombre = "Sofía", correo = "s@gsm.cl", password = "1", rol = RolUsuario.SUPERVISOR)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        solicitudDao = FakeSolicitudDao()
        usuarioDao = FakeUsuarioDao()
        runBlocking {
            usuarioDao.insertarUsuario(UsuarioEntity(id = 1, nombre = "Camila", correo = "c1@alfa.cl", password = "1", rol = "CLIENTE", empresa = "Alfa"))
            usuarioDao.insertarUsuario(UsuarioEntity(id = 10, nombre = "Luis", correo = "c2@alfa.cl", password = "1", rol = "CLIENTE", empresa = "Alfa"))
            usuarioDao.insertarUsuario(UsuarioEntity(id = 20, nombre = "Otro", correo = "o@beta.cl", password = "1", rol = "CLIENTE", empresa = "Beta"))

            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 1, codigoSeguimiento = "SOL-2026-1001", titulo = "Ticket Alfa Activo",
                    descripcion = "d1", categoria = CategoriaSolicitud.DESARROLLO_WEB.name,
                    clienteId = 1, tecnicoId = 3, estado = EstadoSolicitud.EN_PROCESO.name,
                    prioridad = PrioridadSolicitud.ALTA.name, referencia = "Ref 1"
                )
            )
            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 2, codigoSeguimiento = "SOL-2026-1002", titulo = "Ticket Colega Alfa",
                    descripcion = "d2", categoria = CategoriaSolicitud.CONSULTA.name,
                    clienteId = 10, tecnicoId = 4, estado = EstadoSolicitud.RECIBIDA.name,
                    prioridad = PrioridadSolicitud.MEDIA.name, referencia = "Ref 2"
                )
            )
            solicitudDao.insertarSolicitud(
                SolicitudEntity(
                    id = 3, codigoSeguimiento = "SOL-2026-1003", titulo = "Ticket Beta Cerrado",
                    descripcion = "d3", categoria = CategoriaSolicitud.SOPORTE_CORREO.name,
                    clienteId = 20, tecnicoId = 3, estado = EstadoSolicitud.CERRADA.name,
                    prioridad = PrioridadSolicitud.BAJA.name, referencia = "Ref 3"
                )
            )
        }
        val repo = GsmRepository(
            localRepo = SolicitudLocalRepository(solicitudDao, usuarioDao),
            historialRepo = HistorialRepository(FakeHistorialDao()),
            notificacionRepo = NotificacionRepository(FakeNotificacionDao()),
            usuarioDao = usuarioDao
        )
        vm = SolicitudViewModel(repo)
    }

    @After
    fun tearDown() {
        vm.limpiarSesion()
        Dispatchers.resetMain()
    }

    @Test
    fun cargarSolicitudes_clienteVeTicketsDeSuEmpresaYTecnicoSoloAsignados() = runTest(testDispatcher) {
        vm.cargarSolicitudes(clienteAlfa)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), vm.listaSolicitudes.map { it.id }.sorted())

        vm.cargarSolicitudes(tecnico)
        advanceUntilIdle()
        assertEquals(listOf(1, 3), vm.listaSolicitudes.map { it.id }.sorted())
        assertEquals(listOf(1), vm.solicitudesActivas.map { it.id })
        assertEquals(listOf(3), vm.solicitudesArchivadas.map { it.id })
    }

    @Test
    fun cargarSolicitudes_adminYSupervisorVenTodosYFiltranPorTextoYQr() = runTest(testDispatcher) {
        vm.cargarSolicitudes(supervisor)
        advanceUntilIdle()
        assertEquals(3, vm.listaSolicitudes.size)

        vm.cambiarTextoBusqueda("Colega", admin)
        assertEquals(listOf(2), vm.listaSolicitudes.map { it.id })

        var encontradaId: Int? = null
        vm.buscarPorQr("SOL-2026-1003", alEncontrar = { encontradaId = it }, alFallar = {})
        advanceUntilIdle()
        assertEquals(3, encontradaId)

        var falloQr = false
        vm.buscarPorQr("SOL-NO-EXISTE", alEncontrar = {}, alFallar = { falloQr = true })
        advanceUntilIdle()
        assertEquals(true, falloQr)

        vm.limpiarSesion()
        assertEquals(0, vm.listaSolicitudes.size)
        assertNull(vm.estadoFiltro)
    }
}

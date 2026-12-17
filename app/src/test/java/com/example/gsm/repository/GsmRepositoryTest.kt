package com.example.gsm.repository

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de GsmRepository (reglas RBAC de los 4 roles, SLA, flujo de estados y trazabilidad).
 */
class GsmRepositoryTest {

    private lateinit var solicitudDao: FakeSolicitudDao
    private lateinit var historialDao: FakeHistorialDao
    private lateinit var notificacionDao: FakeNotificacionDao
    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var repo: GsmRepository

    private val cliente = Usuario(
        id = 1,
        nombre = "Camila Rojas",
        correo = "cliente@pyme.cl",
        password = "1",
        rol = RolUsuario.CLIENTE,
        empresa = "Pyme Alfa",
        ticketsDisponibles = 2
    )
    private val admin = Usuario(id = 2, nombre = "Roberto", correo = "admin@gsm.cl", password = "1", rol = RolUsuario.ADMINISTRADOR)
    private val tecnico = Usuario(id = 3, nombre = "Diego", correo = "tecnico1@gsm.cl", password = "1", rol = RolUsuario.TECNICO)
    private val supervisor = Usuario(id = 6, nombre = "Sofía", correo = "supervisor@gsm.cl", password = "1", rol = RolUsuario.SUPERVISOR)

    @Before
    fun setUp() {
        solicitudDao = FakeSolicitudDao()
        historialDao = FakeHistorialDao()
        notificacionDao = FakeNotificacionDao()
        usuarioDao = FakeUsuarioDao()

        runBlocking {
            usuarioDao.insertarUsuario(
                UsuarioEntity(
                    id = 1,
                    nombre = cliente.nombre,
                    correo = cliente.correo,
                    password = "1234",
                    rol = RolUsuario.CLIENTE.name,
                    empresa = cliente.empresa,
                    ticketsDisponibles = 2
                )
            )
            usuarioDao.insertarUsuario(
                UsuarioEntity(
                    id = 3,
                    nombre = tecnico.nombre,
                    correo = tecnico.correo,
                    password = "1234",
                    rol = RolUsuario.TECNICO.name
                )
            )
        }

        repo = GsmRepository(
            localRepo = SolicitudLocalRepository(solicitudDao, usuarioDao),
            historialRepo = HistorialRepository(historialDao),
            notificacionRepo = NotificacionRepository(notificacionDao),
            usuarioDao = usuarioDao
        )
    }

    @Test
    fun crearSolicitud_exigeReferenciaDescuentaCuotaYCalculaSla() = runBlocking {
        val sinRef = repo.crearSolicitud(
            titulo = "Sin referencia",
            descripcion = "Detalle válido",
            categoria = CategoriaSolicitud.CONSULTA,
            cliente = cliente,
            referencia = "   "
        )
        assertTrue(sinRef.isFailure)

        val creada = repo.crearSolicitud(
            titulo = "Error TLS correo",
            descripcion = "Certificado expirado en servidor IMAP",
            categoria = CategoriaSolicitud.SOPORTE_CORREO,
            prioridad = PrioridadSolicitud.URGENTE,
            cliente = cliente,
            referencia = "Piso 3 · Sucursal Centro"
        ).getOrThrow()

        assertEquals(EstadoSolicitud.RECIBIDA, creada.estado)
        assertEquals("Piso 3 · Sucursal Centro", creada.referencia)
        assertNotNull(creada.fechaLimite)
        assertEquals(creada.fechaCreacion + 6L * 3600_000L, creada.fechaLimite)
        assertEquals(1, usuarioDao.obtenerUsuarioPorId(cliente.id)?.ticketsDisponibles)
    }

    @Test
    fun rbac_supervisorNoPuedeClasificarAsignarAvanzarNiCancelar() = runBlocking {
        val ticket = repo.crearSolicitud(
            titulo = "Caída VPN",
            descripcion = "No conecta túnel IPsec",
            categoria = CategoriaSolicitud.INCIDENTE_TECNICO,
            cliente = cliente,
            referencia = "Router Matriz"
        ).getOrThrow()

        assertTrue(repo.clasificarYPriorizar(ticket.id, CategoriaSolicitud.ACCESO_CONFIGURACION, PrioridadSolicitud.ALTA, supervisor).isFailure)
        assertTrue(repo.asignarTecnico(ticket.id, tecnico.id, supervisor).isFailure)
        assertTrue(repo.registrarAvance(ticket.id, supervisor, "Intento de avance").isFailure)
        assertTrue(repo.solicitarInformacion(ticket.id, supervisor, "Intento de info").isFailure)
        assertTrue(repo.registrarResolucion(ticket.id, supervisor, "Intento cierre técnico").isFailure)
        assertTrue(repo.confirmarCierre(ticket.id, supervisor, true, 5).isFailure)
        assertTrue(repo.cancelar(ticket.id, supervisor, "Intento cancelación").isFailure)
    }

    @Test
    fun cicloCompleto_conNotasInternasFiltradasParaClienteYVisiblesParaSupervisor() = runBlocking {
        val ticket = repo.crearSolicitud(
            titulo = "Servidor lento",
            descripcion = "CPU al 100% en horarios peak",
            categoria = CategoriaSolicitud.HOSTING,
            cliente = cliente,
            referencia = "Rack B2"
        ).getOrThrow()

        assertTrue(repo.clasificarYPriorizar(ticket.id, CategoriaSolicitud.HOSTING, PrioridadSolicitud.ALTA, admin).isSuccess)
        assertEquals(EstadoSolicitud.EN_REVISION, repo.obtenerPorId(ticket.id)?.estado)

        assertTrue(repo.asignarTecnico(ticket.id, tecnico.id, admin).isSuccess)
        assertEquals(EstadoSolicitud.ASIGNADA, repo.obtenerPorId(ticket.id)?.estado)
        assertTrue(notificacionDao.notificaciones.any { it.usuarioDestinoId == tecnico.id && it.tipoEvento == "ASIGNACION" })

        assertTrue(repo.registrarAvance(ticket.id, tecnico, "Nota interna de diagnóstico", esInterno = true).isSuccess)
        assertTrue(repo.registrarAvance(ticket.id, tecnico, "Avance público para el cliente", esInterno = false).isSuccess)

        val historialCliente = repo.obtenerHistorial(ticket.id, RolUsuario.CLIENTE).first()
        val historialSupervisor = repo.obtenerHistorial(ticket.id, RolUsuario.SUPERVISOR).first()
        assertFalse(historialCliente.any { it.esComentarioInterno })
        assertTrue(historialSupervisor.any { it.esComentarioInterno })

        assertTrue(repo.solicitarInformacion(ticket.id, tecnico, "Indicar hora exacta del incidente").isSuccess)
        assertEquals(EstadoSolicitud.PENDIENTE_INFORMACION, repo.obtenerPorId(ticket.id)?.estado)

        assertTrue(repo.responderInformacion(ticket.id, cliente, "Ocurre entre 12:00 y 13:00").isSuccess)
        assertEquals(EstadoSolicitud.EN_PROCESO, repo.obtenerPorId(ticket.id)?.estado)

        assertTrue(repo.registrarResolucion(ticket.id, tecnico, "Indexación optimizada").isSuccess)
        assertEquals(EstadoSolicitud.RESUELTA, repo.obtenerPorId(ticket.id)?.estado)

        assertTrue(repo.confirmarCierre(ticket.id, cliente, conforme = true, calificacion = 9).isSuccess)
        val cerrada = repo.obtenerPorId(ticket.id)!!
        assertEquals(EstadoSolicitud.CERRADA, cerrada.estado)
        assertEquals(5, cerrada.calificacionCliente)

        assertTrue(repo.solicitarReapertura(ticket.id, cliente, "Volvió a presentarse el problema").isSuccess)
        assertEquals(EstadoSolicitud.EN_REVISION, repo.obtenerPorId(ticket.id)?.estado)

        assertTrue(repo.desasignarTecnico(ticket.id, admin, "Reasignación por carga").isSuccess)
        assertNull(repo.obtenerPorId(ticket.id)?.tecnicoId)

        assertTrue(repo.cancelar(ticket.id, admin, "Duplicado de otro requerimiento").isSuccess)
        assertEquals(EstadoSolicitud.CANCELADA, repo.obtenerPorId(ticket.id)?.estado)
    }
}

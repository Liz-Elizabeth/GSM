package com.example.gsm.model

import com.example.gsm.data.model.CategoriaSolicitud
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PoliticaRol
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.data.model.RolUsuario
import com.example.gsm.data.model.Solicitud
import com.example.gsm.data.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Valida la jerarquía polimórfica POO (PoliticaRol) para los 4 roles del sistema GSM.
 */
class PoliticaRolTest {

    private val cliente = Usuario(id = 1, nombre = "Camila", correo = "c@pyme.cl", password = "1", rol = RolUsuario.CLIENTE, empresa = "Alfa")
    private val admin = Usuario(id = 2, nombre = "Roberto", correo = "a@gsm.cl", password = "1", rol = RolUsuario.ADMINISTRADOR)
    private val tecnico = Usuario(id = 3, nombre = "Diego", correo = "t@gsm.cl", password = "1", rol = RolUsuario.TECNICO)
    private val supervisor = Usuario(id = 6, nombre = "Sofía", correo = "s@gsm.cl", password = "1", rol = RolUsuario.SUPERVISOR)

    private val solAjena = Solicitud(
        id = 10,
        codigoSeguimiento = "SOL-2026-1010",
        titulo = "Falla DNS",
        descripcion = "No resuelve dominio",
        categoria = CategoriaSolicitud.HOSTING,
        clienteId = 99,
        tecnicoId = 4,
        estado = EstadoSolicitud.ASIGNADA,
        prioridad = PrioridadSolicitud.ALTA
    )

    @Test
    fun fabricaPoliticaRol_retornaSubclaseCorrectaYPermisosDiferenciados() {
        val polCliente = PoliticaRol.para(RolUsuario.CLIENTE)
        val polAdmin = PoliticaRol.para(RolUsuario.ADMINISTRADOR)
        val polTecnico = PoliticaRol.para(RolUsuario.TECNICO)
        val polSupervisor = PoliticaRol.para(RolUsuario.SUPERVISOR)

        assertTrue(polCliente is PoliticaRol.PoliticaCliente)
        assertTrue(polAdmin is PoliticaRol.PoliticaAdministrador)
        assertTrue(polTecnico is PoliticaRol.PoliticaTecnico)
        assertTrue(polSupervisor is PoliticaRol.PoliticaSupervisor)

        assertFalse(polCliente.puedeVerNotasInternas())
        assertTrue(polAdmin.puedeGestionarUsuarios())
        assertTrue(polTecnico.puedeAtenderTickets())

        // Supervisor es 4.o rol de auditoría: ve métricas y todos los tickets, pero en solo lectura
        assertTrue(polSupervisor.esSoloLectura())
        assertFalse(polSupervisor.puedeCrearTicket())
        assertTrue(polSupervisor.puedeVerTodosLosTickets())
        assertTrue(polSupervisor.puedeVerMetricas())
        assertFalse(polSupervisor.puedeGestionarUsuarios())
        assertFalse(polSupervisor.puedeGestionarTickets())
        assertEquals("Supervisor", polSupervisor.etiqueta)
    }

    @Test
    fun puedeVerSolicitud_aplicaPolimorfismoSegunEmpresaYAsignacion() {
        val solEmpresa = solAjena.copy(clienteId = 50, tecnicoId = tecnico.id)

        assertTrue(PoliticaRol.para(RolUsuario.CLIENTE).puedeVerSolicitud(solEmpresa, cliente, listOf(1, 50)))
        assertFalse(PoliticaRol.para(RolUsuario.CLIENTE).puedeVerSolicitud(solAjena, cliente, listOf(1, 50)))

        assertTrue(PoliticaRol.para(RolUsuario.TECNICO).puedeVerSolicitud(solEmpresa, tecnico, emptyList()))
        assertFalse(PoliticaRol.para(RolUsuario.TECNICO).puedeVerSolicitud(solAjena, tecnico, emptyList()))

        assertTrue(PoliticaRol.para(RolUsuario.ADMINISTRADOR).puedeVerSolicitud(solAjena, admin, emptyList()))
        assertTrue(PoliticaRol.para(RolUsuario.SUPERVISOR).puedeVerSolicitud(solAjena, supervisor, emptyList()))
    }
}

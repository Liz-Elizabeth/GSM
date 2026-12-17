package com.example.gsm.data.model

enum class RolUsuario {
    CLIENTE,
    ADMINISTRADOR,
    TECNICO,
    SUPERVISOR
}

/**
 * Jerarquía POO (Herencia + Polimorfismo) que encapsula las políticas RBAC de cada rol.
 * Centraliza permisos de dominio para evitar condicionales dispersos en ViewModels y vistas.
 */
sealed class PoliticaRol(
    val rol: RolUsuario,
    val etiqueta: String,
    val nombreCortoChat: String
) {
    open fun esSoloLectura(): Boolean = false
    open fun puedeCrearTicket(): Boolean = true
    open fun puedeVerTodosLosTickets(): Boolean = false
    open fun puedeGestionarTickets(): Boolean = false
    open fun puedeAtenderTickets(): Boolean = false
    open fun puedeVerMetricas(): Boolean = false
    open fun puedeGestionarUsuarios(): Boolean = false
    open fun puedeVerNotasInternas(): Boolean = true

    open fun puedeVerSolicitud(solicitud: Solicitud, usuario: Usuario, idsEmpresa: List<Int>): Boolean =
        puedeVerTodosLosTickets()

    class PoliticaCliente : PoliticaRol(RolUsuario.CLIENTE, "Cliente", "Cliente") {
        override fun puedeVerNotasInternas(): Boolean = false
        override fun puedeVerSolicitud(solicitud: Solicitud, usuario: Usuario, idsEmpresa: List<Int>): Boolean =
            if (idsEmpresa.isNotEmpty()) solicitud.clienteId in idsEmpresa else solicitud.clienteId == usuario.id
    }

    class PoliticaAdministrador : PoliticaRol(RolUsuario.ADMINISTRADOR, "Administrador", "Admin GSM") {
        override fun puedeVerTodosLosTickets(): Boolean = true
        override fun puedeGestionarTickets(): Boolean = true
        override fun puedeAtenderTickets(): Boolean = true
        override fun puedeVerMetricas(): Boolean = true
        override fun puedeGestionarUsuarios(): Boolean = true
    }

    class PoliticaTecnico : PoliticaRol(RolUsuario.TECNICO, "Técnico", "Soporte Técnico") {
        override fun puedeAtenderTickets(): Boolean = true
        override fun puedeVerSolicitud(solicitud: Solicitud, usuario: Usuario, idsEmpresa: List<Int>): Boolean =
            solicitud.tecnicoId == usuario.id
    }

    class PoliticaSupervisor : PoliticaRol(RolUsuario.SUPERVISOR, "Supervisor", "Supervisor SLA") {
        override fun esSoloLectura(): Boolean = true
        override fun puedeCrearTicket(): Boolean = false
        override fun puedeVerTodosLosTickets(): Boolean = true
        override fun puedeVerMetricas(): Boolean = true
    }

    companion object {
        fun para(rol: RolUsuario): PoliticaRol = when (rol) {
            RolUsuario.CLIENTE -> PoliticaCliente()
            RolUsuario.ADMINISTRADOR -> PoliticaAdministrador()
            RolUsuario.TECNICO -> PoliticaTecnico()
            RolUsuario.SUPERVISOR -> PoliticaSupervisor()
        }
    }
}

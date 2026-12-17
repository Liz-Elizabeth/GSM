/**
 * Cloud Functions v2 de GSM:
 * 1) Triggers Firestore -> FCM Push (asignación y chat).
 * 2) Microservicio HTTP REST (`apiSolicitudes`) para consulta y registro JSON sobre Firestore.
 *
 * Despliegue: `firebase deploy --only functions` (requiere Firebase CLI autenticado).
 */
const { onDocumentUpdated, onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();

exports.notificarAsignacionTicket = onDocumentUpdated("solicitudes/{codigo}", async (event) => {
  const antes = event.data.before.data();
  const despues = event.data.after.data();
  if (!antes || !despues || !despues.tecnicoId || antes.tecnicoId === despues.tecnicoId) return;

  const token = despues.tecnicoFcmToken;
  if (!token) return;

  await admin.messaging().send({
    token,
    notification: {
      title: `Ticket #${despues.codigoSeguimiento || event.params.codigo} asignado`,
      body: despues.titulo || "Tienes un nuevo ticket asignado.",
    },
    data: {
      tipo: "ASIGNACION",
      codigoSeguimiento: String(despues.codigoSeguimiento || event.params.codigo),
    },
  });
});

exports.notificarNuevoMensajeChat = onDocumentCreated("solicitudes/{codigo}/historial/{eventoId}", async (event) => {
  const msg = event.data.data();
  if (!msg || msg.esComentarioInterno) return;

  const ticketSnap = await admin.firestore().doc(`solicitudes/${event.params.codigo}`).get();
  const ticket = ticketSnap.data();
  if (!ticket) return;

  // Si el mensaje es del cliente, notifica al técnico; si es de soporte, notifica al cliente
  const tokenDestino = msg.perfilUsuario === "CLIENTE" ? ticket.tecnicoFcmToken : ticket.clienteFcmToken;
  if (!tokenDestino) return;

  const textoClaro =
    msg.comentario && !String(msg.comentario).startsWith("ENC:")
      ? String(msg.comentario)
      : "Tienes un nuevo mensaje en tu ticket.";

  await admin.messaging().send({
    token: tokenDestino,
    notification: {
      title: `Nuevo mensaje en #${ticket.codigoSeguimiento || event.params.codigo}`,
      body: textoClaro,
    },
    data: {
      tipo: "CHAT_MENSAJE",
      codigoSeguimiento: String(ticket.codigoSeguimiento || event.params.codigo),
    },
  });
});

/**
 * Microservicio HTTP REST propio (`GET` / `POST`) para consultas e integración externa de solicitudes.
 * - GET `?codigo=SOL-...` -> detalle JSON de un ticket o 404.
 * - GET `[?estado=RECIBIDA]` -> listado paginado (máx. 50) ordenado por `fechaCreacion` desc.
 * - POST `{ titulo, descripcion, referencia, [categoria], [prioridad], [clienteId] }` -> crea ticket `RECIBIDA` (201).
 */
exports.apiSolicitudes = onRequest({ cors: true }, async (req, res) => {
  const db = admin.firestore();
  const col = db.collection("solicitudes");

  try {
    if (req.method === "GET") {
      const codigo = req.query.codigo ? String(req.query.codigo).trim() : "";
      if (codigo) {
        const snap = await col.doc(codigo).get();
        if (!snap.exists) {
          return res.status(404).json({ error: "Solicitud no encontrada", codigo });
        }
        return res.status(200).json({ id: snap.id, ...snap.data() });
      }

      let query = col.orderBy("fechaCreacion", "desc");
      if (req.query.estado) {
        query = col.where("estado", "==", String(req.query.estado).trim().toUpperCase())
          .orderBy("fechaCreacion", "desc");
      }
      const listSnap = await query.limit(50).get();
      const items = listSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
      return res.status(200).json({ total: items.length, solicitudes: items });
    }

    if (req.method === "POST") {
      const body = req.body && typeof req.body === "object" ? req.body : {};
      const titulo = String(body.titulo || "").trim();
      const descripcion = String(body.descripcion || "").trim();
      const referencia = String(body.referencia || "").trim();

      if (!titulo || !descripcion || !referencia) {
        return res.status(400).json({
          error: "Campos obligatorios faltantes: titulo, descripcion y referencia son requeridos."
        });
      }

      const ahora = Date.now();
      const codigoSeguimiento = String(body.codigoSeguimiento || `SOL-API-${ahora}`).trim();
      const nuevoTicket = {
        codigoSeguimiento,
        titulo,
        descripcion,
        referencia,
        categoria: String(body.categoria || "SOPORTE_GENERAL").toUpperCase(),
        estado: "RECIBIDA",
        prioridad: String(body.prioridad || "MEDIA").toUpperCase(),
        clienteId: Number(body.clienteId || 1),
        esSolicitudRemota: Boolean(body.esSolicitudRemota),
        fechaCreacion: ahora,
        fechaActualizacion: ahora,
      };

      await col.doc(codigoSeguimiento).set(nuevoTicket, { merge: true });
      return res.status(201).json({ mensaje: "Solicitud registrada", solicitud: nuevoTicket });
    }

    return res.status(405).json({ error: `Método ${req.method} no permitido. Usa GET o POST.` });
  } catch (err) {
    console.error("Error en apiSolicitudes:", err);
    return res.status(500).json({ error: "Error interno del microservicio GSM." });
  }
});

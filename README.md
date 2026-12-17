<div align="center">

# 📱 GSM
### Gestión Móvil y Seguimiento de Solicitudes de Servicios Digitales

*Aplicación Android nativa (Kotlin + Jetpack Compose) con arquitectura MVVM Offline-First, persistencia local cifrada con SQLCipher, sincronización bidireccional en Cloud Firestore, almacenamiento en Appwrite Storage, notificaciones Push FCM y pasarela de pagos Flow Chile (Retrofit + HMAC-SHA256).*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-API%2026%20--%2037-3DDC84.svg?logo=android&logoColor=white)](https://developer.android.com/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Room](https://img.shields.io/badge/Room%20v5-SQLite%20Encrypted-F58220.svg?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![FCM Push](https://img.shields.io/badge/Firebase-Firestore%20%2B%20FCM%20v2-FFCA28.svg?logo=firebase&logoColor=black)](https://firebase.google.com/docs/cloud-messaging)
[![Flow](https://img.shields.io/badge/API%20REST-Flow%20Chile%20HMAC--SHA256-00C853.svg)](https://www.flow.cl/)
[![SQLCipher](https://img.shields.io/badge/Cifrado-SQLCipher%20%2B%20AES--256--GCM-brightgreen.svg)](https://www.zetetic.net/sqlcipher/)
[![CameraX](https://img.shields.io/badge/CameraX-ML%20Kit%20%2B%20ZXing-FBBC04.svg?logo=google&logoColor=white)](https://developer.android.com/training/camerax)
[![Tests](https://img.shields.io/badge/Tests-24%20Unit%20%2B%202%20UI%20Compose-success.svg)](app/src/test/java/com/example/gsm/)
[![Duoc UC](https://img.shields.io/badge/Duoc%20UC-DSY1105-002B49.svg)](https://www.duoc.cl/)

[![Web Live](https://img.shields.io/badge/Web_Live-Vercel-000000.svg?logo=vercel&logoColor=white)](https://gsm-web-delta.vercel.app/)

**Desarrollado por Elizabeth Reyes y Juan Varas**

<br>

[![Explorar Demo Web](https://img.shields.io/badge/🌐%20Explorar%20Demo%20Web%20en%20Vivo-gsm--web--delta.vercel.app-0070F3?style=for-the-badge&logo=vercel&logoColor=white)](https://gsm-web-delta.vercel.app/)

</div>

---

## 📑 Índice

1. [Resumen Ejecutivo, Problema y Arquitectura Global](#-1-resumen-ejecutivo-problema-y-arquitectura-global)
2. [Estado Técnico y Stack Verificado](#-2-estado-técnico-y-stack-verificado)
3. [Secuencia de Arranque (`MainActivity`) y Navegación (`AppNavigation`)](#-3-secuencia-de-arranque-mainactivity-y-navegación-appnavigation)
4. [Estructura de Carpetas y Responsabilidades](#-4-estructura-de-carpetas-y-responsabilidades)
5. [Flujo de Datos, Offline-First y Sincronización Bidireccional](#-5-flujo-de-datos-offline-first-y-sincronización-bidireccional)
6. [Control de Acceso (Matriz RBAC) y Guardas de Dominio](#-6-control-de-acceso-matriz-rbac-y-guardas-de-dominio)
7. [Ciclo de Vida de Solicitudes (8 Estados) y Cálculo SLA](#-7-ciclo-de-vida-de-solicitudes-8-estados-y-cálculo-sla)
8. [Módulos Nativos, Scoped Storage y UX](#-8-módulos-nativos-scoped-storage-y-ux)
9. [Los ViewModels y Gestión de Estado Reactivo](#-9-los-viewmodels-y-gestión-de-estado-reactivo)
10. [Datos Precargados (Cuentas y Tickets Demo Offline)](#-10-datos-precargados-cuentas-y-tickets-demo-offline)
11. [Seguridad en Profundidad (SQLCipher, AES-256-GCM y Secretos)](#-11-seguridad-en-profundidad-sqlcipher-aes-256-gcm-y-secretos)
12. [Ejecución, Compilación Rápida (`--offline`) y Variables](#-12-ejecución-compilación-rápida---offline-y-variables)
13. [Guía Senior para Desarrolladores (Agregar un Campo de Extremo a Extremo)](#-13-guía-senior-para-desarrolladores-agregar-un-campo-de-extremo-a-extremo)
14. [Modelo Entidad-Relación y Migraciones Room (`version = 5`)](#-14-modelo-entidad-relación-y-migraciones-room-version--5)
15. [Integración WhatsApp, QR ZXing y `FileProvider`](#-15-integración-whatsapp-qr-zxing-y-fileprovider)
16. [API REST (Retrofit + HMAC-SHA256) y Servicios Cloud (Firestore, Appwrite, FCM v2)](#-16-api-rest-retrofit--hmac-sha256-y-servicios-cloud-firestore-appwrite-fcm-v2)
17. [Estrategia de Pruebas Automatizadas (24 Unit + 2 Compose UI)](#-17-estrategia-de-pruebas-automatizadas-24-unit--2-compose-ui)
18. [APK Firmado y Configuración Release](#-18-apk-firmado-y-configuración-release)
19. [Preguntas Técnicas de Defensa (FAQ Arquitectura)](#-19-preguntas-técnicas-de-defensa-faq-arquitectura)
20. [Autores](#-20-autores)

---

## 📖 1. Resumen Ejecutivo, Problema y Arquitectura Global

### 😩 El problema operativo
Una pyme de servicios informáticos (desarrollo web, mantenimiento, hosting, correo y soporte técnico) recibe solicitudes de clientes a través de conversaciones informales de **WhatsApp**, provocando pérdida de requerimientos, ausencia de códigos de seguimiento, falta de responsables asignados, incumplimiento de plazos SLA y carencia de trazabilidad de cierre.

### 💡 La solución de ingeniería: GSM
**GSM (Gestión de Solicitudes de Servicios Digitales)** resuelve el problema mediante una arquitectura **MVVM + Repository Pattern + Facade (`GsmRepository`)** con soporte **Offline-First** y sincronización en tiempo real:

- **Código Único y Trazabilidad:** genera identificadores únicos `SOL-YYYY-XXXX` indexados en SQLite y Firestore, más bitácora completa en `historial`.
- **RBAC Estrictamente Aplicado en Dominio:** separa `CLIENTE`, `ADMINISTRADOR` y `TECNICO` tanto en UI como mediante aserciones `require(...)` en `GsmRepository.kt` (OWASP A01).
- **Offline-First con Reconciliación Cloud:** funciona sin internet contra **Room v5 cifrado con SQLCipher** y sincroniza bidireccionalmente con **Cloud Firestore** (`GsmSyncCoordinator`) y **Appwrite Storage** apenas detecta conectividad.
- **Seguridad en Reposo y Tránsito:** passphrase aleatoria `SecureRandom` de 256 bits para SQLCipher (`SecurityKeyManager`) + cifrado por campo **AES-256-GCM** (`ENC:v1:`) en Firestore (`GsmCryptoManager`).
- **Pasarela de Pagos REST Real:** consumo de **Flow Chile** vía **Retrofit 2 + OkHttp + Gson** con firma criptográfica **HMAC-SHA256** (`FlowSigner`), apertura en `CustomTabsIntent` y fallback seguro a simulador en Vercel.

> 🎓 **Contexto académico:** Proyecto semestral de **DSY1105 - Desarrollo de Aplicaciones Móviles**, Escuela de Informática y Telecomunicaciones, CITT Puente Alto, Duoc UC. Demo web complementaria en producción: **[gsm-web-delta.vercel.app](https://gsm-web-delta.vercel.app/)**.

---

## 📊 2. Estado Técnico y Stack Verificado

| Capa / Tecnología | Implementación verificada en el repositorio | Responsabilidad principal |
| :--- | :--- | :--- |
| **Lenguaje & SDK** | Kotlin (`compileSdk 37`, `minSdk 26`, `targetSdk 37`, Java 11) | Código conciso, null-safe y corrutinas estructuradas (`viewModelScope`, `Dispatchers.IO`). |
| **Interfaz (UI)** | Jetpack Compose + Material 3 + `material-icons-extended` | Pantallas declarativas reactivas sin XML legacy. |
| **Arquitectura & DI** | MVVM + `GsmViewModelFactory` manual (Principio KISS) | Inyección explícita de repositorios y `SharedPreferences` sin overhead de Hilt/Koin. |
| **Persistencia Local** | Room (`GsmDatabase` v5, KSP) + SQLCipher (`net.zetetic`) | 5 tablas locales, 4 migraciones DDL (`1→5`) y cifrado AES-256 en disco. |
| **API REST Externa** | Retrofit 2 + Gson + OkHttp (`HttpLoggingInterceptor`) | Pasarela Flow Chile (`POST payment/create`, `GET payment/getStatus`) firmada con `FlowSigner`. |
| **Nube Tiempo Real** | Firebase BoM: Cloud Firestore + Cloud Functions v2 + FCM | Listeners `callbackFlow`, respaldo multi-dispositivo y push nativo multiestado. |
| **Storage Cloud & Local** | Appwrite SDK + Scoped Storage (`FileUtil.kt`) | Copia permanente en `filesDir/evidencias/`, compresión JPEG (`1600px`, 82%) y cola diferida. |
| **Hardware Nativo** | CameraX `1.4.1` + ML Kit `17.3.0` + ZXing `3.5.3` + `FileProvider` | Escáner QR a 30 FPS, generación PNG `512x512` y compartir seguro por WhatsApp. |
| **Testing** | JUnit 4 + Coroutines Test + Compose UI Test | **24 pruebas unitarias** en memoria con Fakes + **2 pruebas instrumentadas UI**. |

---

## ⚡ 3. Secuencia de Arranque (`MainActivity`) y Navegación (`AppNavigation`)

### Arranque determinista (`MainActivity.onCreate`)
1. **Carga nativa SQLCipher:** ejecuta `System.loadLibrary("sqlcipher")` antes de instanciar Room.
2. **Canales y permisos de notificación:** inicializa `GsmNotificationHelper.crearCanalesNotificacion`, solicita `POST_NOTIFICATIONS` en API 33+ y registra el token FCM en `SharedPreferences("gsm_fcm_prefs")`.
3. **Deep Linking desde Push:** lee `EXTRA_SOLICITUD_ID` tanto en `onCreate` como en `onNewIntent` para abrir directamente `DetalleSolicitudScreen`.
4. **Inicialización del grafo de datos:** instancia `GsmDatabase.getInstance`, inicializa `AppwriteClient.initialize(...)` con credenciales de `BuildConfig` y construye `UsuarioRepository` + `GsmRepository`.
5. **Sincronización bidireccional en vivo:** lanza `gsmRepo.iniciarSincronizacionBidireccional(lifecycleScope)`.
6. **Inyección MVVM:** crea `AuthViewModel`, `SolicitudViewModel`, `DetalleSolicitudViewModel` y `AdminDashboardViewModel` con `GsmViewModelFactory` (inyectando `gsm_session_prefs` para restaurar sesión activa) y renderiza `AppNavigation`.

### Controlador de navegación de 4 pestañas (`AppNavigation.kt`)

| Pestaña | Pantallas asociadas | Alcance funcional |
| :--- | :--- | :--- |
| **1. Bandeja** | `BandejaScreen`, `CrearSolicitudScreen`, `DetalleSolicitudScreen` | Bandeja activa reactiva, filtros avanzados por rol, creación de ticket, detalle y edición inline. |
| **2. Mensajes** | `BandejaMensajesScreen`, `ChatTicketScreen` | Centro de mensajería en tiempo real estilo WhatsApp con soporte de notas internas. |
| **3. Pases QR** | `WalletTicketsScreen`, `PlanesSoporteScreen`, `QrScannerModal` | Billetera QR Apple Wallet, escáner CameraX/ML Kit y contratación de planes Flow. |
| **4. Perfil** | `PerfilScreen`, `MiEmpresaScreen`, `ArchivoTicketsScreen`, `AdminDashboardScreen`, `GestionUsuariosScreen` | Perfil/clave, equipo empresa, archivo histórico remoto, KPIs SLA y administración de cuentas. |

---

## 📁 4. Estructura de Carpetas y Responsabilidades

```text
GSM/
├── keystore/gsm-release.jks                  # Keystore para firma Release
├── functions/index.js                        # Cloud Functions v2 (triggers FCM + microservicio HTTP REST apiSolicitudes)
├── docs/designs/                             # Especificaciones de diseño (EGM / SDD)
└── app/src/
    ├── main/java/com/example/gsm/
    │   ├── data/
    │   │   ├── local/
    │   │   │   ├── dao/                      # EvidenciaDao, HistorialDao, NotificacionDao, SolicitudDao, UsuarioDao
    │   │   │   ├── entity/                   # 5 entidades Room (@Entity)
    │   │   │   ├── model/                    # DTOs de agregación (ConteoPorTecnicoDto)
    │   │   │   └── GsmDatabase.kt            # BD SQLCipher v5 + migraciones 1→5 + siembra demo
    │   │   ├── mapper/                       # HistorialMapper, SolicitudMapper, UsuarioMapper
    │   │   ├── model/                        # Solicitud, Usuario, Historial, PlanSoporte, Enums (Rol, Estado, Prioridad, Categoria)
    │   │   ├── remote/
    │   │   │   ├── AppwriteClient.kt         # Singleton Appwrite Storage SDK
    │   │   │   ├── FirebaseClient.kt         # Singleton FirebaseFirestore
    │   │   │   └── flow/                     # FlowApiService.kt, FlowModels.kt, FlowSigner.kt (HMAC-SHA256)
    │   │   └── repository/
    │   │       ├── AppwriteStorageRepository.kt
    │   │       ├── EvidenciaRepository.kt
    │   │       ├── FirebaseSolicitudRepository.kt
    │   │       ├── FlowPaymentRepository.kt
    │   │       ├── GsmRepository.kt          # Facade central + reglas RBAC
    │   │       ├── GsmSyncCoordinator.kt     # Sync Firestore <-> Room + anti-eco + cola offline Appwrite
    │   │       ├── HistorialRepository.kt
    │   │       ├── NotificacionRepository.kt
    │   │       ├── SolicitudLocalRepository.kt
    │   │       └── UsuarioRepository.kt
    │   ├── security/                         # GsmCryptoManager (AES-256-GCM) y SecurityKeyManager (SQLCipher key)
    │   ├── service/                          # GsmFirebaseMessagingService.kt (FCM Push)
    │   ├── ui/
    │   │   ├── view/                         # components/, navigation/, screens/{admin,auth,splash,usuario}/
    │   │   └── viewmodel/                    # 4 ViewModels + GsmViewModelFactory
    │   ├── util/                             # FileUtil (Scoped Storage + LruCache 16MB), QrCodeUtil, GsmNotificationHelper
    │   └── MainActivity.kt
    ├── test/java/com/example/gsm/            # 24 tests unitarios + fakes/ (FakeSolicitudDao, FakeUsuarioDao, FakeFlowApiService)
    └── androidTest/java/com/example/gsm/ui/  # LoginFormUiTest, CambiarPasswordFormUiTest
```

---

## 🔄 5. Flujo de Datos, Offline-First y Sincronización Bidireccional

```text
  [Compose UI] ──(evento)──► [ViewModel (viewModelScope)] ──► [GsmRepository (Facade + require RBAC)]
       ▲                                                               │
       │                                      ┌────────────────────────┴────────────────────────┐
       │                                      ▼                                                 ▼
  (State / Flow)                    [Room DAOs + SQLCipher]                          [GsmSyncCoordinator]
                                    Escritura local inmediata                        ├── FirebaseSolicitudRepository (Firestore)
                                    (0ms dependencia de red)                         └── AppwriteStorageRepository (cola diferida)
```

### Garantías de ingeniería en `GsmSyncCoordinator.kt`
- **Prevención de ANRs:** los listeners de Firestore (`callbackFlow`) ejecutan mapeo, descifrado AES-GCM y escrituras en Room sobre `flowOn(Dispatchers.IO)` con `.limit(100)`.
- **Anti-eco de notificaciones:** `timestampsPropios: ConcurrentHashMap<String, Long>` registra el timestamp local de cada cambio propio; si el snapshot remoto regresa dentro de una ventana de `5_000 ms`, suprime la auto-notificación.
- **Carga inicial silenciosa e idempotencia:** una bandera `cargaInicial` evita disparar alertas masivas al abrir la app, y `historialRepo.registrarSiNoExiste(...)` impide duplicar mensajes en chat.
- **Reintento automático de evidencias:** cada snapshot de Firestore dispara `sincronizarEvidenciasPendientes()` (protegido con `@Volatile private var sincronizandoEvidencias`) para subir a Appwrite adjuntos guardados sin internet.

---

## 👥 6. Control de Acceso (Matriz RBAC) y Guardas de Dominio

La aplicación aplica **RBAC (Role-Based Access Control)** con **4 roles** (`CLIENTE`, `ADMINISTRADOR`, `TECNICO`, `SUPERVISOR`) modelados mediante la jerarquía polimórfica [`PoliticaRol`](app/src/main/java/com/example/gsm/data/model/RolUsuario.kt) (herencia y polimorfismo POO en dominio) y las guardas `require(...)` de `GsmRepository.kt`:

| Acción / Operación | 👤 Cliente | 👔 Admin | 🔧 Técnico | 🛡️ Supervisor | Regla verificada en `PoliticaRol` / `GsmRepository` |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Crear solicitud (`crearSolicitud`)** | ✅ Único | ❌ | ❌ | ❌ | Exige `titulo`, `descripcion`, `!referencia.isNullOrBlank()` y cuota `ticketsDisponibles > 0` (descuenta por empresa). |
| **Editar info (`actualizarInformacionSolicitud`)** | ✅ | ✅ | ✅ | ❌ | Valida título y descripción; actualiza `referencia`, registra evento `EDICION` y sincroniza Firestore. |
| **Ver solicitudes en Bandeja** | Empresa | Todas | Asignadas | Todas (Lectura) | `SolicitudViewModel` delega en `PoliticaRol.para(rol).puedeVerSolicitud(...)`. |
| **Filtros avanzados (`BarraFiltrosBandeja`)** | Estado/Texto | Todos | Estado/Texto | Todos (Lectura) | Admin y Supervisor filtran por `clienteFiltroId`, `estadoFiltro`, `prioridadFiltro`, `tecnicoFiltroId`, `soloAtrasadas` y `ordenarPorSla`. |
| **Clasificar y priorizar (`clasificarYPriorizar`)** | ❌ | ✅ Único | ❌ | ❌ | `require(admin.rol == RolUsuario.ADMINISTRADOR)`; mueve a `EN_REVISION` y recalcula SLA. |
| **Asignar / reasignar técnico (`asignarTecnico`)** | ❌ | ✅ Único | ❌ | ❌ | `require(admin.rol == RolUsuario.ADMINISTRADOR)`; pasa a `ASIGNADA` (o revierte en `desasignarTecnico`). |
| **Registrar avance (`registrarAvance`)** | ❌ | ✅ | ✅ | ❌ | `TECNICO` o `ADMINISTRADOR`; pasa a `EN_PROCESO` y permite adjuntar evidencia. |
| **Notas internas privadas** | ❌ | ✅ | ✅ | 👁️ Lectura | Guardadas con `esComentarioInterno = true`; excluidas en Room (`WHERE esComentarioInterno = 0`) para clientes; visibles en auditoría para Supervisor. |
| **Pedir info adicional (`solicitarInformacion`)** | ❌ | ✅ | ✅ | ❌ | Pasa a `PENDIENTE_INFORMACION` con motivo obligatorio. |
| **Responder info (`responderInformacion`)** | ✅ Único | ❌ | ❌ | ❌ | `require(cliente.rol == RolUsuario.CLIENTE)`; devuelve a `EN_REVISION` o `EN_PROCESO`. |
| **Proponer solución (`registrarResolucion`)** | ❌ | ✅ | ✅ | ❌ | Exige texto de solución; marca `RESUELTA` y registra `fechaResolucion`. |
| **Confirmar cierre (`confirmarCierre`)** | ✅ | ✅ | ❌ | ❌ | `CLIENTE` o `ADMINISTRADOR`; registra conformidad, calificación (`1..5`) y estado `CERRADA`. |
| **Pedir reapertura (`solicitarReapertura`)** | ✅ Único | ❌ | ❌ | ❌ | Solo `CLIENTE` desde `RESUELTA` o `CERRADA`; retorna a `EN_REVISION`. |
| **Cancelar (`cancelar` / `solicitarCancelacion`)** | Dueño | ✅ | ❌ | ❌ | Exige motivo; pasa a `CANCELADA` y detiene métricas de atraso SLA. |
| **Dashboard SLA y CRUD Usuarios** | ❌ | ✅ Completo | ❌ | 👁️ Solo SLA | `AdminDashboardScreen` disponible para Admin y Supervisor (`puedeVerMetricas()`); CRUD usuarios exclusivo de `ADMINISTRADOR`. |

---

## 🔁 7. Ciclo de Vida de Solicitudes (8 Estados) y Cálculo SLA

Los estados reales definidos en `EstadoSolicitud.kt` y gestionados por `GsmRepository.kt` son exactamente **8**:

```mermaid
stateDiagram-v2
    [*] --> RECIBIDA: Cliente envía formulario (crearSolicitud)
    RECIBIDA --> EN_REVISION: Admin clasifica y prioriza
    EN_REVISION --> PENDIENTE_INFORMACION: Técnico o Admin pide datos
    PENDIENTE_INFORMACION --> EN_REVISION: Cliente responde sin técnico
    PENDIENTE_INFORMACION --> EN_PROCESO: Cliente responde con técnico asignado
    EN_REVISION --> ASIGNADA: Admin asigna técnico responsable
    ASIGNADA --> EN_PROCESO: Técnico registra avance
    EN_PROCESO --> PENDIENTE_INFORMACION: Técnico requiere antecedentes
    EN_PROCESO --> RESUELTA: Técnico o Admin documenta solución
    RESUELTA --> CERRADA: Cliente confirma conformidad (o Admin cierra)
    RESUELTA --> EN_REVISION: Cliente solicita reapertura
    CERRADA --> EN_REVISION: Cliente solicita reapertura
    RECIBIDA --> CANCELADA: Anulación con motivo
    EN_REVISION --> CANCELADA: Anulación con motivo
    ASIGNADA --> CANCELADA: Anulación con motivo
    EN_PROCESO --> CANCELADA: Anulación con motivo
    CERRADA --> [*]
    CANCELADA --> [*]
```

### Cálculo automático de SLA (`SolicitudLocalRepository.calcularSlaFechaLimite`)

| Prioridad (`PrioridadSolicitud`) | Plazo máximo de resolución | Indicador de atraso |
| :--- | :--- | :--- |
| **`URGENTE`** | **6 horas** | Se marca atrasada si `fechaLimite < ahora` y no está en estado terminal (`RESUELTA`, `CERRADA`, `CANCELADA`). |
| **`ALTA`** | **24 horas** (1 día) | Ídem |
| **`MEDIA`** | **72 horas** (3 días) | Ídem |
| **`BAJA`** | **168 horas** (7 días) | Ídem |

---

## 🚀 8. Módulos Nativos, Scoped Storage y UX

- **Escáner QR Nativo (`QrScannerModal.kt`):** CameraX (`camera2`, `lifecycle`, `view`) + Google ML Kit Barcode Scanning en hilo dedicado (`Executors.newSingleThreadExecutor()`), permiso dinámico de cámara, diálogo animado con sacudida (`QrNoEncontradoDialog.kt`) ante QR inválido y botones rápidos (`1001`, `1002`, `No Existe`) para pruebas en emulador sin cámara.
- **Billetera QR (`WalletTicketsScreen.kt`, `TarjetaWalletTicket.kt`):** tarjetas troqueladas estilo Apple Wallet dibujadas con `Canvas` (`PathEffect.dashPathEffect`) y generación offline de bitmap QR `512x512` con ZXing.
- **Persistencia Permanente de Archivos y Caché (`FileUtil.kt`):** copia inmediatamente `content://` del selector del sistema a almacenamiento privado interno (`context.filesDir/evidencias/evi_<ts>_<nombre>`), comprime imágenes (`image/*`) a máximo `1600px` en **JPEG 82%** y mantiene un `LruCache<String, Bitmap>` de **16 MB** en RAM (`Dispatchers.IO`) para scroll fluido en chat e historial.
- **Visor In-App (`VisorEvidenciaModal.kt`):** previsualiza imágenes, abre logs/texto con fuente monoespaciada y delega documentos (`PDF`, Office) mediante `FileProvider`.
- **Chat y Notas Internas (`ChatTicketScreen.kt`, `ChatConversacionTicket.kt`):** burbujas conversacionales en tiempo real vía Firestore (`solicitudes/{codigo}/historial`), con interruptor de nota interna en ámbar (`#FFF8E1`) oculta para clientes.
- **Onboarding, Cambio Obligatorio y Gestión de Empresa (`CambiarPasswordObligatorioScreen.kt`, `MiEmpresaScreen.kt`, `GestionUsuariosScreen.kt`):** alta de clientes con estado `INACTIVA` hacia Flow, cambio forzado cuando `debeCambiarPassword == true` (clave temporal `DEFAULT_PASSWORD = "GSMPass12345"`), y cuota compartida de tickets por razón social (`descontarTicketEmpresa`).

---

## 🧠 9. Los ViewModels y Gestión de Estado Reactivo

| ViewModel | Estados principales (`mutableStateOf` con `private set` / `StateFlow`) | Lógica y optimizaciones clave |
| :--- | :--- | :--- |
| **`AuthViewModel`** | `usuarioActual`, `equipoEmpresa`, `cargando`, `registrando`, `guardandoPerfil`, `cambiandoPasswordObligatorio`, `mensajeError`, `errorRegistro` | Persiste `ultimo_usuario_id` en `gsm_session_prefs` y restaura sesión al abrir si `activo == true`; valida registro (`pass.length >= 6`), actualiza perfiles y planes (`actualizarPlanUsuario`). |
| **`SolicitudViewModel`** | `listaSolicitudes`, `solicitudesActivas`, `solicitudesArchivadas`, `estadoFiltro`, `prioridadFiltro`, `clienteFiltroId`, `tecnicoFiltroId`, `soloAtrasadas`, `textoBusqueda`, `notificaciones`, `errorSync` | Cancela el `Job` activo (`busquedaActual?.cancel()`) antes de recolectar nuevo `Flow` de Room; mantiene `listaBaseRol` en memoria para búsqueda instantánea sin reconsultar SQLite por cada tecla; resuelve `idsEmpresa` para cuentas pyme. |
| **`DetalleSolicitudViewModel`** | `solicitudActual`, `historial`, `evidencias`, `tecnicosDisponibles`, `mensaje`, `cargando` | Inicia listener del chat en vivo (`iniciarSincronizacionHistorial`), ejecuta transiciones RBAC, edición inline (`actualizarInformacion` con `nuevaReferencia`) y carga múltiple de evidencias. |
| **`AdminDashboardViewModel`** | `recibidas`, `enRevision`, `pendientesInfo`, `asignadas`, `enProceso`, `resueltas`, `cerradas`, `canceladas`, `atrasadas`, `prioridadBaja..Urgente`, `porTecnico`, `promedioCsat`, `totalRemoto`, `listaUsuarios` | Recolecta en paralelo los `Flow` de Room para los 8 estados, 4 prioridades, carga por técnico y CSAT promedio, más el conteo remoto agregado desde Firestore (`totalRemoto`). |

---

## 🧪 10. Datos Precargados (Cuentas y Tickets Demo Offline)

Al iniciar con base vacía (`usuarioDao.obtenerUsuarioPorId(1) == null`), `GsmDatabase.sembrarDatosFicticiosSiEstaVacia` inserta en `Dispatchers.IO`:

### 🔑 Cuentas precargadas (Contraseña de todas: `1234`)

| ID | Rol (`RolUsuario`) | Correo | Nombre precargado | Empresa |
| :---: | :--- | :--- | :--- | :--- |
| `1` | 👤 `CLIENTE` | `cliente@pyme.cl` | Camila Rojas (Cliente Demo) | Pyme Soluciones Alfa Ltda. |
| `2` | 👔 `ADMINISTRADOR` | `admin@gsm.cl` | Roberto Méndez (Coordinador Admin) | GSM Servicios Digitales |
| `3` | 🔧 `TECNICO` | `tecnico1@gsm.cl` | Diego Soto (Técnico Soporte) | GSM Área Infraestructura |
| `4` | 🔧 `TECNICO` | `tecnico2@gsm.cl` | Valentina Pino (Técnico Web) | GSM Área Desarrollo Web |
| `5` | 🔧 `TECNICO` | `carlos@gsm.cl` | Carlos Ramos (Técnico Redes) | GSM Área Infraestructura |
| `6` | 🛡️ `SUPERVISOR` | `supervisor@gsm.cl` | Sofía Herrera (Supervisor SLA) | GSM Auditoría y Calidad |
| `99` | 👔 `ADMINISTRADOR` | `adminweb@gsm.cl` | Administrador GSM (Web) | GSM Servicios Digitales |

### 📋 Solicitudes precargadas (`SOL-2026-1001` a `1004`)

| Código | Título | Estado inicial | Prioridad | Caso que demuestra |
| :--- | :--- | :--- | :--- | :--- |
| `SOL-2026-1001` | Error 500 al subir catálogo en sitio web | `RECIBIDA` | `ALTA` | Clasificación y asignación inicial + evidencia adjunta |
| `SOL-2026-1002` | Caída de servicio de correo corporativo | `EN_PROCESO` | `URGENTE` | Alerta de ticket atrasado (`fechaLimite` vencida hace 5h) |
| `SOL-2026-1003` | Actualización de banner campaña marketing | `PENDIENTE_INFORMACION` | `MEDIA` | Solicitud de antecedentes y respuesta del cliente |
| `SOL-2026-1004` | Creación de subdominio para entorno de pruebas | `RESUELTA` | `BAJA` | Confirmación de conformidad (`CERRADA`) o reapertura |

---

## 🛡️ 11. Seguridad en Profundidad (SQLCipher, AES-256-GCM y Secretos)

| Capa / Control | Mecanismo implementado | Ubicación en código |
| :--- | :--- | :--- |
| **BD SQLite Cifrada (En reposo)** | `SupportOpenHelperFactory` (SQLCipher) con passphrase aleatoria de **256 bits (32 bytes)** generada por `SecureRandom` y guardada en `gsm_secure_vault`. Auto-elimina bases previas con cabecera en claro `"SQLite format 3"`. | `SecurityKeyManager.kt`, `GsmDatabase.kt` |
| **Cifrado Zero-Knowledge en Nube** | **AES-256-GCM** (`AES/GCM/NoPadding`), IV aleatorio de **96 bits** (12 bytes) por mensaje y tag de **128 bits**. Formato wire `ENC:v1:<Base64(IV \|\| Ciphertext \|\| Tag)>` aplicado a `password`, `descripcion`, `resolucion`, `motivoCancelacion`, `motivoReapertura` y mensajes de chat. | `GsmCryptoManager.kt`, `FirebaseSolicitudRepository.kt`, `UsuarioRepository.kt` |
| **Privacidad en Push FCM** | Si `remoteMessage` contiene cuerpo cifrado `ENC:`, `GsmFirebaseMessagingService` reemplaza la alerta visible por un texto genérico seguro antes de mostrarla en pantalla bloqueada. | `GsmFirebaseMessagingService.kt` |
| **RBAC en Dominio (OWASP A01)** | Aserciones `require(...)` por rol antes de ejecutar cualquier escritura o transición de estado. | `GsmRepository.kt` |
| **Privacidad de Notas Internas** | Filtrado SQL `WHERE esComentarioInterno = 0` para vistas de `CLIENTE` tanto local como remoto. | `HistorialDao.kt`, `functions/index.js` |
| **Secretos fuera de Git** | `app/build.gradle.kts` lee `local.properties` / variables de entorno hacia `BuildConfig` (`FLOW_*`, `APPWRITE_*`, `KEYSTORE_*`). | `app/build.gradle.kts`, `.gitignore` |

---

## 💻 12. Ejecución, Compilación Rápida (`--offline`) y Variables

### Requisitos previos
- **Android Studio:** Ladybug (2024.2) o superior (incluye JBR en `jbr/`).
- **Android SDK:** `compileSdk 37`, `minSdk 26`.
- **Configuración local:** `local.properties` (con `sdk.dir`, `APPWRITE_*`, `FLOW_*`, `KEYSTORE_*`) y `app/google-services.json`.

### Comandos verificados de compilación y pruebas

```powershell
# Compilar APK Debug y correr los 24 tests unitarios (verificado en verde)
.\gradlew.bat assembleDebug testDebugUnitTest

# Compilación y tests sin internet reutilizando Configuration Cache (11s-15s con caché tibia)
.\gradlew.bat assembleDebug testDebugUnitTest --offline

# Pruebas de interfaz Compose (requiere emulador o dispositivo conectado)
.\gradlew.bat connectedDebugAndroidTest --no-daemon

# Generar APK Release firmado (requiere claves en local.properties)
.\gradlew.bat assembleRelease --no-daemon
```

> **Tip operativo si haces downgrade de versión Room:** si instalas una versión anterior de BD sobre un emulador que tenía `version = 5` o `6`, ejecuta `adb shell pm clear com.example.gsm` para evitar `IllegalStateException` en SQLCipher/Room.

---

## 🛠️ 13. Guía Senior para Desarrolladores (Agregar un Campo de Extremo a Extremo)

Cualquier campo nuevo en GSM (por ejemplo `referencia` en tickets, implementado en el commit `40b0ae0`) debe cruzar las **8 capas** de forma consistente:

1. **Modelo de dominio + Entidad Room:** agrega el campo nullable (`= null`) en `Solicitud.kt`/`SolicitudEntity.kt` (o `Usuario.kt`/`UsuarioEntity.kt`).
2. **Versión Room + Migración:** incrementa `version` en `GsmDatabase.kt`, define `MIGRATION_X_Y` con `ALTER TABLE ... ADD COLUMN ... TEXT` y regístrala en `.addMigrations(...)`.
3. **Mapper bidireccional:** mapea el campo en `toDomain()` y `toEntity()` dentro de `SolicitudMapper.kt` / `UsuarioMapper.kt`.
4. **DAO + FakeDAO (si hay `@Query UPDATE`):** agrega columna/parámetro en `SolicitudDao.actualizarInformacion` y replícalo en `FakeSolicitudDao.kt`.
5. **Repositorios + Firestore:** pásalo en `SolicitudLocalRepository` → `GsmRepository` (con `require(...)` si es obligatorio) → `FirebaseSolicitudRepository` (escritura en `hashMapOf` y lectura defensiva `data["campo"] as? String` para no fallar con documentos antiguos).
6. **ViewModels:** expón o propaga el parámetro en `SolicitudViewModel` / `DetalleSolicitudViewModel` (o `AuthViewModel`).
7. **UI Jetpack Compose:** agrega estado `remember`, validación visual `isError` en formulario (`CrearSolicitudScreen`), tarjeta/edición en `TarjetaInfoTicket` y badge/subtítulo en `TarjetaSolicitudItem`.
8. **Prueba unitaria:** agrega un `@Test` en `SolicitudRepositoryTest` / `AuthViewModelTest` verificando creación y edición con Fakes.

---

## 💾 14. Modelo Entidad-Relación y Migraciones Room (`version = 5`)

### Migraciones activas en `GsmDatabase.kt`

| Migración | Cambio aplicado en SQLite |
| :--- | :--- |
| `MIGRATION_1_2` | `ALTER TABLE usuarios ADD COLUMN debeCambiarPassword INTEGER NOT NULL DEFAULT 0` |
| `MIGRATION_2_3` | Agrega `plan` (`'PRO'`), `ticketsDisponibles` (`25`) y `estadoSuscripcion` (`'ACTIVA'`) en `usuarios` |
| `MIGRATION_3_4` | `ALTER TABLE solicitudes ADD COLUMN calificacionCliente INTEGER` |
| `MIGRATION_4_5` | `ALTER TABLE solicitudes ADD COLUMN referencia TEXT` *(versión actual `5` en `main`)* |

### Diagrama Entidad-Relación actualizado

```mermaid
erDiagram
    USUARIOS ||--o{ SOLICITUDES : "crea (RESTRICT)"
    USUARIOS ||--o{ SOLICITUDES : "atiende (SET_NULL)"
    SOLICITUDES ||--o{ HISTORIAL : "registra (CASCADE)"
    USUARIOS ||--o{ HISTORIAL : "emite"
    SOLICITUDES ||--o{ EVIDENCIAS : "adjunta (CASCADE)"
    USUARIOS ||--o{ EVIDENCIAS : "sube"
    SOLICITUDES ||--o{ NOTIFICACIONES : "origina"
    USUARIOS ||--o{ NOTIFICACIONES : "recibe"

    USUARIOS {
        int id PK
        string nombre
        string correo UK
        string password
        string rol
        string empresa
        string telefono
        string medioContacto
        string plan
        int ticketsDisponibles
        string estadoSuscripcion
        boolean activo
        boolean debeCambiarPassword
    }

    SOLICITUDES {
        int id PK
        string codigoSeguimiento UK
        string titulo
        string descripcion
        string categoria
        int clienteId FK
        int tecnicoId FK
        string estado
        string prioridad
        string servicioRelacionado
        string activoRelacionado
        string referencia
        string resolucion
        int calificacionCliente
        boolean conformidadCliente
        boolean esBorrador
        long fechaLimite
    }

    HISTORIAL {
        int id PK
        int solicitudId FK
        int usuarioId FK
        string estadoAnterior
        string estadoNuevo
        string accion
        string comentario
        string perfilUsuario
        boolean esComentarioInterno
        string evidenciaAdjunta
        long fechaCambio
    }

    EVIDENCIAS {
        int id PK
        int solicitudId FK
        int usuarioId FK
        string nombreArchivo
        string tipoArchivo
        long tamanoBytes
        string uriLocal
        string estadoRevision
        long fechaIncorporacion
    }

    NOTIFICACIONES {
        int id PK
        int usuarioDestinoId FK
        int solicitudId FK
        string titulo
        string mensaje
        string tipoEvento
        boolean leida
        long fechaCreacion
    }
```

---

## 📲 15. Integración WhatsApp, QR ZXing y `FileProvider`

- **Compartir Pase QR (`QrCodeUtil.compartirQrConTexto`):** genera un PNG de `512x512` en `cacheDir/images/qr_<codigo>.png`, resuelve su URI segura con `FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)` y lanza `Intent.ACTION_SEND` (`image/png`) con `FLAG_GRANT_READ_URI_PERMISSION`, incluyendo fallback automático a `text/plain` si fallara el acceso a caché.
- **Compartir Resumen desde Ficha (`TarjetaInfoTicket.kt`):** arma un resumen estructurado con `#codigoSeguimiento`, `titulo`, `referencia` (si existe), `estado`, `prioridad` y `resolucion`/`descripcion` listo para WhatsApp o correo.

---

## 🌐 16. API REST (Retrofit + HMAC-SHA256) y Servicios Cloud (Firestore, Appwrite, FCM v2)

### 16.1 Catálogo de servicios y API REST Flow Chile (`FlowApiService.kt` + `FlowSigner.kt`)

Los servicios técnicos del negocio se modelan localmente en el enum `CategoriaSolicitud` (10 categorías) junto a los 3 niveles SLA de `PlanSoporte` (`PLUS` `$29.900` 5/sem `<24h`, `PRO` `$79.900` 25/sem `<4h`, `MAX` `$199.900` ilimitados `<15m`, con **20% de descuento** en facturación anual). La capa HTTP sobre **Retrofit 2 + Gson + OkHttp** (`timeout 20s`, logging `BODY` solo en `DEBUG`) consume la **API REST de Flow Chile**:

| Método | Endpoint | Base URL (`BuildConfig.FLOW_ENVIRONMENT`) | Contrato y DTO (`FlowModels.kt`) |
| :--- | :--- | :--- | :--- |
| `POST` | `payment/create` | `sandbox.flow.cl/api/` o `www.flow.cl/api/` | `@FormUrlEncoded` `@FieldMap`: `apiKey`, `commerceOrder`, `subject`, `currency="CLP"`, `amount`, `email`, `urlConfirmation`, `urlReturn`, `s`. Retorna `FlowCreateResponse(url, token, flowOrder)`. |
| `GET` | `payment/getStatus` | `sandbox.flow.cl/api/` o `www.flow.cl/api/` | `@Query`: `apiKey`, `token`, `s`. Retorna `FlowStatusResponse(status: 1 Pendiente / 2 Pagada / 3 Rechazada / 4 Anulada, paymentData)`. |
| `Web / Fallback` | `/planes/simulador`, `/api/flow/confirm*` | `https://gsm-web-delta.vercel.app` | Simulador sandbox y webhooks cuando `apiKey/secretKey` están en modo `MOCK` o falla conectividad sandbox. |

**Canonicalización y firma (`FlowSigner.firmarParametros`):**
1. Inserta el mapa de parámetros en un `TreeMap` para ordenamiento lexicográfico estricto de claves.
2. Serializa como `clave1=valor1&clave2=valor2...`.
3. Calcula `Mac.getInstance("HmacSHA256")` usando `FLOW_SECRET_KEY` y convierte los bytes a hexadecimal minúscula (`%02x`), agregando el resultado en el parámetro `s`.

### 16.2 Firebase Firestore, Cloud Functions v2, FCM y Appwrite Storage

| Servicio | Recurso / Archivo | Comportamiento técnico verificado |
| :--- | :--- | :--- |
| **Cloud Firestore** | `solicitudes/{codigoSeguimiento}` (`FirebaseSolicitudRepository.kt`) | Listener `callbackFlow` `.orderBy("fechaActualizacion", DESC).limit(100)`, mapeo defensivo `as? String` / `extraerEpoch`, consulta histórica `sincronizarArchivoRemoto(500)` y agregación `AggregateSource`. |
| **Cloud Firestore** | `solicitudes/{codigo}/historial/{id}` | Chat en vivo sincronizado; `comentario` cifrado con `ENC:v1:` y deduplicado en Room por `registrarSiNoExiste`. |
| **Cloud Firestore** | `usuarios/{correo}` (`UsuarioRepository.kt`) | Respaldo multi-dispositivo; si un usuario creado en otro dispositivo hace login, `autenticar()` lo descarga a Room. |
| **Appwrite Storage** | Bucket `evidencias` (`AppwriteStorageRepository.kt`) | Sube `InputFile.fromPath(...)` con `ID.unique()`; retorna URL `/storage/buckets/{bucket}/files/{id}/view` y reintenta offline desde `GsmSyncCoordinator`. |
| **Cloud Functions v2 (Triggers + REST)** | `functions/index.js` | `notificarAsignacionTicket` (`onDocumentUpdated`), `notificarNuevoMensajeChat` (`onDocumentCreated`) para Push FCM y el microservicio HTTP REST `apiSolicitudes` (`onRequest`: `GET` listado/filtro por `codigo` o `estado`, `POST` registro JSON validado en Firestore). |
| **FCM Client** | `GsmFirebaseMessagingService.kt` | Procesa Push en primer/segundo plano, oculta `ENC:`, resuelve `solicitudId` por `codigoSeguimiento` y persiste en `NotificacionDao`. |

---

## 🧪 17. Estrategia de Pruebas Automatizadas (37 Unit + 2 Compose UI)

| Tipo | Suite | Cantidad | Dobles / Cobertura exacta verificada |
| :--- | :--- | :---: | :--- |
| **Unitaria (API / Crypto)** | [`FlowPaymentRepositoryTest.kt`](app/src/test/java/com/example/gsm/repository/FlowPaymentRepositoryTest.kt) | **5** | Ordenamiento `TreeMap` + firma HMAC-SHA256, cálculo anual 20% dto., orden Flow, consulta `status = 2` y activación de plan (`FakeFlowApiService` + `FakeUsuarioDao`). |
| **Unitaria (Seguridad AES)** | [`GsmCryptoManagerTest.kt`](app/src/test/java/com/example/gsm/security/GsmCryptoManagerTest.kt) | **3** | Roundtrip AES-256-GCM UTF-8, unicidad de IV por cifrado, compatibilidad legacy sin cifrar y fallback ante Base64 corrupto. |
| **Unitaria (POO / RBAC)** | [`PoliticaRolTest.kt`](app/src/test/java/com/example/gsm/model/PoliticaRolTest.kt) | **2** | Polimorfismo en `PoliticaRol` para las 4 subclases (`CLIENTE`, `ADMINISTRADOR`, `TECNICO`, `SUPERVISOR`) y visibilidad de tickets. |
| **Unitaria (Solicitudes)** | [`SolicitudRepositoryTest.kt`](app/src/test/java/com/example/gsm/repository/SolicitudRepositoryTest.kt) | **5** | Creación + cálculo SLA, patrón `SOL-YYYY-XXXX`, asignación (`ASIGNADA`), resolución (`RESUELTA`) y CRUD de `referencia` (`FakeSolicitudDao`). |
| **Unitaria (Repositorio Principal)** | [`GsmRepositoryTest.kt`](app/src/test/java/com/example/gsm/repository/GsmRepositoryTest.kt) | **3** | Guardas RBAC (incluyendo bloqueo de escritura para `SUPERVISOR`), SLA (`6h` urgente), notas internas filtradas y flujo completo de 8 estados (`FakeSolicitudDao`, `FakeHistorialDao`, `FakeNotificacionDao`, `FakeUsuarioDao`). |
| **Unitaria (Usuarios)** | [`UsuarioRepositoryTest.kt`](app/src/test/java/com/example/gsm/repository/UsuarioRepositoryTest.kt) | **8** | Autenticación, bloqueo por cuenta inactiva, cambio obligatorio de clave, alta Admin, activación/suspensión y perfil (`FakeUsuarioDao`). |
| **Unitaria (ViewModels)** | [`AuthViewModelTest.kt`](app/src/test/java/com/example/gsm/viewmodel/AuthViewModelTest.kt), [`SolicitudViewModelTest.kt`](app/src/test/java/com/example/gsm/viewmodel/SolicitudViewModelTest.kt), [`DetalleSolicitudViewModelTest.kt`](app/src/test/java/com/example/gsm/viewmodel/DetalleSolicitudViewModelTest.kt), [`AdminDashboardViewModelTest.kt`](app/src/test/java/com/example/gsm/viewmodel/AdminDashboardViewModelTest.kt) | **11** | Auth (6), filtrado de bandeja por los 4 roles y QR (2), edición de `referencia` y ciclo de detalle (2), métricas SLA + creación de usuario `SUPERVISOR` (1). |
| **Instrumentada UI** | [`LoginFormUiTest.kt`](app/src/androidTest/java/com/example/gsm/ui/LoginFormUiTest.kt), [`CambiarPasswordFormUiTest.kt`](app/src/androidTest/java/com/example/gsm/ui/CambiarPasswordFormUiTest.kt) | **2** | Renderizado Compose, scroll, entrada de texto en formularios y estado de botones (`createComposeRule()`). |

---

## 📦 18. APK Firmado y Configuración Release

- **Keystore:** [`keystore/gsm-release.jks`](keystore/gsm-release.jks)
- **Configuración en [`app/build.gradle.kts`](app/build.gradle.kts):** `signingConfigs.release` lee `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD` desde `local.properties`; `buildTypes.release` mantiene `optimization { enable = false }` para garantizar compatibilidad con las librerías JNI de SQLCipher, Firestore y Gson.
- **Artefacto generado tras `assembleRelease`:** `app/release/app-release.apk`.

---

## ❓ 19. Preguntas Técnicas de Defensa (FAQ Arquitectura)

<details>
<summary><b>1. ¿Por qué usan Room + SQLCipher si ya tienen Cloud Firestore?</b></summary>

Porque GSM es **Offline-First**: SQLite cifrado con SQLCipher (clave de 256 bits en `SecurityKeyManager`) garantiza operación completa sin red ni latencia de consulta, mientras `GsmSyncCoordinator` reconcilia bidireccionalmente con Firestore y Appwrite cuando hay conectividad.
</details>

<details>
<summary><b>2. ¿Cómo evitan auto-notificaciones y mensajes duplicados al sincronizar con Firestore?</b></summary>

`GsmSyncCoordinator` guarda el timestamp de cada escritura local en `timestampsPropios` (`ConcurrentHashMap<String, Long>`) para ignorar el eco propio dentro de una ventana de 5 segundos, silencia alertas durante `cargaInicial` y deduplica el chat mediante `historialRepo.registrarSiNoExiste(...)`.
</details>

<details>
<summary><b>3. ¿Cómo se asegura la autenticidad de las peticiones a la API de Flow Chile?</b></summary>

`FlowSigner` ordena lexicográficamente las claves con `TreeMap`, concatena `clave=valor&...`, firma con `HmacSHA256` usando `FLOW_SECRET_KEY` (inyectada desde `local.properties` a `BuildConfig`) y adjunta el digest hexadecimal en el parámetro `s`.
</details>

<details>
<summary><b>4. ¿Cómo evitan que las evidencias desaparezcan o generen ANR por consumo de memoria?</b></summary>

`FileUtil.obtenerDatosDeUri` copia los bytes desde `content://` a `context.filesDir/evidencias/` (almacenamiento privado permanente) y comprime imágenes a `1600px` JPEG 82%; además `cargarBitmapAsync` decodifica en `Dispatchers.IO` usando un `LruCache` de 16 MB, y si no hay red `GsmSyncCoordinator` sube el archivo a Appwrite Storage en cuanto regresa Firestore.
</details>

<details>
<summary><b>5. ¿Cómo se protegen las notas internas y permisos entre empresas/roles?</b></summary>

`GsmRepository` valida el `RolUsuario` mediante aserciones `require(...)` en cada transición de negocio; `SolicitudViewModel` acota las consultas a `idsEmpresa` o `tecnicoId`; y `HistorialDao` / `functions/index.js` filtran las notas con `esComentarioInterno = 1` para que nunca lleguen ni se notifiquen al cliente.
</details>

---

## 👩‍💻👨‍💻 20. Gestión Ágil (Trello) y Autores

- **Tablero Trello del Proyecto:** [GSM — Gestión de Solicitudes Móviles](https://trello.com/b/Jncpikwr/gsm)

<div align="center">

| | Nombre | Rol en el Proyecto |
| :---: | :--- | :--- |
| 👩‍💻 | **Elizabeth Reyes** | Desarrolladora Android |
| 👨‍💻 | **Juan Varas** | Desarrollador Android |

**Asignatura:** DSY1105 - Desarrollo de Aplicaciones Móviles  
**Institución:** Duoc UC · Sede Puente Alto · CITT  
**Semestre:** 2026-2  

---

*Desarrollado en Kotlin y Jetpack Compose bajo arquitectura MVVM Offline-First y principio KISS.*

</div>

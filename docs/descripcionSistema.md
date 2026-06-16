# Descripción del Sistema — DemandaDeNintendo

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Materia:** Ingeniería de Software · FCEFyN · UNC  
**Versión:** 1.2 — 2026-06-01

---

## Índice

1. [Definición del Sistema](#1-definición-del-sistema)
2. [Arquitectura General](#2-arquitectura-general)
3. [Identificación de Eventos](#3-identificación-de-eventos)
4. [Comportamiento por Componente](#4-comportamiento-por-componente)
5. [Patrones de Diseño](#5-patrones-de-diseño)
6. [Algoritmos del Backend](#6-algoritmos-del-backend)
7. [Especificaciones Backend ↔ Firmware](#7-especificaciones-backend--firmware)
8. [Pendientes y Observaciones](#8-pendientes-y-observaciones)

---

## 1. Definición del Sistema

Sistema de monitoreo de un **depósito de farmacia** con control de accesos y detección de intrusiones mediante:

- **PIN** numérico de 4 dígitos (portón de carga/descarga)
- **RFID** (puerta del mostrador)
- **Sensor magnético** (puerta principal)
- **Sensor infrarrojo** (interior del depósito) — pendiente de implementación

La validación del PIN es **local en el firmware**, no depende del backend. Esto garantiza tolerancia a fallos de red.

### Stack Tecnológico

| Componente | Tecnología |
|---|---|
| Firmware | ESP32 · PlatformIO · C++17 · Arduino Framework |
| Backend | Spring Boot 3.5+ · Java 21 · Gradle (Kotlin DSL) |
| Base de datos | PostgreSQL 16 (Docker) · Liquibase |
| Frontend | Next.js 16 · React 19 · TypeScript · Tailwind CSS 4 |
| Contenedores | Docker Compose |
| CI/CD | GitHub Actions (build + tests unitarios en PRs) |

---

## 2. Arquitectura General

### 2.1 Diagrama de componentes

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│   ESP32      │────▶│   Backend    │────▶│  PostgreSQL  │◀───│   Frontend   │
│  (Firmware)  │ HTTP│ Spring Boot  │ JPA │              │ HTTP│  Next.js     │
│              │◀────│              │     │              │     │              │
│  Teclado     │Poll │  REST API    │     │  soft_eng_db │     │  Dashboard   │
│  RFID        │     │              │     │              │     │  (plano +    │
│  Sensor Mag. │     │              │     │              │     │   info)      │
│  Sensor IR   │     │              │     │              │     │              │
│  LED RGB     │     │              │     │              │     │              │
└──────────────┘     └──────────────┘     └──────────────┘     └──────────────┘
```

### 2.2 Principios arquitectónicos

- **Comunicación solo REST**: el frontend NO se comunica directamente con la ESP32. Todo pasa por el backend.
- **Validación local en ESP32**: el PIN se valida localmente contra el PIN almacenado en Preferences (NVS), sin BCrypt — comparación directa en texto plano. Esto garantiza tolerancia a fallos de red.
- **Polling como mecanismo de sincronización**: tanto el frontend como el firmware obtienen datos actualizados mediante polling al backend.
- **Persistencia histórica**: todo evento de acceso, alarma o cambio de configuración se persiste en PostgreSQL y queda disponible aunque el ESP32 esté desconectado.

### 2.3 Flujo de datos general

```
SENSORES ──→ ESP32 ──(HTTP POST)──→ BACKEND ──(JPA)──→ PostgreSQL
                ↑                                          │
                │              (HTTP GET polling)           │
                └───────────────────────────────────────────┘
                                                     │
                                           (HTTP GET polling)
                                                     │
                                                FRONTEND
```

---

## 3. Identificación de Eventos

### 3.1 Eventos del PIN / Portón

| Evento | Descripción |
|---|---|---|
| `CLOSED` | Portón cerrado y sistema ocioso |
| `PIN_OK` | PIN correcto, ventana de 30s abierta para abrir el portón. LED verde |
| `OPEN` | Portón abierto, sistema desbloqueado |
| `TIMEOUT` | Ventana de 30s expiró sin detectar apertura — el firmware re-bloquea el portón |
| `BLOCKED` | PIN bloqueado por fuerza bruta (≥5 intentos fallidos en 45s). LED rojo fijo por 15 min |
| `UNBLOCKED` | Fin de bloqueo por tiempo cumplido (15 min) o por desbloqueo manual desde frontend |
| `ALARM_TRIGGERED` | Bloqueo por fuerza bruta activa la alarma del sistema |

### 3.2 Eventos del RFID

| Evento | Descripción |
|---|---|
| `CLOSED` | Puerta del mostrador cerrada y bloqueada |
| `TIME_WINDOW` | Tarjeta escaneada, ventana de 10s abierta |
| `OPEN_PHASE_1` | Puerta abierta dentro de la ventana, contador de 3min iniciado |
| `OPEN_PHASE_2` | Zumbido de 1min sonando (aviso de bloqueo inminente) |
| `LOCKED` | Puerta bloqueada automáticamente tras el zumbido |

### 3.3 Eventos del sensor magnético

| Evento | Descripción |
|---|---|
| `OPEN` | Puerta principal detectada como abierta |
| `CLOSED` | Puerta principal detectada como cerrada |

### 3.4 Eventos del sistema

| Evento | Descripción |
|---|---|
| `ALL_DOORS_CLOSED` | Todos los puntos de acceso están cerrados |
| `ONE_OR_MORE_OPEN` | Al menos una puerta/portón está abierto |
| `ALARM_ACTIVE` | Alarma disparada por cualquier causa |
| `ALARM_CLEARED` | Alarma desactivada |

---

## 4. Comportamiento por Componente

### 4.1 Firmware — PIN (Portón de carga/descarga)

El PIN es el método de acceso al depósito a través del **portón de carga/descarga**.
La validación es **local en el firmware** — no depende del backend.

#### Interacción física

- Teclado matricial **4×3** con dígitos `0-9`, confirmación `#` y borrado `*`
- LED RGB: verde (OK), rojo (error/bloqueado), titilante (alarma). El canal azul no se utiliza.
- Sensor magnético: detecta si el portón está abierto o cerrado

#### Máquina de estados completa

```
LOCKED ──(PIN correcto)──→ PIN_OK (30s)
                              ├── sensor OPEN → UNLOCKED
                              │                    └── sensor CLOSED → LOCKED
                              └── expiró 30s → LOCKED (POST TIMEOUT)

LOCKED ──(≥5 fallos/45s)──→ BLOCKED (15 min)
                                ├── pasaron 15min → LOCKED (POST UNBLOCKED)
                                └── desbloqueo frontend → LOCKED (POST UNBLOCKED)
```

#### Flujo normal (LOCKED → PIN_OK → UNLOCKED → LOCKED)

```
1. Estado LOCKED: LED rojo fijo, teclado activo
2. Usuario ingresa dígitos + confirma con #
3. Firmware compara PIN contra Preferences (texto plano)
4. PIN correcto:
   a. LED verde fijo
   b. Inicia timer de 30s (ventana post-PIN)
   c. Estado → PIN_OK
   d. Reporta POST /api/access-events { success: true }
5a. Sensor detecta OPEN dentro de 30s:
    - Estado → UNLOCKED
    - Espera sensor CLOSED para volver a LOCKED
5b. Expiran 30s sin OPEN:
    - Estado → LOCKED
    - LED rojo fijo
    - POST /api/access-events { success: false, cause: "TIMEOUT" }
6. PIN incorrecto:
   a. LED rojo titilante 3 segundos
   b. REPORT: POST /api/access-events { success: false, cause: "INVALID_PIN" }
   c. Incrementa contador de fallos consecutivos
```

#### Flujo bloqueo (LOCKED → BLOCKED)

```
1. Estado LOCKED, contador de fallos activo con ventana deslizante de 45s
2. 5to fallo dentro de la ventana de 45s:
   a. LED rojo fijo
   b. Timer de 15 min (blockMinutes)
   c. Estado → BLOCKED
   d. POST /api/access-events { success: false, cause: "BLOCKED" }
   e. POST /api/access-events (activa alarma)
3. Mientras BLOCKED:
   a. Teclado ignora inputs
   b. Poll GET /api/pin/status cada 5s
4a. Expiran 15min:
    - POST cause: "UNBLOCKED"
    - Estado → LOCKED
4b. Desbloqueo manual desde frontend:
    - POST /api/pin/unblock
    - Firmware detecta por polling → Estado → LOCKED
```

#### Obtención del PIN (polling)

- Al iniciar, el ESP32 hace `GET /api/pin/current` y almacena el PIN en Preferences
- Cada 10 segundos, repite el polling para detectar cambios (cuando el admin cambia el PIN desde el frontend)
- Si el PIN cambió, actualiza la copia local
- Si la red no responde, usa backoff progresivo (5s → 30s → 60s → 5min) y sigue funcionando con el PIN que tiene guardado

### 4.2 Firmware — RFID (Puerta del mostrador)

La puerta del mostrador se controla mediante tarjetas RFID. El firmware valida cada tarjeta contra el backend y maneja una máquina de estados independiente de 5 estados.

#### Máquina de estados

```
RfidIdleState ──(tarjeta válida)──→ RfidTimeWindowState (10s)
                                         ├── sensor OPEN → RfidOpenPhase1State (3 min)
                                         │                    ├── pasaron 3 min → RfidOpenPhase2State (1 min + buzzer)
                                         │                    │                       └── fin 1 min → RfidLockedState
                                         │                    │                       └── re-toque  → RfidLockedState
                                         │                    └── re-toque → RfidLockedState
                                         └── expiró 10s → RfidLockedState
```

| Estado | Duración | LED | Buzzer |
|---|---|---|---|
| `RfidIdleState` | Infinito | Rojo | OFF |
| `RfidTimeWindowState` | 10 segundos | Verde | OFF |
| `RfidOpenPhase1State` | 3 minutos | Verde | OFF |
| `RfidOpenPhase2State` | 1 minuto | Verde | ON (2000 Hz) |
| `RfidLockedState` | Infinito | Rojo | OFF |

#### Interacción física

- Lector RFID RC522 conectado al ESP32
- Sensor magnético en la puerta del mostrador
- LED RGB: verde (ventana abierta / puerta abierta), rojo (bloqueado / idle)
- Buzzer: suena durante el último minuto antes del bloqueo automático

#### Reporte de eventos

Cada transición de estado genera un `POST /api/access-events` con `method: "RFID"`:
- Tarjeta válida → `success: true`
- Tarjeta inválida → `success: false, cause: "INVALID_CARD"`
- Ventana expirada → `success: false, cause: "TIMEOUT"`
- Re-toque manual → `success: false, cause: "MANUAL_LOCK"`
- Auto-lock → `success: false, cause: "AUTO_LOCK"`

### 4.3 Firmware — Sensor magnético (Puerta principal)

- Detecta si la puerta principal está abierta o cerrada
- Si el sistema está en estado bloqueado y el sensor detecta la puerta abierta → **activa la alarma**

### 4.4 Firmware — Sensor infrarrojo (Interior)

- Sensor PIR (Passive Infrared) con warm-up de 60s al boot
- Detección por transición LOW→HIGH (no software debounce, el sensor tiene retrigger hardware)
- Lógica de alarma: 3 pulsos en 30 segundos con todas las puertas cerradas → ALARM
- Si alguna puerta está abierta → ignora el movimiento (sin alerta ni alarma)
- Reporta al backend via `POST /api/sensor/ir-event`
- LED: rojo titilante 1Hz cuando alarma activa

### 4.5 Backend — Spring Boot

El backend es el orquestador central que:

- Persiste eventos de acceso en PostgreSQL
- Provee el PIN actual al ESP32 via `GET /api/pin/current`
- Recibe y persiste reportes de eventos del firmware via `POST /api/access-events`
- Gestiona el cambio de PIN desde el frontend via `PUT /api/pin/change`
- Expone endpoints para que el frontend consulte historial y estado
- Implementa los algoritmos sobre datos persistidos (ver sección 6)

### 4.6 Frontend — Dashboard

#### Vista 1: Plano esquemático

- Mapa visual del depósito con ubicación de puertas y sensores
- Estado en tiempo real (sin refresh manual):
  - Portón: abierto (verde) / cerrado (gris) / bloqueado (rojo)
  - Puerta mostrador: abierta / cerrada
  - Alarma: activa / inactiva
  - Sensor IR: detección de movimiento
- Actualización por polling cada N segundos

#### Vista 2: Información y gestión

- Gestión de PIN: cambio de contraseña (PIN antiguo + nuevo + confirmación)
- Últimos ingresos exitosos (timestamp, método, identidad)
- Últimos intentos fallidos (timestamp, método, causa)
- Últimas activaciones de alarma (timestamp, causa)
- Todo con timestamps y orden cronológico

---

## 5. Patrones de Diseño

### 5.1 State

**Propósito:** Determinar en qué estado se encuentra el sistema para modificar el comportamiento de los componentes.

**Estados del sistema:**
- `LOCKED` — Sistema bloqueado, esperando PIN. LED rojo fijo, teclado activo.
- `PIN_OK` — PIN correcto, ventana de 30s abierta. LED verde fijo, teclado bloqueado. El firmware espera que el sensor magnético detecte apertura o que expire el timer.
- `UNLOCKED` — Portón abierto. LED verde fijo. Teclado bloqueado. Esperando cierre del sensor magnético para volver a `LOCKED`.
- `BLOCKED` — Bloqueo por fuerza bruta (≥5 fallos en 45s). LED rojo fijo, teclado ignora inputs, timer de 15 min corriendo. Poll a `GET /api/pin/status` cada 5s para detectar desbloqueo.
- `ALARM` — Alarma activa por bloqueo de fuerza bruta. LED rojo titilante 1Hz.

**Máquina de estados:**
```
LOCKED ──(PIN correcto)──→ PIN_OK
                              ├── sensor OPEN → UNLOCKED
                              │                    └── sensor CLOSED → LOCKED
                              └── expiró 30s → LOCKED

LOCKED ──(≥5 fallos/45s)──→ BLOCKED
                                ├── pasaron 15min → LOCKED
                                └── desbloqueo frontend → LOCKED

BLOCKED ──(alarma)──→ ALARM
```

**Uso en firmware:** Implementado como `DoorState` enum con la máquina completa de 5 estados.

### 5.2 Observer (obligatorio ×2)

Ambos observadores están implementados en el frontend (`src/lib/observer/`), cumpliendo NF-24 (la reactividad no depende solo de `useState`).

**Observer 1 — GoF Observer (`lib/observer/`):**
- Sujeto abstracto: `BaseSubject<T>` con `attach()`, `detach()`, `notify()`
- 3 subjects concretos (singleton): `AlarmSubject`, `DashboardSubject`, `PinStatusSubject`
- Observadores: Componentes que se suscriben via interfaz `Observer<T>`
- Mecanismo: `useSensorPolling` y `useAlarmPolling` notifican a los subjects cada 5s; los componentes reaccionan sin estar acoplados a la fuente de datos

**Observer 2 — Bridge React (`hooks/useAlarmSubscription.ts`):**
- Conecta cualquier `Subject<T>` al ecosistema de React
- Se suscribe via `attach()`, actualiza `useState` al recibir datos, se desuscribe via `detach()` al desmontar
- Usado por: `AlarmIndicator`, `AlarmHistoryTable`, `PinSecurityCard`, `DoorStatusIndicator`

### 5.3 Strategy

**Aplicación 1 — Notificaciones de alarma:**
- Estrategia concreta Email (stub, placeholder para `JavaMailSender`)
- Estrategia concreta Console (desarrollo/testing, default)
- Estrategia concreta SMS (stub, placeholder para Twilio)
- Contexto: `NotificationService` que resuelve la estrategia activa desde `notification_config` (DB) en cada notificación
- Configuración dinámica: `PUT /api/admin/notification-strategy` desde el frontend, sin reiniciar el backend

**Aplicación 2 — Validación de acceso (futuro):**
- Estrategia concreta PIN: validación local contra PIN almacenado
- Estrategia concreta RFID: validación contra lista de UIDs autorizados
- Contexto: Servicio que delega según el método de acceso

### 5.4 State — Máquina de Estados RFID (Mostrador)

**Propósito:** Modelar el comportamiento de la puerta del mostrador con RFID como una máquina de estados independiente, con tiempos, LEDs y buzzer propios.

**Estados:**
- `RfidIdleState` — Esperando tarjeta. LED rojo.
- `RfidTimeWindowState` — Ventana de 10s post-tarjeta válida. LED verde.
- `RfidOpenPhase1State` — Puerta abierta, contador de 3 min. LED verde.
- `RfidOpenPhase2State` — Zumbido de 1 min (2000 Hz). LED verde.
- `RfidLockedState` — Puerta bloqueada. LED rojo.

Ver máquina de estados completa en `docs/architecture.md` (sección "State — Máquina de Estados de la Puerta RFID").

---

## 6. Algoritmos del Backend

La consigna exige **≥3 algoritmos distintos** sobre datos persistidos en PostgreSQL. Se documentan en `docs/hu008-algorithms.md`.

---

## 7. Especificaciones Backend ↔ Firmware

### 7.1 Validación de PIN

| Aspecto | Decisión |
|---|---|
| ¿Quién valida el PIN? | **El firmware (ESP32)** — validación local contra PIN almacenado en Preferences |
| ¿Qué almacena el ESP32? | El PIN en texto plano en Preferences (NVS, memoria no volátil) |
| ¿Cómo obtiene el PIN el ESP32? | `GET /api/pin/current` al iniciar + polling cada 10s |
| ¿Qué pasa si la red falla? | Backoff progresivo (5s → 30s → 60s → 5min). El sistema sigue funcionando con el PIN cacheado localmente |
| Formato de almacenamiento | Texto plano (sin BCrypt, sin hash) |
| ¿Campo salt separado en DB? | **No** — no aplica al no haber hashing |
| PIN por defecto | `"1234"` — insertado via Liquibase al levantar la DB |

### 7.2 Reporte de eventos

| Aspecto | Decisión |
|---|---|
| Endpoint | `POST /api/access-events` (genérico para PIN y RFID) |
| Payload | `{ "method": "PIN"|"RFID", "success": boolean, "cause": string|null }` |
| ¿Qué reporta el firmware? | Solo método, éxito/fallo + causa — **nunca envía el PIN** |
| ¿Cuándo reporta? | Inmediatamente después de cada intento de acceso |
| ¿Qué pasa si no hay conexión? | Cola de reintentos en el firmware; se reenvía cuando la conexión se restablece |

### 7.3 Teclado matricial

| Aspecto | Decisión |
|---|---|
| Teclado | Matricial **4×3** (12 teclas: 1-9, *, 0, #) |
| Confirmación | Tecla `#` — envía los dígitos ingresados |
| Borrado | Tecla `*` — borra el último dígito |
| Auto-submit | No — siempre requiere confirmación manual con `#` |
| Validación local | 4 dígitos numéricos exactamente; si no, no se envía nada |

### 7.4 LEDs y actuadores

| Aspecto | Decisión |
|---|---|
| LED | RGB (3 pines) — controlado directamente por el firmware. Canal azul sin uso |
| PIN OK | Verde fijo |
| PIN incorrecto | Rojo titilante 3 segundos |
| PIN bloqueado | Rojo fijo |
| Alarma fuerza bruta | Rojo titilante 1Hz |
| Actuador portón | No se implementa — el portón no cuenta con actuador físico |

### 7.5 Estados del portón

| Aspecto | Decisión |
|---|---|
| Sensor magnético | El firmware lee el estado en cada ciclo (lectura local) con debounce de 50ms |
| ¿Reporta al backend? | En HU-001 **no** — es solo lectura local del firmware |
| Comportamiento | Una vez abierto, queda desbloqueado hasta que el sensor detecte cierre. Al detectar cierre, el firmware pasa a estado bloqueado |

### 7.6 Bloqueo por fuerza bruta

| Aspecto | Decisión |
|---|---|
| ¿Quién cuenta los fallos? | **El firmware (ESP32)** — contador local con ventana deslizante de 45s |
| Umbral | ≥5 intentos fallidos dentro de la ventana de 45s |
| ¿Quién bloquea? | El firmware — enforcement 100% local. No depende del backend |
| Duración del bloqueo | 15 minutos (configurable vía `blockMinutes`) |
| ¿Qué pasa durante el bloqueo? | LED rojo fijo, teclado ignora inputs, polling a `GET /api/pin/status` cada 5s |
| Auto-desbloqueo | Automático tras 15 minutos. El firmware no necesita consultar al backend |
| Desbloqueo manual | Desde frontend via `POST /api/pin/unblock`. El firmware detecta el cambio via polling |
| Reporte | `POST /api/access-events { cause: "BLOCKED" | "UNBLOCKED" }` |
| Persistencia | El backend guarda `BlockEvent` para trazabilidad. El firmware NO persiste el estado de bloqueo — si se reinicia, el contador se resetea |

### 7.7 Ventana post-PIN

| Aspecto | Decisión |
|---|---|
| Duración | 30 segundos (configurable vía `postPinWindowSeconds`) |
| ¿Qué la activa? | PIN correcto validado localmente |
| LED durante ventana | Verde fijo |
| Comportamiento si abre | Sensor OPEN → estado `UNLOCKED` hasta cierre |
| Comportamiento si expira | Firmware re-bloquea → estado `LOCKED`. POST `cause: "TIMEOUT"` |
| ¿Depende del backend? | No — es 100% local en el firmware |

### 7.8 Configuración de seguridad

| Aspecto | Decisión |
|---|---|
| Parámetros | `maxAttempts`, `windowSeconds`, `blockMinutes`, `postPinWindowSeconds` |
| ¿Quién los consume? | Firmware (al iniciar via `GET /api/security/config`) y Frontend (visualización y modificación) |
| ¿Quién los modifica? | Administrador desde frontend via `PUT /api/security/config` |
| Defaults firmwares | Hardcodeados en el firmware como fallback si no hay red al iniciar |
| Persistencia | Backend: tabla `SecurityConfig` con id fijo. Firmware: Preferences (NVS) |

### 7.9 Sincronización de PIN (polling)

El firmware mantiene una copia local del PIN para poder validar sin depender de la red. La sincronización funciona así:

1. **Al iniciar:** realiza un `GET /api/pin/current`, guarda el PIN en Preferences (NVS) y lo mantiene en memoria RAM.
2. **Polling:** cada **10 segundos** repite el `GET`.
3. **Comparación local:** el firmware compara el PIN recibido con el que tiene almacenado en RAM.
   - **Si es idéntico:** no realiza ninguna escritura en NVS.
   - **Si cambió:** actualiza Preferences con el nuevo PIN y comienza a usarlo para validaciones.
4. **Tolerancia a fallos de red:** si el backend no responde, backoff progresivo (5s → 30s → 60s → 5min) y el firmware continúa operando con el PIN cacheado.

### 7.10 Implicaciones con otras interfaces

| Interfaz | Implicación |
|---|---|
| **Firmware → Backend** | El ESP32 hace polling cada 10s a `GET /api/pin/current`. Si la red falla, opera con el PIN cacheado |
| **Backend → DB** | `AccessEvent` persiste: `id`, `method`, `success`, `cause`, `timestamp` |
| **Backend → Frontend (HU-003)** | El mismo `POST /api/access-events` alimenta el historial. El frontend consumirá `GET /api/access-events` con paginación |
| **Seguridad** | El PIN viaja en texto plano por HTTP. Mejora pendiente: agregar HTTPS |

---

## 8. Pendientes y Observaciones

### 8.1 Por definir / implementar

- [ ] **Algoritmos del backend** — Definir los 3 algoritmos obligatorios. Documentar en `docs/hu008-algorithms.md`
- [ ] **Diagramas UML** — Componentes, clases del backend, secuencia
- [ ] **Cola de reintentos en firmware** — `postAccessEvent()` debe encolar eventos fallidos
- [ ] **Endpoint de alarmas** — `GET /api/alarms` con historial
- [ ] **Infrarrojo** — Definir cómo reporta los pulsos y cómo se consumen en el backend

### 8.2 Resuelto

- [x] **HU-001** — Firmware + Backend implementados y funcionales
- [x] **HU-002** — Bloqueo por fuerza bruta (≥5 fallos/45s, 15 min auto/manual) + ventana post-PIN (30s). Backend y firmware implementados
- [x] **HU-003** — Gestión de PIN (cambio desde frontend) y dashboard (historial, estado, polling)
- [x] **HU-004** — Firmware RFID con máquina de estados de 5 estados, buzzer y LEDs
- [x] **HU-005** — Backend CRUD de tarjetas RFID + endpoint de validación. Frontend con pantalla de gestión
- [x] **Contratos de API** — `GET /api/pin/current`, `POST /api/access-events`, `GET /api/pin/status`, `POST /api/pin/unblock`, `GET/PUT /api/security/config`, `PUT /api/pin/change`, `GET /api/access-events`, `POST /api/rfid/validate`, `GET/POST/DELETE /api/rfid/cards` documentados en `docs/api-spec.md`
- [x] **POST /api/access-events** — Endpoint genérico con campo `method` ("PIN"/"RFID"). Causas: `INVALID_PIN`, `BLOCKED`, `TIMEOUT`, `SYSTEM_ERROR`, `INVALID_CARD`, `MANUAL_LOCK`, `AUTO_LOCK`
- [x] **Envelope `{data, error, pagination}`** — Backend implementa el envelope unificado con `error: null` en respuestas exitosas
- [x] **Tercer patrón GoF** — State aplicado a la máquina de estados RFID (5 estados)
- [x] **Sensor magnético en HU-001** — Solo lectura local del firmware. No reporta al backend
- [x] **Validación local** — El firmware valida el PIN, no el backend
- [x] **RFID** — Endpoints, comportamiento completo y máquina de estados implementados

---

<div align="center">
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

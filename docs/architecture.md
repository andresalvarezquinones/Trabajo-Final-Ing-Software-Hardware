# Patrones de Diseño — Arquitectura del Backend

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Alcance:** Backend Spring Boot — Patrones GoF aplicados

---

## Nota sobre Algoritmos y Strategy

Los **3 algoritmos del backend** (`AccessFrequencyRollingAverage`, `FailedAccessAnomalyDetector`, `PinLifespanSecurityAnalyzer`) son **unidades independientes** en el código. Cada uno lee datos desde PostgreSQL, aplica una transformación diferente, y expone resultados semánticamente distintos vía API REST.

**Strategy NO se aplica a los algoritmos** porque cada uno resuelve un problema diferente:
- Algo 1: ¿Con qué frecuencia se usa el depósito?
- Algo 2: ¿Hay intentos fallidos anómalos?
- Algo 3: ¿Cuándo se usa el depósito?

Strategy, por definición, se usa para resolver **el mismo problema con diferentes métodos**. Por eso, Strategy se aplica a la **capa de notificaciones** (mismo problema: "notificar alarma", diferentes métodos: email vs consola), y no a los algoritmos.

---

## Strategy — Notificaciones de Alarma

> ✅ **Implementado en DN-096.** Las clases `NotificationStrategy`, `EmailNotificationStrategy`, `ConsoleNotificationStrategy`, `SmsNotificationStrategy` y `NotificationService` existen y están conectadas a `AlarmEventService`. La estrategia activa se lee desde la tabla `notification_config` (singleton row) en cada `notifyAlarm()`, y se puede cambiar en caliente via `PUT /api/admin/notification-strategy` sin reiniciar el backend. Pendiente: implementar `JavaMailSender` en EmailStrategy y un proveedor real para SMS.

### Justificación

El backend recibe eventos de acceso desde el firmware (ESP32). Cuando un evento indica una condición de alarma — por ejemplo, `BLOCKED` por fuerza bruta o `TIMEOUT` de ventana — el sistema debe alertar al administrador del depósito. El **canal de notificación** puede variar según el entorno (producción vs. desarrollo) o las preferencias del operador, pero el **propósito** siempre es el mismo: informar que se disparó una alarma.

Esto encaja perfectamente con el patrón **Strategy**: un contexto (`NotificationService`) delega la acción de "enviar alerta" en una estrategia concreta intercambiable configurada en runtime.

### Participantes

| Rol | Clase / Interface | Responsabilidad |
|---|---|---|---|
| **Strategy** | `NotificationStrategy` | Interface que define `sendAlarmNotification(AlarmDetails)` |
| **ConcreteStrategy 1** | `EmailNotificationStrategy` | Envía email al administrador via `JavaMailSender` |
| **ConcreteStrategy 2** | `ConsoleNotificationStrategy` | Escribe la alarma en logs (desarrollo / testing) |
| **ConcreteStrategy 3** | `SmsNotificationStrategy` | Envía SMS al administrador via proveedor externo (stub) |
| **Context** | `NotificationService` | Recibe la solicitud de notificación, resuelve la estrategia activa desde `notification_config` (DB) y delega |
| **Config Entity** | `NotificationConfig` | Singleton row (id=1) con el nombre de la estrategia activa |
| **Admin API** | `AdminNotificationController` | Expone `GET/PUT /api/admin/notification-strategy` para leer/cambiar la estrategia en caliente |

### Diagrama de clases (Mermaid)

```mermaid
classDiagram
    class NotificationStrategy {
        <<interface>>
        +sendAlarmNotification(AlarmDetails details)
    }

    class EmailNotificationStrategy {
        -JavaMailSender mailSender
        +sendAlarmNotification(AlarmDetails details)
    }

    class ConsoleNotificationStrategy {
        -Logger logger
        +sendAlarmNotification(AlarmDetails details)
    }

    class SmsNotificationStrategy {
        +sendAlarmNotification(AlarmDetails details)
    }

    class NotificationService {
        -Map~String, NotificationStrategy~ strategyMap
        +notifyAlarm(AlarmDetails details)
    }

    class NotificationConfig {
        +int id
        +String strategy
    }

    class NotificationConfigService {
        +getConfig() NotificationConfig
        +updateConfig(strategy) NotificationConfig
    }

    class AdminNotificationController {
        +getStrategy() ResponseEntity
        +updateStrategy(request) ResponseEntity
    }

    class AlarmDetails {
        +String method
        +String cause
        +Instant timestamp
    }

    NotificationStrategy <|.. EmailNotificationStrategy : implements
    NotificationStrategy <|.. ConsoleNotificationStrategy : implements
    NotificationStrategy <|.. SmsNotificationStrategy : implements
    NotificationService --> NotificationStrategy : resolves from Map
    NotificationService ..> NotificationConfig : reads active strategy
    NotificationConfigService --> NotificationConfig : CRUD
    AdminNotificationController --> NotificationConfigService : delegates
    NotificationService ..> AlarmDetails : receives
    EmailNotificationStrategy ..> AlarmDetails : uses
    ConsoleNotificationStrategy ..> AlarmDetails : uses
    SmsNotificationStrategy ..> AlarmDetails : uses
```

### Flujo de ejecución

1. Firmware detecta alarma localmente (fuerza bruta, timeout, intrusión).
2. Firmware reporta al backend: `POST /api/access-events` con `success: false, cause: "BLOCKED"`.
3. Backend persiste el evento en `AccessEvent`.
4. Un componente analizador determina que el evento representa una alarma.
5. Invoca `notificationService.notifyAlarm(details)`.
6. `NotificationService` lee la estrategia activa desde `notification_config` (DB):
   - `SELECT strategy FROM notification_config WHERE id = 1`
7. Busca la estrategia en su `Map<String, NotificationStrategy>` y delega:
   - Si `strategy = "EMAIL"` → envía email real (stub actualmente).
   - Si `strategy = "CONSOLE"` → loguea en consola.
   - Si `strategy = "SMS"` → envía SMS (stub actualmente).
8. Persiste un `NotificationLog` con el resultado (DELIVERED / FAILED).

> **La estrategia se resuelve en cada llamada, no al iniciar el backend.** El admin puede cambiarla desde el frontend via `PUT /api/admin/notification-strategy` y el cambio se aplica inmediatamente a la siguiente notificación.

### Configuración

La estrategia activa se persiste en la tabla `notification_config` (singleton row, default `CONSOLE`). El admin la cambia desde el frontend:

```
GET  /api/admin/notification-strategy   → { data: { strategy: "CONSOLE", ... } }
PUT  /api/admin/notification-strategy   → body: { strategy: "EMAIL" }
                                          → 200: { data: { strategy: "EMAIL", ... } }
                                          → 422: { error: "Invalid strategy: ..." }
```

**Valores válidos:** `CONSOLE`, `EMAIL`, `SMS` (definidos por `NotificationChannel` enum).

> No se requiere reiniciar el backend. La estrategia se lee desde la DB en cada `notifyAlarm()`.  
> En producción se recomienda `EMAIL` (configurando `spring.mail.*`) o `SMS` (con un proveedor como Twilio).

### ¿Por qué cumple la consigna?

- **≥2 estrategias concretas:** `ConsoleNotificationStrategy`, `EmailNotificationStrategy` y `SmsNotificationStrategy`.
- **Intercambiables en runtime:** Se elige via `PUT /api/admin/notification-strategy` desde el frontend sin reiniciar el backend. La estrategia activa se lee desde DB en cada notificación.
- **Resuelven el mismo problema:** Las tres notifican una alarma; solo cambia el medio.
- **Justificado en el dominio:** Un sistema de seguridad de farmacia requiere alertar ante intrusiones.
- **Persistencia de configuración:** La estrategia activa se guarda en `notification_config` y sobrevive reinicios del backend.
- **Historial de delivery:** Cada notificación persiste un `NotificationLog` consultable via `GET /api/notifications`.

---

## Observer — Notificaciones en el Frontend

Los 2 patrones **Observer** requeridos (NF-23) están implementados en el frontend y documentados en detalle en [`docs/frontend-observability-and-patterns.md`](frontend-observability-and-patterns.md).

### Justificación

El dashboard necesita reflejar cambios de estado (alarmas, PIN, eventos de acceso) sin que los componentes estén acoplados a la fuente de datos. El patrón **Observer** permite que múltiples componentes reaccionen a un mismo evento sin conocerse entre sí, y el **Bridge React** (`useAlarmSubscription`) conecta esa mecánica GoF con el modelo de estado de React, cumpliendo NF-24.

### Participantes

| # | Patrón | Clase / Interface | Responsabilidad |
|---|---|---|---|
| **Observer 1** | GoF | `Subject<T>` / `Observer<T>` / `BaseSubject<T>` | Infraestructura GoF: attach, detach, notify |
| | | `AlarmSubject` | Singleton. Notifica eventos de alarma (`AlarmEventData`) |
| | | `DashboardSubject` | Singleton. Notifica actualización completa del dashboard (`DashboardUpdateData`) |
| | | `PinStatusSubject` | Singleton. Notifica cambios de estado del PIN/puerta (`PinStatusData`) |
| **Observer 2** | Bridge React | `useAlarmSubscription<T>(subject)` | Hook que subscribe un componente a un Subject y actualiza su estado via `useState` |

### Diagrama de clases (Mermaid)

```mermaid
classDiagram
    class Observer~T~ {
        <<interface>>
        +update(data: T)
    }

    class Subject~T~ {
        <<interface>>
        +attach(observer: Observer~T~)
        +detach(observer: Observer~T~)
        +notify(data: T)
    }

    class BaseSubject~T~ {
        #Set~Observer~T~~ observers
        +attach(observer: Observer~T~)
        +detach(observer: Observer~T~)
        +notify(data: T)
    }

    class AlarmSubject {
        -AlarmEventData latest
        +getInstance() AlarmSubject
        +notifyAlarm(data: AlarmEventData)
    }

    class DashboardSubject {
        -DashboardUpdateData latest
        +getInstance() DashboardSubject
        +notifyDashboard(data: DashboardUpdateData)
    }

    class PinStatusSubject {
        -PinStatusData latest
        +getInstance() PinStatusSubject
        +notifyPinStatus(data: PinStatusData)
    }

    class useAlarmSubscription {
        +useAlarmSubscription(subject, initial?) T
    }

    class PinSecurityCard
    class DoorStatusIndicator
    class AlarmIndicator
    class AlarmHistoryTable
    class DashboardContent

    Subject~T~ <|.. BaseSubject~T~ : implements
    BaseSubject~T~ <|-- AlarmSubject : extends
    BaseSubject~T~ <|-- DashboardSubject : extends
    BaseSubject~T~ <|-- PinStatusSubject : extends
    useAlarmSubscription --> Subject~T~ : subscribes
    useAlarmSubscription ..> Observer~T~ : creates
    PinSecurityCard ..> useAlarmSubscription : uses
    DoorStatusIndicator ..> useAlarmSubscription : uses
    AlarmIndicator ..> useAlarmSubscription : uses
    AlarmHistoryTable ..> useAlarmSubscription : uses
    DashboardContent ..> useAlarmSubscription : uses
```

### Flujo de ejecución

```
useSensorPolling (cada 5s)
  → sensors.service.getPinStatus()
  → PinStatusSubject.notifyPinStatus(status)    ← Observer 1 notifica
  → useAlarmSubscription detecta el cambio       ← Observer 2 bridge
  → PinSecurityCard / DoorStatusIndicator se re-renderizan

useAlarmPolling (cada 5s)
  → alarms.service.getLatestAlarm()
  → AlarmSubject.notifyAlarm(latestAlarm)         ← Observer 1 notifica
  → useAlarmSubscription detecta el cambio        ← Observer 2 bridge
  → AlarmIndicator / AlarmHistoryTable se re-renderizan

DashboardSubject.notifyDashboard(data)            ← ciclo completo de dashboard
  → useAlarmSubscription
  → DashboardContent se actualiza
```

> El backend no implementa Observer. La notificación de alarmas se resuelve con el patrón **Strategy** (ver sección anterior).

### ¿Por qué cumple la consigna?

- **Observer ×2:** GoF puro (`lib/observer/`) + Bridge React (`useAlarmSubscription`).
- **≥2 subjects concretos:** 3 subjects singleton (`AlarmSubject`, `DashboardSubject`, `PinStatusSubject`).
- **Acoplamiento dinámico:** Los componentes se suscriben y desuscriben via `useEffect`.
- **Notificación uno-a-muchos:** Un Subject puede tener N observers.
- **Bridge a React:** `useAlarmSubscription` permite que componentes React reaccionen sin depender solo de `useState` (NF-24).
- **Justificado en el dominio:** Alarmas, estado del PIN y datos del dashboard son eventos que múltiples componentes deben reflejar.

## State — Máquina de Estados del Portón

### Justificación

El firmware del ESP32 maneja el portón de carga/descarga, y su comportamiento cambia radicalmente según el estado en que se encuentre: cuando está `LOCKED` el teclado acepta input; cuando está `BLOCKED` ignora teclas; cuando está `PIN_OK` corre un timer de 30s. Modelar esto con condicionales (`if`/`switch`) escala mal a medida que crecen los estados y transiciones.

El patrón **State** encapsula cada estado como un objeto independiente que sabe cómo comportarse y cómo transicionar al siguiente estado.

### Participantes

| Rol | Componente | Responsabilidad |
|---|---|---|
| **Context** | `DoorController` (main loop) | Mantiene referencia al estado actual y delega comportamiento |
| **State** | `DoorState` (enum class) | Define interfaz: `handleKeyPress()`, `handleSensorRead()`, `onEnter()`, `onExit()` |
| **ConcreteState 1** | `LockedState` | Espera PIN, teclado activo, LED rojo fijo. Transiciona a `PinOkState` (PIN ok) o `BlockedState` (≥5 fallos) |
| **ConcreteState 2** | `PinOkState` | Ventana de 30s post-PIN correcto. LED verde fijo. Transiciona a `UnlockedState` (sensor OPEN) o `LockedState` (timeout) |
| **ConcreteState 3** | `UnlockedState` | Portón abierto. LED verde fijo. Transiciona a `LockedState` (sensor CLOSED) |
| **ConcreteState 4** | `BlockedState` | Bloqueo por fuerza bruta. LED rojo fijo. Timer de 15 min. Poll a `GET /api/pin/status`. Transiciona a `LockedState` (fin de bloqueo) |

### Máquina de estados

```
LOCKED ──(PIN correcto)──→ PIN_OK (30s)
                              ├── sensor OPEN → UNLOCKED
                              │                    └── sensor CLOSED → LOCKED
                              └── expiró 30s → LOCKED

LOCKED ──(≥5 fallos/45s)──→ BLOCKED (15 min)
                                ├── pasaron 15min → LOCKED
                                └── desbloqueo frontend → LOCKED
```

### Diagrama de clases (Mermaid)

```mermaid
stateDiagram-v2
    [*] --> LOCKED
    LOCKED --> PIN_OK : PIN correcto
    PIN_OK --> UNLOCKED : sensor OPEN
    PIN_OK --> LOCKED : timeout 30s
    UNLOCKED --> LOCKED : sensor CLOSED
    LOCKED --> BLOCKED : ≥5 fallos en 45s
    BLOCKED --> LOCKED : fin 15 min / desbloqueo manual
```

### ¿Por qué cumple la consigna?

- **≥2 estados concretos:** `LOCKED`, `PIN_OK`, `UNLOCKED`, `BLOCKED` (4 estados).
- **Cada estado encapsula su comportamiento:** No hay `if/switch` gigantes — cada estado maneja su lógica.
- **Transiciones explícitas:** Cada estado sabe a qué estado siguiente ir y bajo qué condición.
- **Justificado en el dominio:** Un sistema de control de acceso ES inherentemente una máquina de estados.

---

## State — Máquina de Estados de la Puerta RFID (Mostrador)

### Justificación

La puerta del mostrador, controlada por RFID, tiene un comportamiento diferente al portón de carga/descarga. Mientras que el portón usa PIN con bloqueo por fuerza bruta, el RFID usa tarjeta con ventanas de tiempo, contador de apertura y zumbido de advertencia. Modelar esto con el mismo patrón **State** pero con una máquina independiente permite encapsular cada estado como un objeto separado sin acoplar la lógica de ambas puertas.

### Participantes

| Rol | Componente | Responsabilidad |
|---|---|---|
| **Context** | `RfidDoorController` (main loop) | Mantiene referencia al estado RFID actual y delega comportamiento |
| **State** | `RfidState` (interfaz) | Define interfaz: `handleCardScanned()`, `handleSensorRead()`, `onEnter()`, `onExit()` |
| **ConcreteState 1** | `RfidIdleState` | Espera tarjeta, LED rojo. Transiciona a `RfidTimeWindowState` (tarjeta válida) |
| **ConcreteState 2** | `RfidTimeWindowState` | Ventana de 10s post-tarjeta válida. LED verde. Transiciona a `RfidOpenPhase1State` (sensor OPEN) o `RfidLockedState` (timeout) |
| **ConcreteState 3** | `RfidOpenPhase1State` | Puerta abierta, contador de 3 min. LED verde. Transiciona a `RfidOpenPhase2State` (3 min) o `RfidLockedState` (re-toque) |
| **ConcreteState 4** | `RfidOpenPhase2State` | Zumbido 1 min (2000 Hz). LED verde. Transiciona a `RfidLockedState` (fin zumbido o re-toque) |
| **ConcreteState 5** | `RfidLockedState` | Puerta bloqueada. LED rojo. Transiciona a `RfidTimeWindowState` (tarjeta válida) |

### Máquina de estados

```
RfidIdleState ──(tarjeta válida)──→ RfidTimeWindowState (10s)
                                         ├── sensor OPEN → RfidOpenPhase1State (3 min)
                                         │                    ├── pasaron 3 min → RfidOpenPhase2State (1 min + buzzer)
                                         │                    │                       └── fin 1 min → RfidLockedState
                                         │                    │                       └── re-toque  → RfidLockedState
                                         │                    └── re-toque → RfidLockedState
                                         └── expiró 10s → RfidLockedState
```

### Estados y timing

| Estado | Duración | LED | Buzzer | Transición |
|---|---|---|---|---|
| `RfidIdleState` | Infinito | Rojo | OFF | Tarjeta válida → `RfidTimeWindowState` |
| `RfidTimeWindowState` | 10 segundos | Verde | OFF | Sensor abre → `RfidOpenPhase1State`; Timeout → `RfidLockedState` |
| `RfidOpenPhase1State` | 3 minutos | Verde | OFF | 3 min pasan → `RfidOpenPhase2State`; Re-toque → `RfidLockedState` |
| `RfidOpenPhase2State` | 1 minuto | Verde | ON (tone 2000 Hz) | 1 min pasa → `RfidLockedState`; Re-toque → `RfidLockedState` |
| `RfidLockedState` | Infinito | Rojo | OFF | Tarjeta válida → `RfidTimeWindowState` |

### ¿Por qué cumple la consigna?

- **≥2 estados concretos adicionales:** 5 estados RFID fuera de los 4 del portón (total 9 entre ambas máquinas).
- **Cada estado encapsula su comportamiento:** La lógica de timers, buzzer, y LED es propia de cada estado.
- **Transiciones explícitas:** Cada estado sabe a qué estado siguiente ir y bajo qué condición (tiempo, sensor, re-toque).
- **Máquina independiente:** No comparte estado con el portón PIN — cada puerta tiene su propia máquina de estados, lo cual es correcto porque son dos puntos de acceso independientes con comportamientos distintos.
- **Justificado en el dominio:** Una puerta de mostrador con RFID tiene tiempos, sensores y actuadores diferentes a un portón de carga/descarga con PIN.

---

## Frontend Architecture

**Componente:** Frontend Dashboard  
**Stack:** Next.js 16 · React 19 · TypeScript · Tailwind CSS 4 · Vitest  
**Documentación completa:** [`docs/frontend-architecture.md`](frontend-architecture.md)  
**Patrones de diseño frontend:** [`docs/frontend-observability-and-patterns.md`](frontend-observability-and-patterns.md)

---

### Resumen

El frontend es un dashboard SPA construido con Next.js App Router que se comunica exclusivamente con el backend Spring Boot vía REST. Proporciona visualización en vivo del estado del depósito, gestión de PIN y tarjetas RFID, y analíticas sobre datos históricos.

### Arquitectura en capas

```
app/ (páginas) → components/ (UI) → hooks/ + context/ (estado) → services/ (API)
                                                                      ↓
                                                               Backend REST
```

### Patrón Observer (GoF) en el Frontend

Implementado en `src/lib/observer/` como un sistema de Subjects y Observers desacoplado de React, con un bridge (`useAlarmSubscription`) que conecta las notificaciones Observer al estado de React.

**Subjects concretos:**

| Subject | Propósito |
|---|---|
| `AlarmSubject` | Notifica eventos de alarma a los componentes del dashboard |
| `DashboardSubject` | Notifica actualizaciones completas del dashboard |
| `PinStatusSubject` | Notifica cambios de estado del PIN |

Ver [`docs/frontend-observability-and-patterns.md`](frontend-observability-and-patterns.md) para la documentación completa del Observer y otros patrones.

### Provider Pattern

`DashboardProvider` (en `context/dashboard-context.tsx`) inyecta los datos de polling (pinStatus, accessEvents) a todo el árbol del dashboard sin prop drilling. Utiliza `useSensorPolling` internamente para el loop de actualización cada 5 segundos.

### Service Layer

Cada archivo en `services/` encapsula las llamadas `fetch()` al backend, validando el envelope unificado `{ data, error, pagination }` definido en `docs/api-spec.md`. Esto permite testear los servicios de forma aislada mockeando `global.fetch`.

### Server Components y Client Components

Next.js App Router permite decidir qué componentes se renderizan en el servidor. Las páginas raíz (`app/*/page.tsx`) son Server Components que delegan en Client Components (`"use client"`) solo cuando se necesita interactividad (hooks, estado, event handlers).

### Flujo de datos principal

```
1. DashboardProvider monta useSensorPolling(5000)
2. Cada 5s: sensors.service.getPinStatus() + sensors.service.getAccessEvents()
3. Resultados → Context → DashboardContent → widgets por props
4. Analytics: fetch único al montar → PinSecurityCard, AnomalyIndicator, AccessFrequencyChart
```

---

### ¿Por qué cumple la consigna?

- **Observer ×2 implementados en frontend:** GoF Observer (`lib/observer/`) + Bridge React (`useAlarmSubscription`). 3 subjects concretos: `AlarmSubject`, `DashboardSubject`, `PinStatusSubject`.
- **Strategy implementado:** Notificaciones de alarma (Email vs Console).
- **State implementado ×2:** Máquina de estados del portón PIN (4 estados) y máquina de estados RFID (5 estados).
- **≥3 algoritmos:** AccessFrequencyRollingAverage, FailedAccessAnomalyDetector, PinLifespanSecurityAnalyzer.
- **Service Layer en frontend:** Separa la lógica de fetching de la UI.
- **Provider Pattern:** Evita prop drilling para datos de polling.
- **NF-24:** La reactividad del frontend no depende solo de `useState` — los Subjects del Observer pattern manejan notificaciones de dominio.

---

<div align="center">
  <img src="../docs/logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

# Patrones de Diseño — Arquitectura del Backend

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Alcance:** Backend Spring Boot — Patrones GoF aplicados

---

## Strategy — Notificaciones de Alarma

### Justificación

El backend recibe eventos de acceso desde el firmware (ESP32). Cuando un evento indica una condición de alarma — por ejemplo, `BLOCKED` por fuerza bruta o `TIMEOUT` de ventana — el sistema debe alertar al administrador del depósito. El **canal de notificación** puede variar según el entorno (producción vs. desarrollo) o las preferencias del operador, pero el **propósito** siempre es el mismo: informar que se disparó una alarma.

Esto encaja perfectamente con el patrón **Strategy**: un contexto (`NotificationService`) delega la acción de "enviar alerta" en una estrategia concreta intercambiable configurada en runtime.

### Participantes

| Rol | Clase / Interface | Responsabilidad |
|---|---|---|
| **Strategy** | `NotificationStrategy` | Interface que define `sendAlarmNotification(AlarmDetails)` |
| **ConcreteStrategy 1** | `EmailNotificationStrategy` | Envía email al administrador via `JavaMailSender` |
| **ConcreteStrategy 2** | `ConsoleNotificationStrategy` | Escribe la alarma en logs (desarrollo / testing) |
| **Context** | `NotificationService` | Recibe la solicitud de notificación y delega a la estrategia activa |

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

    class NotificationService {
        -NotificationStrategy strategy
        +notifyAlarm(AlarmDetails details)
    }

    class AlarmDetails {
        +String method
        +String cause
        +Instant timestamp
    }

    NotificationStrategy <|.. EmailNotificationStrategy : implements
    NotificationStrategy <|.. ConsoleNotificationStrategy : implements
    NotificationService --> NotificationStrategy : uses
    NotificationService ..> AlarmDetails : receives
    EmailNotificationStrategy ..> AlarmDetails : uses
    ConsoleNotificationStrategy ..> AlarmDetails : uses
```

### Flujo de ejecución

1. Firmware detecta alarma localmente (fuerza bruta, timeout, intrusión).
2. Firmware reporta al backend: `POST /api/access-events` con `success: false, cause: "BLOCKED"`.
3. Backend persiste el evento en `AccessEvent`.
4. Un componente analizador determina que el evento representa una alarma.
5. Invoca `notificationService.notifyAlarm(details)`.
6. `NotificationService` delega a la estrategia configurada:
   - Si `notification.strategy=EMAIL` → envía email real.
   - Si `notification.strategy=CONSOLE` → loguea en consola.

### Configuración

```properties
# application.properties
notification.strategy=CONSOLE
```

En producción se cambia a `EMAIL` y se configura `spring.mail.*`.

### ¿Por qué cumple la consigna?

- **≥2 estrategias concretas:** `EmailNotificationStrategy` y `ConsoleNotificationStrategy`.
- **Intercambiables en runtime:** Se elige via configuración sin modificar código.
- **Resuelven el mismo problema:** Ambas notifican una alarma; solo cambia el medio.
- **Justificado en el dominio:** Un sistema de seguridad de farmacia requiere alertar ante intrusiones.

---

## Observer — Distribución de Eventos de Alarma

### Justificación

El backend recibe eventos provenientes del firmware o de los servicios de control de acceso. Cuando se detecta una condición de alarma —por ejemplo, fuerza bruta en PIN, timeout de ventana o intrusión— el sistema debe **notificar a múltiples componentes** sin acoplar la lógica de detección con la lógica de reacción.

Esto encaja con el patrón **Observer**: un sujeto (`AlarmSubject`) publica un `AlarmEvent` y varios observers concretos reaccionan de manera independiente. Así, agregar nuevos destinos de notificación no obliga a modificar la lógica central de alarmas.

### Participantes

| Rol | Clase / Interface | Responsabilidad |
|---|---|---|
| **Subject** | `AlarmSubject` | Mantiene la lista de observers y notifica eventos de alarma |
| **Event** | `AlarmEvent` | Transporta tipo, timestamp y causa de la alarma |
| **Observer** | `AlarmObserver` | Interfaz que define `update(AlarmEvent)` |
| **ConcreteObserver 1** | `EventLogger` | Persiste o registra el evento de alarma |
| **ConcreteObserver 2** | `NotificationService` | Reacciona a la alarma y delega el canal de notificación |

### Diagrama de clases (Mermaid)

```mermaid
classDiagram
    class AlarmEvent {
        +String type
        +LocalDateTime timestamp
        +String cause
    }

    class AlarmSubject {
        -List~AlarmObserver~ observers
        +attach(observer: AlarmObserver)
        +detach(observer: AlarmObserver)
        +notifyObservers(event: AlarmEvent)
    }

    class AlarmObserver {
        <<interface>>
        +update(event: AlarmEvent)
    }

    class EventLogger {
        +update(event: AlarmEvent)
    }

    class NotificationService {
        -NotificationStrategy strategy
        +update(event: AlarmEvent)
    }

    class AlarmService {
        +triggerAlarm(cause: String)
    }

    class BruteForceGuard
    class TimeWindowService
    class SensorService

    BruteForceGuard --> AlarmService
    TimeWindowService --> AlarmService
    SensorService --> AlarmService

    AlarmObserver <|.. EventLogger : implements
    AlarmObserver <|.. NotificationService : implements
    AlarmSubject --> "1..*" AlarmObserver : notifies
    AlarmService --> AlarmSubject : triggers
    AlarmService ..> AlarmEvent : creates
    NotificationService ..> NotificationStrategy : delegates

```
### Flujo de ejecución

1. BruteForceGuard, TimeWindowService o SensorService detectan una condición anómala.
2. Invocan a AlarmService.
3. AlarmService crea un AlarmEvent.
4. AlarmService dispara el evento sobre AlarmSubject.
5. AlarmSubject notifica a todos los observers registrados.
6. EventLogger persiste o registra el evento.
7. NotificationService decide cómo comunicar la alarma usando Strategy.

---

### ¿Por qué cumple la consigna?

- Hay un Subject claro que centraliza la publicación de alarmas.
- Hay múltiples observers concretos.
- La lógica de reacción queda desacoplada de la detección.
- Permite agregar más observadores sin tocar el sujeto.
- Los observers pueden suscribirse o desuscribirse dinámicamente.

---

## Patrones pendientes de documentar

- **Observer (×1)** — Pendiente 
- **State** — Pendiente de definir ubicación (backend vs. firmware)
- **Tercer patrón GoF** — Pendiente de elección

---

<div align="center">
  <img src="../docs/logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

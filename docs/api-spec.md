# Contratos de API — DemandaDeNintendo

**Alcance:** HU-002 — Bloqueo por Fuerza Bruta y Ventana de Tiempo + HU-003 — Gestión de PIN y Visualización en Dashboard + HU-004 — Funcionamiento del RFID en el ESP32 + HU-005 — Gestión de Tarjetas RFID

---

## Formato de respuesta

Todas las respuestas usan el envelope unificado:

```json
{
  "data": { ... },
  "error": { ... },
  "pagination": { ... }
}
```

| Campo | Tipo | Descripción |
|---|---|---|
| `data` | object \| array \| null | Payload en `2xx`. `null` en errores. |
| `error` | object \| null | Detalle en `4xx`/`5xx`. `null` en éxitos. |
| `pagination` | object \| null | Solo en listados paginados. |

**Estructura de `error`:**

```json
{
  "code": "VALIDATION_ERROR",
  "message": "Invalid request body",
  "details": [
    { "field": "pin", "message": "pin is required" }
  ]
}
```

---

## Endpoints

### Validación de PIN (Firmware)

> **Nota:** El PIN se valida **localmente en el firmware** (ESP32), no en el backend.
> Esto garantiza tolerancia a fallos de red. Ver `docs/descripcionSistema.md` §4.1.

- El firmware obtiene el PIN actual via `GET /api/pin/current`
- Almacena el PIN en Preferences (NVS) en texto plano
- Compara el PIN ingresado localmente en `LockedState`
- Si es correcto: transición a `PinOkState` (ventana de 30s), LED verde
- Si es incorrecto: LED rojo 3s, `BruteForceGuard` cuenta el fallo
- Si 5+ fallos en 45s: bloqueo 15 min, estado `BlockedState`
- Eventos reportados via `POST /api/access-events` (no hay endpoint de validación en backend)

---

### `POST /api/access-events`

Recibe reportes de eventos de acceso desde el firmware. Solo resultado y método — **nunca el PIN en texto plano**.

**Request — reporte de expiración de ventana (emitido por firmware):**
```http
POST /api/access-events
Content-Type: application/json

{
  "method": "PIN",
  "success": false,
  "cause": "TIMEOUT"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `method` | string | Sí | `"PIN"` o `"RFID"` |
| `success` | boolean | Sí | `true` si el acceso fue autorizado |
| `cause` | string \| null | Condicional | Obligatorio si `success: false`. |

**Causas definidas — PIN / general:**
| Causa | Descripción |
|---|---|
| `INVALID_PIN` | PIN incorrecto ingresado desde el teclado del firmware. |
| `BLOCKED` | Sistema bloqueado por fuerza bruta. Generado por el firmware al superar el umbral y reportado via `POST /api/access-events`. |
| `TIMEOUT` | Ventana de tiempo expirada sin detección de apertura (30 s para PIN, 10 s para RFID). Emitido por el firmware. |
| `SYSTEM_ERROR` | Error interno del sistema (reservado, no usado actualmente). |

> **Nota:** `UNBLOCKED` **no** se persiste como `AccessEvent`. El desbloqueo es una acción administrativa, no un intento de acceso. El evento `BLOCKED` que lo precedió ya registra el intento fallido. El cierre del bloqueo queda registrado en la tabla `block_events`.

**Causas definidas — RFID (HU-004):**
| Causa | Descripción | Emisor |
|---|---|---|
| `INVALID_CARD` | Tarjeta leída pero no autorizada o inexistente en el backend. | Firmware |
| `TIMEOUT` | Ventana de 10 s expirada sin que el sensor detecte apertura. | Firmware |
| `MANUAL_LOCK` | El empleado re-tocó la tarjeta para bloquear la puerta antes del tiempo. | Firmware |
| `AUTO_LOCK` | Contador de 4 minutos expirado (3 min abierto + 1 min buzzer). | Firmware |

**Response 201:**
```json
{
  "data": {
    "eventId": "550e8400-e29b-41d4-a716-446655440000",
    "receivedAt": "2026-05-28T14:31:00Z"
  },
  "error": null,
  "pagination": null
}
```

**Response 400:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request body",
    "details": [
      { "field": "cause", "message": "cause is required when success is false" }
    ]
  },
  "pagination": null
}
```

---

### `POST /api/sensor/ir-event`

Recibe reportes de eventos del sensor infrarrojo (PIR) desde el firmware. El firmware solo envía eventos cuando detecta una intrusión (múltiples pulsos, puertas cerradas), por lo que el endpoint siempre registra el evento como ALARM.

**Request:**
```http
POST /api/sensor/ir-event
Content-Type: application/json

{
  "sensorId": "ir_gate",
  "pulseCount": 3
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `sensorId` | string | Sí | Identificador del sensor. Valor fijo: `"ir_gate"`. |
| `pulseCount` | integer | Sí | Número de pulsos detectados dentro de la ventana de tiempo. Debe ser >= 0. |

**Response 201:**
```json
{
  "data": {
    "eventId": 1,
    "receivedAt": "2026-06-15T14:31:00Z"
  },
  "error": null,
  "pagination": null
}
```

**Response 400 — validación fallida:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Validation failed",
    "details": [
      { "field": "sensorId", "message": "sensorId is required" }
    ]
  },
  "pagination": null
}
```

---

### `PUT /api/pin/change`

Cambia el PIN activo del portón. Valida el PIN antiguo contra el hash BCrypt almacenado antes de persistir el cambio.

**Request:**
```http
PUT /api/pin/change
Content-Type: application/json

{
  "oldPin": 1234,
  "newPin": 5678,
  "confirmPin": 5678
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `oldPin` | integer | Sí | PIN activo actual. Verificado contra el hash BCrypt almacenado. |
| `newPin` | integer | Sí | Nuevo PIN. Debe tener exactamente 4 dígitos. |
| `confirmPin` | integer | Sí | Debe ser igual a `newPin`. |

**Response 200 — Cambio exitoso:**
```json
{
  "data": {
    "updatedAt": "2026-05-28T15:00:00Z"
  },
  "error": null,
  "pagination": null
}
```

**Response 400 — Error de validación de formato:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request body",
    "details": [
      { "field": "newPin", "message": "newPin must be exactly 4 digits" }
    ]
  },
  "pagination": null
}
```

**Códigos de detalle de `VALIDATION_ERROR`:**

| Campo | Condición |
|---|---|
| `oldPin` | Campo ausente |
| `newPin` | Campo ausente o no tiene exactamente 4 dígitos |
| `confirmPin` | Campo ausente o no coincide con `newPin` |

**Response 422 — PIN antiguo incorrecto:**
```json
{
  "data": null,
  "error": {
    "code": "INVALID_OLD_PIN",
    "message": "The provided old PIN does not match the current PIN",
    "details": null
  },
  "pagination": null
}
```

---

### `GET /api/access-events`

Lista los eventos de acceso registrados. Combina ingresos exitosos e intentos fallidos, ordenados cronológicamente de forma descendente y con soporte de paginación y filtro.

**Request:**
```http
GET /api/access-events?page=0&size=10&success=false
```

| Query param | Tipo | Requerido | Default | Descripción |
|---|---|---|---|---|
| `page` | integer | No | `0` | Número de página (base 0). |
| `size` | integer | No | `10` | Cantidad de elementos por página. |
| `success` | boolean | No | — | `true` para eventos exitosos, `false` para fallidos. Si se omite, devuelve todos. |

**AccessEventDTO:**

| Campo | Tipo | Descripción |
|---|---|---|
| `eventId` | string (UUID) | Identificador único del evento. |
| `timestamp` | string (ISO 8601) | Fecha y hora del evento. |
| `method` | string | `"PIN"` o `"RFID"`. |
| `success` | boolean | `true` si el acceso fue autorizado. |
| `cause` | string \| null | Presente solo si `success: false`. |

**Valores de `cause`:**

| Valor | Descripción | Método |
|---|---|---|
| `INVALID_PIN` | PIN incorrecto. | PIN |
| `BLOCKED` | Intento rechazado con sistema bloqueado. | PIN, RFID |
| `TIMEOUT` | Ventana de tiempo expirada (30 s PIN / 10 s RFID). | PIN, RFID |
| `SYSTEM_ERROR` | Error interno del sistema. | PIN, RFID |
| `INVALID_CARD` | Tarjeta RFID no autorizada. | RFID |
| `MANUAL_LOCK` | Bloqueo manual por re-toque de tarjeta. | RFID |
| `AUTO_LOCK` | Bloqueo automático tras 4 min de puerta abierta. | RFID |

**Response 200 — Lista paginada:**
```json
{
  "data": [
    {
      "eventId": "550e8400-e29b-41d4-a716-446655440000",
      "timestamp": "2026-05-28T15:10:00Z",
      "method": "PIN",
      "success": true,
      "cause": null
    },
    {
      "eventId": "550e8400-e29b-41d4-a716-446655440001",
      "timestamp": "2026-05-28T15:08:00Z",
      "method": "PIN",
      "success": false,
      "cause": "INVALID_PIN"
    }
  ],
  "error": null,
  "pagination": {
    "page": 0,
    "size": 10,
    "totalElements": 47,
    "totalPages": 5
  }
}
```

**Estructura de `pagination`:**
| Campo | Tipo | Descripción |
|---|---|---|
| `page` | integer | Página actual (base 0). |
| `size` | integer | Tamaño de página solicitado. |
| `totalElements` | integer | Total de elementos que coinciden con el filtro. |
| `totalPages` | integer | Total de páginas disponibles. |

**Response 400 — Parámetro inválido:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid query parameter",
    "details": [
      { "field": "success", "message": "success must be true or false" }
    ]
  },
  "pagination": null
}
```

---

### `GET /api/pin/status`

Devuelve el estado de bloqueo del PIN. Consumido por el firmware para detectar si el bloqueo por fuerza bruta sigue activo o ya expiró. También usado por el frontend para mostrar el estado del candado.

> **Nota:** El firmware maneja la máquina de estados completa (LOCKED, PIN_OK, UNLOCKED, BLOCKED) localmente. Este endpoint solo refleja el estado de bloqueo persistido en el backend.
>
> **Uso por el firmware:** Al boot, el firmware consulta este endpoint para sincronizar su estado local. Si el backend responde `blocked: true`, el firmware transiciona a `BlockedState`. Si responde `blocked: false`, el firmware asume que no hay bloqueo activo y arranca en `LockedState`. Si el backend no responde (red caída), el firmware asume `blocked: false` como default seguro.

**Request:**
```http
GET /api/pin/status
```

**Response 200 — Sin bloqueo activo:**
```json
{
  "data": {
    "blocked": false,
    "remainingSeconds": 0,
    "blockedAt": null
  },
  "error": null,
  "pagination": null
}
```

**Response 200 — Bloqueo activo:**
```json
{
  "data": {
    "blocked": true,
    "remainingSeconds": 847,
    "blockedAt": "2026-05-28T14:30:00Z"
  },
  "error": null,
  "pagination": null
}
```

**Campos del payload `data`:**
| Campo | Tipo | Valores | Descripción |
|---|---|---|---|
| `blocked` | boolean | `true` \| `false` | `true` si hay un bloqueo activo por fuerza bruta o timeout. |
| `remainingSeconds` | long | ≥ 0 | Segundos restantes hasta el desbloqueo automático. `0` cuando no está bloqueado. |
| `blockedAt` | string \| null | ISO 8601 | Timestamp de inicio del bloqueo. `null` cuando no está bloqueado. |

**Mapeo de estados al indicador visual del frontend:**
| Condición | Color | Ícono |
|---|---|---|
| `blocked: false` | Gris | Puerta cerrada / desbloqueada |
| `blocked: true` | Rojo | Candado — muestra `remainingSeconds` |

---

### `POST /api/rfid/validate`

Valida un UID de tarjeta RFID contra el backend. Consumido por el firmware cada vez que el lector RC522 detecta una tarjeta (HU-004). Solo envía el campo `uid` en el request.

**Request:**
```http
POST /api/rfid/validate
Content-Type: application/json

{
  "uid": "434CD60D"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `uid` | string | Sí | UID hexadecimal de la tarjeta leída por el lector RC522. |

**Response 200 — Tarjeta autorizada:**
```json
{
  "data": {
    "authorized": true,
    "cardAlias": "Juan Pérez"
  },
  "error": null,
  "pagination": null
}
```

| Campo | Tipo | Descripción |
|---|---|---|
| `authorized` | boolean | `true` si la tarjeta está activa y autorizada. |
| `cardAlias` | string \| null | Alias del dueño (opcional, para logging). |

**Response 200 — Tarjeta no autorizada:**
```json
{
  "data": {
    "authorized": false,
    "cardAlias": null
  },
  "error": null,
  "pagination": null
}
```

**Response 400 — Body inválido:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request body",
    "details": [
      { "field": "uid", "message": "uid is required" }
    ]
  },
  "pagination": null
}
```

---

### `POST /api/pin/unblock`

Desbloquea el sistema manualmente (fuerza bruta). Registra un evento de acceso con causa `UNBLOCKED`. Consumido por el frontend.

**Response 200:**
```json
{
  "data": {
    "unblockedAt": "2026-06-15T10:30:00Z"
  },
  "error": null,
  "pagination": null
}
```

---

### `GET /api/security/config`

Devuelve la configuración actual de seguridad (máximos intentos, ventanas de tiempo, etc.).

**Response 200:**
```json
{
  "data": {
    "id": 1,
    "maxAttempts": 5,
    "windowSeconds": 45,
    "blockMinutes": 15,
    "postPinWindowSeconds": 30
  },
  "error": null,
  "pagination": null
}
```

---

### `PUT /api/security/config`

Actualiza la configuración de seguridad.

**Request:**
```http
PUT /api/security/config
Content-Type: application/json

{
  "maxAttempts": 5,
  "windowSeconds": 45,
  "blockMinutes": 15,
  "postPinWindowSeconds": 30
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `maxAttempts` | integer | Sí | Máximo de intentos fallidos antes del bloqueo (3-10). |
| `windowSeconds` | integer | Sí | Ventana de tiempo en segundos para contar intentos (10-300). |
| `blockMinutes` | integer | Sí | Duración del bloqueo en minutos (1-1440). |
| `postPinWindowSeconds` | integer | Sí | Ventana post-PIN en segundos (10-120). |

**Response 200:**
```json
{
  "data": {
    "id": 1,
    "maxAttempts": 5,
    "windowSeconds": 45,
    "blockMinutes": 15,
    "postPinWindowSeconds": 30
  },
  "error": null,
  "pagination": null
}
```

---

### `GET /api/rfid/cards`

Lista todas las tarjetas RFID registradas. Soporta paginación y orden cronológico descendente por fecha de alta.

**Request:**
```http
GET /api/rfid/cards?page=0&size=20
```

| Query param | Tipo | Requerido | Default | Descripción |
|---|---|---|---|---|
| `page` | integer | No | `0` | Número de página (base 0). |
| `size` | integer | No | `20` | Cantidad de elementos por página. |

**RfidCardDTO:**

| Campo | Tipo | Descripción |
|---|---|---|
| `uid` | string | Identificador único de la tarjeta (hardware UID). |
| `alias` | string | Nombre legible asignado al dueño de la tarjeta. |
| `active` | boolean | `true` si la tarjeta está autorizada para acceso. |
| `createdAt` | string (ISO 8601) | Fecha y hora de alta de la tarjeta. |
| `updatedAt` | string (ISO 8601) \| null | Fecha y hora de la última modificación. |

**Response 200 — Lista paginada:**
```json
{
  "data": [
    {
      "uid": "A1B2C3D4",
      "alias": "Juan Pérez",
      "active": true,
      "createdAt": "2026-06-01T10:00:00Z",
      "updatedAt": null
    },
    {
      "uid": "E5F6G7H8",
      "alias": "María López",
      "active": false,
      "createdAt": "2026-05-15T14:30:00Z",
      "updatedAt": "2026-06-14T12:00:00Z"
    }
  ],
  "error": null,
  "pagination": {
    "page": 0,
    "size": 20,
    "totalElements": 5,
    "totalPages": 1
  }
}
```

**Response 400 — Parámetro inválido:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid query parameter",
    "details": [
      { "field": "size", "message": "size must be a positive integer" }
    ]
  },
  "pagination": null
}
```

---

### `POST /api/rfid/cards`

Registra una nueva tarjeta RFID en el sistema y la autoriza para acceso.

**Request:**
```http
POST /api/rfid/cards
Content-Type: application/json

{
  "uid": "A1B2C3D4",
  "alias": "Juan Pérez"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `uid` | string | Sí | Identificador único del hardware RFID. |
| `alias` | string | Sí | Nombre descriptivo del dueño de la tarjeta. |

**Response 201 — Creada exitosamente:**
```json
{
  "data": {
    "uid": "A1B2C3D4",
    "alias": "Juan Pérez",
    "active": true,
    "createdAt": "2026-06-14T12:00:00Z",
    "updatedAt": null
  },
  "error": null,
  "pagination": null
}
```

**Response 400 — Error de validación:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request body",
    "details": [
      { "field": "uid", "message": "uid is required" }
    ]
  },
  "pagination": null
}
```

**Response 409 — UID duplicado:**
```json
{
  "data": null,
  "error": {
    "code": "DUPLICATE_UID",
    "message": "A card with this UID is already registered",
    "details": null
  },
  "pagination": null
}
```

---

### `DELETE /api/rfid/cards/{uid}`

Desautoriza (soft delete) una tarjeta RFID marcándola como inactiva. La tarjeta persiste en la base de datos pero ya no permite acceso.

**Request:**
```http
DELETE /api/rfid/cards/A1B2C3D4
```

**Response 200 — Desautorizada exitosamente:**
```json
{
  "data": {
    "message": "Tarjeta A1B2C3D4 desactivada correctamente"
  },
  "error": null,
  "pagination": null
}
```

**Response 404 — No encontrada:**
```json
{
  "data": null,
  "error": {
    "code": "NOT_FOUND",
    "message": "No card found with UID: A1B2C3D4",
    "details": null
  },
  "pagination": null
}
```

---

### `GET /api/alarms`

Lista los eventos de alarma registrados (fuerza bruta, puerta forzada, intrusión IR). Ordenados por `triggeredAt` descendente con soporte de paginación y filtro por causa.

**Request:**
```http
GET /api/alarms?page=0&size=20&cause=BRUTE_FORCE
```

| Query param | Tipo | Requerido | Default | Descripción |
|---|---|---|---|---|
| `page` | integer | No | `0` | Número de página (base 0). |
| `size` | integer | No | `20` | Cantidad de elementos por página. |
| `cause` | string | No | — | Filtro por tipo de alarma: `BRUTE_FORCE`, `DOOR_FORCED` o `IR_INTRUSION`. |

**AlarmEventDTO:**

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | integer | Identificador único del evento de alarma. |
| `cause` | string | Tipo de alarma: `BRUTE_FORCE`, `DOOR_FORCED` o `IR_INTRUSION`. |
| `active` | boolean | `true` si la alarma sigue activa. |
| `triggeredAt` | string (ISO 8601) | Fecha y hora en que se disparó la alarma. |
| `dismissedAt` | string (ISO 8601) \| null | Fecha y hora de desactivación. `null` si está activa. |
| `dismissedBy` | string \| null | Quién desactivó la alarma. `null` si está activa. |

**Response 200 — Lista paginada:**
```json
{
  "data": [
    {
      "id": 1,
      "cause": "BRUTE_FORCE",
      "active": true,
      "triggeredAt": "2026-06-15T10:30:00Z",
      "dismissedAt": null
    },
    {
      "id": 2,
      "cause": "IR_INTRUSION",
      "active": false,
      "triggeredAt": "2026-06-15T09:00:00Z",
      "dismissedAt": "2026-06-15T09:15:00Z"
    }
  ],
  "error": null,
  "pagination": {
    "page": 0,
    "size": 20,
    "totalElements": 2,
    "totalPages": 1
  }
}
```

**Response 400 — Causa inválida:**
```json
{
  "data": null,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid cause: INVALID. Allowed values: BRUTE_FORCE, DOOR_FORCED, IR_INTRUSION",
    "details": []
  },
  "pagination": null
}
```

---

### `POST /api/alarms/{id}/dismiss`

Desactiva una alarma activa, registrando quién la desactivó y cuándo.

**Request:**
```http
POST /api/alarms/1/dismiss
Content-Type: application/json

{
  "dismissedBy": "admin"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `dismissedBy` | string | No | Quién desactivó la alarma. Default: `"unknown"`. |

**Response 200:**
```json
{
  "data": {
    "id": 1,
    "cause": "IR_INTRUSION",
    "active": false,
    "triggeredAt": "2026-06-15T14:31:00Z",
    "dismissedAt": "2026-06-15T15:00:00Z",
    "dismissedBy": "admin"
  },
  "error": null,
  "pagination": null
}
```

**Response 404 — Alarma no encontrada:**
```json
{
  "data": null,
  "error": {
    "code": "NOT_FOUND",
    "message": "Alarm not found with id: 999"
  },
  "error": null,
  "pagination": null
}
```

**Response 409 — Alarma ya inactiva:**
```json
{
  "data": null,
  "error": {
    "code": "ALREADY_INACTIVE",
    "message": "Alarm is already inactive with id: 1"
  },
  "error": null,
  "pagination": null
}
```

---

### `GET /api/analytics/access-frequency`

Devuelve la frecuencia de accesos al depósito en intervalos de tiempo, con media móvil. Usado por el widget de tendencias del dashboard.

**Query params:**

| Parámetro | Tipo | Requerido | Default | Descripción |
|---|---|---|---|---|
| `window` | string | No | `1H` | Ventana de tiempo: `1H`, `6H`, `24H`, `7D` |
| `intervalMinutes` | int | No | `15` | Tamaño del intervalo en minutos: `5`, `10`, `15`, `30`, `60` |

**Response 200:**
```json
{
  "data": {
    "algorithm": "AccessFrequencyRollingAverage",
    "window": "1H",
    "intervalMinutes": 15,
    "intervals": [
      {
        "intervalStart": "2026-06-15T10:00:00Z",
        "totalCount": 5,
        "successCount": 4,
        "failureCount": 1,
        "pinCount": 3,
        "rfidCount": 2,
        "rollingAverage": 4.2,
        "successRate": 0.8
      }
    ],
    "overallAverage": 4.0,
    "overallSuccessRate": 0.9
  },
  "error": null,
  "pagination": null
}
```

---

### `GET /api/analytics/failure-anomaly`

Devuelve un score de anomalía (Z-Score) sobre la cantidad de intentos fallidos en la última ventana de tiempo.

**Query params:**

| Parámetro | Tipo | Requerido | Default | Descripción |
|---|---|---|---|---|
| `method` | string | Sí | — | Método a analizar: `PIN` o `RFID` |
| `windowMinutes` | int | No | `15` | Tamaño de la ventana en minutos: `5`, `10`, `15`, `30` |

**Response 200 — Anomalía detectada:**
```json
{
  "data": {
    "algorithm": "FailedAccessAnomalyDetector",
    "method": "PIN",
    "score": 2.8,
    "isAnomaly": true,
    "threshold": 2.5,
    "classification": "ANOMALIA",
    "currentIntervalFailures": 8,
    "historicalMean": 1.2,
    "historicalStdDev": 0.6,
    "recommendation": "Revisar intentos fallidos de PIN"
  },
  "error": null,
  "pagination": null
}
```

---

### `GET /api/analytics/pin-security`

Devuelve el estado de salud del PIN actual basado en cuánto tiempo lleva activo.

**Response 200 — PIN saludable:**
```json
{
  "data": {
    "algorithm": "PinLifespanSecurityAnalyzer",
    "currentPin": "****",
    "daysSinceChange": 10,
    "averageLifespanDays": 18,
    "totalPinChanges": 5,
    "accessCountSinceChange": 42,
    "status": "Seguro",
    "recommendation": "PIN saludable",
    "nextChangeDate": "2026-06-25T00:00:00Z"
  },
  "error": null,
  "pagination": null
}
```

---

## Notas de comportamiento

**Fuerza bruta:** Al superar el umbral (5 fallos en 45 s), el firmware detecta el bloqueo localmente vía `BruteForceGuard` y reporta `BLOCKED` via `POST /api/access-events`. El backend solo persiste el evento recibido.

**Persistencia del bloqueo:** El estado bloqueado sobrevive reinicios. El firmware debe consultar `GET /api/pin/status` durante la inicialización antes de habilitar el teclado.

**TIMEOUT vs BLOCKED:** Son condiciones distintas. `TIMEOUT` lo reporta el firmware via `POST /api/access-events` al expirar el timer — el portón/puerta se bloquea físicamente y el sistema vuelve a estar disponible para un nuevo intento. `BLOCKED` es respuesta de `POST /api/pin/validate` e inhibe cualquier intento de validación hasta reseteo manual o fin del bloqueo.

**Eventos RFID:** La máquina de estados RFID (HU-004) no emite un evento `DOOR_OPENED`. El `POST /api/access-events` con `success: true` se emite al validar la tarjeta (entrada a `RfidTimeWindowState`). La apertura física de la puerta no genera un evento adicional. Todos los eventos RFID usan `method: "RFID"`.

---

## Trazabilidad subtask → contrato

| Subtask | Componente | Impacto en contrato |
|---|---|---|
| HU-002 / ST-001 BruteForceGuard | Backend | Lógica interna; expone `BLOCKED` e `INVALID_PIN` (con `remainingAttempts`) en `POST /api/pin/validate` |
| HU-002 / ST-002 TimeWindowService | Backend | Lógica interna; sin código de resultado propio en `POST /api/pin/validate` |
| HU-002 / ST-003 Actualizar `POST /api/pin/validate` | Backend | Define el endpoint con los códigos `PIN_OK_VALID_WINDOW`, `INVALID_PIN` y `BLOCKED` |
| HU-002 / ST-005 Timer 30 s firmware | Firmware | Consume `PIN_OK_VALID_WINDOW`; reporta `TIMEOUT` via `POST /api/access-events` |
| HU-002 / ST-006 Bloqueo local de teclado | Firmware | Consume `GET /api/system/lock-status`; consume `BLOCKED` de `POST /api/pin/validate` para deshabilitar el teclado |
| HU-002 / ST-007 LED extendido con alarma | Firmware | Consume los códigos de resultado de `POST /api/pin/validate` |
| HU-004 / ST-002 Validación backend | Firmware | Consume `POST /api/rfid/validate`; reporta `INVALID_CARD` via `POST /api/access-events` |
| HU-004 / ST-003 Máquina de estados RFID | Firmware | Reporta `TIMEOUT`, `MANUAL_LOCK`, `AUTO_LOCK` via `POST /api/access-events` con method `RFID` |
| HU-005 / ST-001 `POST /api/rfid/validate` | Backend | Define el endpoint de validación en tiempo real |
| HU-005 / ST-002 CRUD tarjetas RFID | Backend | Define `GET /api/rfid/cards`, `POST /api/rfid/cards` y `DELETE /api/rfid/cards/{uid}` |
| HU-007 / ST-001 Listar alarmas | Backend | Define `GET /api/alarms` con paginación y filtro por causa |
| HU-007 / ST-002 Desactivar alarma | Backend | Define `POST /api/alarms/{id}/dismiss` para desactivar alarmas con registro de quién y cuándo |
| HU-006 / ST-003 Endpoint IR | Backend | Define `POST /api/sensor/ir-event` para recibir eventos del sensor infrarrojo |
| HU-002 / ST-006 Bloqueo local de teclado | Backend | Define `POST /api/pin/unblock` para desbloqueo manual |
| HU-002 / ST-004 Configuración seguridad | Backend | Define `GET /api/security/config` y `PUT /api/security/config` |
| HU-008 / ST-004 Analytics Controller | Backend | Define `GET /api/analytics/access-frequency`, `GET /api/analytics/failure-anomaly`, `GET /api/analytics/pin-security` |

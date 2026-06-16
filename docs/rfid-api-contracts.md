# Contratos RFID No Documentados en `api-spec.md` (Rama test-integration)

**Proyecto:** DemandaDeNintendo — Ingeniería de Software · FCEFyN · UNC  
**Fecha:** 2026-06-15  
**Versión:** 1.0  
**Alcance:** HU-004 — Funcionamiento del RFID en el ESP32 + HU-005 — Gestión de Tarjetas RFID

---

## ⚠️ Contexto

La documentación de API en la rama `test-integration` (`docs/api-spec.md`) cubre los endpoints de PIN (`/api/pin/*`) y los endpoints CRUD de tarjetas RFID (`/api/rfid/cards`).

**Sin embargo, NO documenta:**
1. El endpoint `POST /api/rfid/validate` que el firmware usa para validar cada lectura de tarjeta en tiempo real.
2. Las causas específicas de RFID para el endpoint `POST /api/access-events`.

Este documento completa esa información siguiendo el formato y el envelope unificado de `api-spec.md`.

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
    { "field": "uid", "message": "uid is required" }
  ]
}
```

---

## Endpoints

### `POST /api/rfid/validate`

Valida un UID de tarjeta RFID contra el backend. Consumido por el firmware cada vez que el lector RC522 detecta una tarjeta.

**Request:**
```http
POST /api/rfid/validate
Content-Type: application/json

{
  "uid": "434CD60D",
  "readerId": "counter-1"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `uid` | string | Sí | UID hexadecimal de la tarjeta leída por el lector RC522. |
| `readerId` | string | Sí | Identificador del lector. Ejemplo: `"counter-1"`. |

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

**Códigos de resultado:**
| `authorized` | Condición | LED en firmware |
|---|---|---|
| `true` | Tarjeta autorizada — ventana de 10 s iniciada | Verde fijo |
| `false` | Tarjeta no autorizada o inexistente | Sin cambio |

---

### `POST /api/access-events` — Causas RFID

El endpoint `POST /api/access-events` ya está documentado en `api-spec.md`. Las causas específicas para el método `"RFID"` se definen a continuación.

**Causas definidas en HU-004:**

| Causa | Descripción | Emisor | Estado destino |
|---|---|---|---|
| `INVALID_CARD` | Tarjeta leída pero no autorizada o inexistente en el backend. | Firmware (ST-001 / ST-002) | `RfidIdleState` |
| `TIMEOUT` | Ventana de 10 segundos expiró sin que el sensor magnético detecte apertura. | Firmware (ST-003) | `RfidLockedState` |
| `MANUAL_LOCK` | El empleado re-tocó la tarjeta durante `OPEN_PHASE_1` o `OPEN_PHASE_2` para bloquear la puerta antes del tiempo. | Firmware (ST-003 / AC-06) | `RfidLockedState` |
| `AUTO_LOCK` | Contador de 4 minutos expiró (3 min abierto + 1 min buzzer). | Firmware (ST-003 / ST-004) | `RfidLockedState` |

**Mapeo de eventos a estados RFID:**

| Estado RFID | Evento `POST /api/access-events` | `success` | `cause` |
|---|---|---|---|
| `RfidIdleState` → `RfidTimeWindowState` | Tarjeta válida, ventana abierta | `true` | `null` |
| `RfidIdleState` (rechaza) | Tarjeta inválida | `false` | `INVALID_CARD` |
| `RfidTimeWindowState` → `RfidLockedState` | Ventana de 10s expiró sin apertura | `false` | `TIMEOUT` |
| `RfidOpenPhase1State` → `RfidLockedState` | Re-toco tarjeta (bloqueo manual) | `false` | `MANUAL_LOCK` |
| `RfidOpenPhase2State` → `RfidLockedState` | Re-toco tarjeta (bloqueo manual) | `false` | `MANUAL_LOCK` |
| `RfidOpenPhase2State` → `RfidLockedState` | 4 minutos expiraron (auto-lock) | `false` | `AUTO_LOCK` |

**Response 201:**
```json
{
  "data": {
    "eventId": "550e8400-e29b-41d4-a716-446655440005",
    "receivedAt": "2026-06-15T10:30:00Z"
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

### Notas importantes
- **No hay evento `DOOR_OPENED`:** El `POST /api/access-events` con `success: true` ya se emite al entrar en `RfidTimeWindowState` (tarjeta válida). La apertura física de la puerta no genera un evento adicional; el sistema considera que el acceso fue autorizado desde el momento de la validación.
- **El campo `method` es `"RFID"`** en todos los eventos de esta máquina de estados.
- **El campo `cause` es obligatorio** cuando `success: false`.

---

## Campos de `AccessEventDTO` para RFID

Al consultar `GET /api/access-events`, los eventos RFID se representan con el mismo DTO que los eventos PIN:

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440005",
  "timestamp": "2026-06-15T10:30:00Z",
  "method": "RFID",
  "success": false,
  "cause": "TIMEOUT"
}
```

| Campo | Valor para RFID |
|---|---|
| `method` | `"RFID"` |
| `success` | `true` o `false` según el caso |
| `cause` | `null` si `success: true`; `"INVALID_CARD"`, `"TIMEOUT"`, `"MANUAL_LOCK"` o `"AUTO_LOCK"` si `success: false` |

---

## Trazabilidad subtask → contrato RFID

| Subtask | Componente | Impacto en contrato |
|---|---|---|
| HU-004 / ST-001 Driver RC522 | Firmware | Lee UID; no impacto directo en contrato |
| HU-004 / ST-002 Validación backend | Firmware | Consume `POST /api/rfid/validate`; reporta `INVALID_CARD` via `POST /api/access-events` |
| HU-004 / ST-003 Máquina de estados | Firmware | Reporta `TIMEOUT`, `MANUAL_LOCK`, `AUTO_LOCK` via `POST /api/access-events` |
| HU-004 / ST-004 Control buzzer | Firmware | Sin impacto en contrato |
| HU-005 / ST-001 `POST /api/rfid/validate` | Backend | Define el endpoint de validación en tiempo real |
| HU-005 / ST-002 CRUD tarjetas | Backend | Define `GET /api/rfid/cards`, `POST /api/rfid/cards`, `DELETE /api/rfid/cards/{uid}` (ya documentado en `api-spec.md`) |

---

## Estados y timing de la máquina RFID

| Estado | Duración | LED | Buzzer | Transición |
|---|---|---|---|---|
| `RfidIdleState` | Infinito | Rojo | OFF | Tarjeta válida → `RfidTimeWindowState` |
| `RfidTimeWindowState` | 10 segundos | Verde | OFF | Sensor abre → `RfidOpenPhase1State`; Timeout → `RfidLockedState` |
| `RfidOpenPhase1State` | 3 minutos | Verde | OFF | 3min pasan → `RfidOpenPhase2State`; Re-toco → `RfidLockedState` |
| `RfidOpenPhase2State` | 1 minuto | Verde | ON (tone 2000Hz) | 1min pasa → `RfidLockedState`; Re-toco → `RfidLockedState` |
| `RfidLockedState` | Infinito | Rojo | OFF | Tarjeta válida → `RfidTimeWindowState` |

---

## Historial de cambios

| Versión | Fecha | Descripción |
|---|---|---|
| 1.0 | 2026-06-15 | Documento inicial con `POST /api/rfid/validate` y causas RFID para `POST /api/access-events` |

---

<div align="center">
  <strong>DemandaDeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

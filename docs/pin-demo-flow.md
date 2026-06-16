# Flujo de Demo — Puerta PIN (Portón principal)

**Proyecto:** DemandaDeNintendo — Ingeniería de Software · FCEFyN · UNC
**Fecha:** 2026-06-16
**Rama:** `test-integration`

---

## Preparación previa

1. Levantar backend: `cd backend && ./gradlew bootRun`
2. Flashear firmware: `cd firmware/esp32 && pio run -t upload -e estefy`
3. Abrir monitor serial: `pio device monitor`
4. PIN por defecto: `1234`
5. Frontend corriendo en `localhost:3000`

---

## 🔵 Bloque 1 — Acceso normal (happy path)

| Paso | Acción | Serial esperado | Hardware |
|------|--------|----------------|-----------|
| 1 | Sistema inicia | `[PIN] LOCKED. Enter PIN.` | LED rojo fijo |
| 2 | Ingresar `1234#` | `[PIN] ✅ PIN OK` → `PIN_OK. 30s to open the door.` | LED verde fijo |
| 3 | Abrir la puerta antes del timeout | `Door opened within window → UNLOCKED` | LED verde |
| 4 | Cerrar la puerta | `Door closed → LOCKED` | LED rojo fijo |

> **Timeout PIN_OK:** Si no abrís la puerta en 30s (configurable desde backend), vuelve a LOCKED automáticamente.

---

## 🔴 Bloque 2 — PIN incorrecto + bloqueo por fuerza bruta

| Paso | Acción | Serial esperado | Hardware |
|------|--------|----------------|-----------|
| 5 | Ingresar PIN incorrecto `1111#` | `[PIN] ❌ PIN INCORRECT` | LED parpadea rojo (failure) |
| 6 | Repetir paso 5 hasta llegar al límite (5 intentos) | `Attempts remaining: 4… 3… 2… 1…` | — |
| 7 | Último intento fallido | `⛔ BLOCKED. Too many failures.` → `⚠ ALARM ACTIVE. Unblock from frontend.` | LED rojo titila |
| 8 | **Intentar ingresar `1234#` estando bloqueado** | `❌ PIN is blocked. Unblock from frontend.` | LED rojo titila (rechazo) |
| 9 | Ir al Dashboard → **click [Desbloquear]** en PinSecurityCard | Backend: cierra bloqueo + dismiss alarma | — |
| 10 | Esperar ≤ 5 segundos | `[PIN] Unblocked from frontend. Resuming normal operation.` → `LOCKED.` | LED vuelve a rojo fijo |

> **AC-02:** "cualquier intento (incluso el correcto) es rechazado". El PIN correcto NO desbloquea ni limpia la alarma. Solo admin desde frontend o auto-timeout de 15 minutos.

### 🟡 Bloque 2B — Auto-unblock por timeout (alternativo)

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 11 | Esperar 15 minutos sin intervención | `Auto-unblocked after block period. Back to LOCKED.` |

---

## 🟡 Bloque 3 — Puerta forzada desde LOCKED

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 9 | Estar en LOCKED (LED rojo) | `[PIN] LOCKED. Enter PIN.` |
| 10 | **Abrir la puerta sin ingresar PIN** | `[PIN] ⚠ Forced door detected! ALARM.` |
| 11 | LED titila (alarma) | 🚨 |
| 12 | Ingresar `1234#` | `✅ Correct PIN. Alarm cleared. Access NOT granted.` → `LOCKED.` |
| 13 | Ingresar `1234#` de nuevo | `✅ PIN OK` → `PIN_OK. 30s to open the door.` |

> **Simétrico con RFID:** Primer PIN limpia alarma sin acceso, segundo PIN concede acceso. Mismo comportamiento de dos pasos que RFID.

---

## 🟣 Bloque 4 — Puerta forzada desde BLOCKED

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 13 | Provocar bloqueo (5 intentos fallidos) | `⛔ BLOCKED.` |
| 14 | **Abrir la puerta mientras está bloqueado** | `[PIN] ⚠ Door was open while blocking! ALARM.` |
| 15 | La alarma se dispara, el bloqueo sigue su curso | 🚨 LED titila |

> **Nota:** El backend recibe el evento `DOOR_FORCED` tanto en LOCKED como en BLOCKED.

---

## 🔵 Bloque 5 — PIN no puede desactivar alarma RFID

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 16 | Forzar puerta RFID → alarma activa | `[RFID] ⚠ Forced door detected! ALARM.` |
| 17 | Ir al teclado PIN e ingresar `1234#` | `[ALARM] ❌ This alarm requires an RFID card` |
| 18 | LED PIN parpadea rojo (rechazo) | ❌ |
| 19 | Pasar tarjeta RFID válida (1ᵉʳ tap) | `✅ Alarm cleared via card. Access NOT granted.` |

> **Simetría:** Así como PIN rechaza alarmas RFID, RFID ahora también rechaza alarmas PIN (GAP 1 fix).

---

## 🟠 Bloque 6 — RFID rechazado durante alarma PIN

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 20 | Forzar puerta PIN → alarma activa | `[PIN] ⚠ Forced door detected! ALARM.` |
| 21 | Pasar tarjeta RFID válida | `[RFID] ❌ Alarm requires PIN to deactivate. Access denied.` |
| 22 | Ingresar `1234#` en el teclado PIN | `✅ Correct PIN. Alarm cleared. Access NOT granted.` → vuelve a LOCKED |
| 23 | Ingresar `1234#` de nuevo | `✅ PIN OK` → acceso |

---

## 🔵 Bloque 7 — Dismiss de alarma PIN desde el frontend

| Paso | Acción | Resultado |
|------|--------|-----------|
| 23 | Forzar puerta PIN → alarma activa | 🚨 LED titila |
| 24 | Ir al **dashboard → pestaña Alarmas → click "Resolver"** | Alarma marcada inactiva en BD |
| 25 | Esperar ≤ 3 segundos | ✅ LED se apaga solo |
| 26 | Serial confirma | `[ALARM] Alarm dismissed from frontend. Clearing locally.` |

> **Mismo mecanismo que RFID:** Polling cada 3s a `GET /api/alarms/active`.

---

## 🧪 Bloque 8 — Timeout PIN_OK (no abre la puerta)

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 27 | Ingresar `1234#` | `PIN_OK. 30s to open the door.` |
| 28 | **No abrir la puerta** | ⏰ `Window expired. Back to LOCKED.` |

---

## 🧪 Bloque 9 — Puerta ya abierta al entrar a LOCKED

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 29 | Dejar la puerta abierta después de un ciclo | — |
| 30 | Cerrar → el sistema va a LOCKED con puerta abierta | `[PIN] ⚠ Door was open on entry! ALARM.` |

> **Caso borde:** Si alguien dejó la puerta abierta y el sistema vuelve a LOCKED, salta alarma inmediatamente. El backend registra `DOOR_FORCED`.

---

## 📋 Checklist rápido para la demo

- [ ] Bloque 1: Happy path (PIN → abrir → cerrar → LOCKED)
- [ ] Bloque 2: PIN incorrecto → brute force → BLOCKED + ALARM → PIN correcto rechazado → admin desbloquea
- [ ] Bloque 3: Forzar puerta desde LOCKED → alarma → PIN limpia + accede
- [ ] Bloque 4: Forzar puerta desde BLOCKED → alarma
- [ ] Bloque 5: PIN rechazado en alarma RFID (guarda simétrica)
- [ ] Bloque 6: RFID rechazado en alarma PIN (guarda simétrica)
- [ ] Bloque 7: Dismiss desde frontend → LED se apaga en ≤ 3s
- [ ] Bloque 8: Timeout PIN_OK sin abrir puerta
- [ ] Bloque 9: Puerta abierta al entrar a LOCKED → alarma inmediata

---

## 🧠 Decisiones de diseño visibles en la demo

| Decisión | Dónde se ve |
|----------|-------------|
| **State Machine** (PinDoorController + 5 estados) | Transiciones: LOCKED → PIN_OK → UNLOCKED → LOCKED, + ALARM + BLOCKED |
| **BruteForceGuard** con parámetros del backend | 5 intentos / 45s ventana / 15min bloqueo |
| **AlarmManager compartido** entre PIN y RFID | PIN no desactiva alarma RFID (Bloque 5), RFID no desactiva alarma PIN (Bloque 6) |
| **Polling de sincronización** firmware↔backend | Dismiss desde frontend apaga LED en ≤ 3s (Bloque 7) |
| **Alarma contextual** | Serial muestra "Enter PIN" vs "Tap RFID card" según source |
| **postAccessEvent** en todos los triggers | DOOR_FORCED se postea en enter() y handle() de LockedState y BlockedState |

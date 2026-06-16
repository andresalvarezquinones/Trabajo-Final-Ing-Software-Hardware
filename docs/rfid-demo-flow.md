# Flujo de Demo — Puerta RFID (Contra-puerta / Mostrador)

**Proyecto:** DemandaDeNintendo — Ingeniería de Software · FCEFyN · UNC
**Fecha:** 2026-06-16
**Rama:** `test-integration`

---

## Preparación previa

1. Levantar backend: `cd backend && ./gradlew bootRun`
2. Flashear firmware: `cd firmware/esp32 && pio run -t upload -e estefy`
3. Abrir monitor serial: `pio device monitor`
4. Tener la tarjeta RFID registrada (`C3A11611` en seed data)
5. Frontend corriendo en `localhost:3000`

---

## 🔵 Bloque 1 — Acceso normal (happy path)

| Paso | Acción | Qué se ve en serial | Qué se ve en hardware |
|------|--------|--------------------|------------------------|
| 1 | Sistema inicia | `[RFID] IDLE. Waiting for card...` | LED rojo fijo |
| 2 | Pasar tarjeta **válida** | `[RFID] ✅ Authorised` → `TIME_WINDOW. 10s` | LED verde fijo |
| 3 | Abrir la puerta antes de 10s | `Door opened within window` → `OPEN_PHASE_1` | LED verde, sin buzzer |
| 4 | Esperar 3 minutos | — | LED verde |
| 5 | Cerrar la puerta después de 3min | `OPEN_PHASE_2. Buzzer ON` | 🔔 Buzzer 1 min |
| 6 | Pasar misma tarjeta (cierre manual) | `Card re-tapped → manual lock → LOCKED` | LED rojo, buzzer OFF |

---

## 🔴 Bloque 2 — Puerta forzada desde IDLE

> **Objetivo:** demostrar que la alarma salta aunque nadie haya pasado tarjeta todavía.

| Paso | Acción | Serial esperado | Hardware |
|------|--------|----------------|-----------|
| 7 | **Abrir la puerta sin tarjeta** | `[RFID] ⚠ Forced door detected! ALARM.` | 🚨 LED titila |
| 8 | **Intentar ingresar PIN `1234#`** | `❌ This alarm requires an RFID card` | LED parpadea rojo (rechazo) |
| 9 | Pasar tarjeta válida (1ᵉʳ tap) | `✅ Alarm cleared via card. Access NOT granted.` | LED se apaga |
| 10 | Pasar tarjeta válida (2ᵈᵒ tap) | `✅ Authorised → TIME_WINDOW` | LED verde, acceso normal |

---

## 🟡 Bloque 3 — Puerta forzada desde LOCKED

> **Objetivo:** mismo escenario pero después de un ciclo completo (locked).

| Paso | Acción | Serial esperado |
|------|--------|----------------|
| 11 | Cerrar puerta → manual lock | `[RFID] LOCKED.` |
| 12 | **Abrir puerta forzadamente** | `[RFID] ⚠ Forced door detected! ALARM.` |
| 13 | Pasar tarjeta (1ᵉʳ tap) | `✅ Alarm cleared via card. Access NOT granted.` |
| 14 | Pasar tarjeta (2ᵈᵒ tap) | `✅ Authorised → TIME_WINDOW` |

---

## 🔵 Bloque 4 — Dismiss de alarma desde el frontend

> **Objetivo:** mostrar que el firmware se sincroniza con el backend cuando se resuelve la alarma desde la UI.

| Paso | Acción | Resultado |
|------|--------|-----------|
| 15 | Forzar puerta → alarma activa | 🚨 LED titila |
| 16 | Ir al **dashboard → pestaña Alarmas → click "Resolver"** | Alarma marcada inactiva en BD |
| 17 | Esperar ≤ 3 segundos | ✅ LED se apaga solo |
| 18 | Serial confirma | `[ALARM] Alarm dismissed from frontend. Clearing locally.` |

> **Explicación:** El firmware hace polling cada 3s a `GET /api/alarms/active`. Cuando el backend responde `active: false`, limpia el `AlarmManager` local y sale de `AlarmState`.

---

## 🟣 Bloque 5 — Tarjeta inválida

| Paso | Acción | Serial |
|------|--------|--------|
| 19 | Pasar tarjeta **no registrada** | `[RFID] ❌ Denied` |

> LED permanece rojo, no hay transición de estado.

---

## 🧪 Bloque 6 — Auto-lock por timeout

| Paso | Acción | Serial |
|------|--------|--------|
| 20 | Pasar tarjeta válida | `TIME_WINDOW. 10s` |
| 21 | **No abrir la puerta** | ⏰ `Window expired (10s) → LOCKED` |

---

## 📋 Checklist rápido para la demo

- [ ] Bloque 1: Happy path completo (validar → abrir → buzzer → manual lock)
- [ ] Bloque 2: Forzar desde IDLE → PIN rechazado → RFID limpia (sin acceso) → RFID accede
- [ ] Bloque 3: Forzar desde LOCKED → RFID limpia → RFID accede
- [ ] Bloque 4: Dismiss desde frontend → LED se apaga en ≤ 3s
- [ ] Bloque 5: Tarjeta inválida → denegada
- [ ] Bloque 6: Timeout sin abrir → vuelve a LOCKED

---

## 🧠 Decisiones de diseño visibles en la demo

| Decisión | Dónde se ve |
|----------|-------------|
| **State Machine** (RfidDoorController + 5 estados) | Transiciones: IDLE → TIME_WINDOW → OPEN_PHASE_1 → OPEN_PHASE_2 → LOCKED |
| **AlarmManager compartido** entre PIN y RFID | PIN no puede desactivar alarma RFID (Bloque 2, paso 8) |
| **Polling de sincronización** firmware↔backend | Dismiss desde frontend apaga LED en ≤ 3s (Bloque 4) |
| **Safe-fail** en validación RFID | Si backend no responde, `validateRfid()` retorna `false` (denegado) |
| **Alarma contextual** | Serial muestra "Tap RFID card" vs "Enter PIN" según source |

# Épicas e Historias de Usuario

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC  
**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-06-01  
**Versión:** 1.2

---

## Épicas

| Épica | Color | Descripción | Historias |
|---|---|---|---|
| **Control de Acceso — Ingreso** | 🔷 | Métodos de autenticación para ingresar al depósito (PIN y RFID) | HU-001, HU-002, HU-003, HU-004, HU-005 |
| **Seguridad** | 🔶 | Sensores perimetrales, detección de intrusiones y sistema de alarmas | HU-006, HU-007 |
| **Interfaz de Operador** | 🟢 | Dashboard con plano esquemático en vivo, historiales y gestión del sistema | HU-003, HU-005, HU-007, HU-008 |
| **Analítica y Algoritmos** | 🟣 | Algoritmos de análisis sobre datos persistidos para métricas y alertas inteligentes | HU-008 |

> **Nota sobre numeración:** Cada historia reinicia su numeración de sub-tareas desde ST-001. Para dependencias entre historias se usa la notación `HU-NNN / ST-NNN`.

---

## HU-001: Validación Básica de PIN en el Portón

**ID:** HU-001  
**Épica:** Control de Acceso — Ingreso  
**RF base:** RF-01.1, RF-01.2, RF-01.6, RF-08.1, RF-08.2  
**Story Points:** 28  
**Depende de:** Ninguna (historia inicial)

### Descripción

Como **operador del depósito**, quiero **ingresar un PIN de 4 dígitos en el teclado matricial del portón de carga/descarga** para **acceder al depósito cuando estoy autorizado**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El teclado matricial captura 4 dígitos con confirmación (#) y borrado (*), los valida localmente contra el PIN almacenado en el ESP32 | RF-01.1 |
| AC-02 | Si el PIN es correcto, el LED pasa a **verde fijo** | RF-01.1 |
| AC-03 | Si el PIN es incorrecto, el LED titila en **rojo 3 segundos** y el portón permanece cerrado | RF-01.1 |
| AC-04 | El sensor magnético del portón reporta si está **abierto** o **cerrado** en cada ciclo de lectura | RF-01.2 |
| AC-05 | Una vez abierto el portón, el sistema permanece desbloqueado hasta que el sensor detecte el cierre | RF-01.6 |
| AC-06 | Todo intento de ingreso (exitoso o fallido) se persiste en PostgreSQL con timestamp | RF-08.1, RF-08.2 |

### Sub-tareas

#### 🔙 Backend (6)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Entity `PinCredential` | — | 3 | Crear entidad JPA con campos: pin (texto plano), activo, fechaCreacion, ultimaModificacion |
| ST-002 | Repository `PinCredentialRepository` | ST-001 | 2 | Spring Data JPA con findByActivo, save, delete |
| ST-003 | `PinService` | ST-001, ST-002 | 3 | Obtener el PIN activo actual. **No valida** — el firmware ya validó localmente. Solo persiste eventos de acceso. |
| ST-004 | Endpoint `POST /api/access-events` | ST-003, ST-005 | 3 | Recibe reporte de evento de acceso desde el firmware (método, éxito/fallo, causa), lo persiste en AccessEvent, devuelve confirmación |
| ST-005 | Entity + Repo `AccessEvent` | — | 3 | Persistir eventos de acceso con timestamp, método (PIN/RFID), éxito/fallo, causa |
| ST-006 | Endpoint `GET /api/pin/current` | ST-003 | 2 | Devuelve el PIN activo en texto plano para que el firmware lo almacene localmente vía polling |

#### 📟 Firmware (5)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-006 | Driver teclado matricial 4×3 | — | 3 | Lectura de 4 dígitos individuales + tecla de confirmación (#) + tecla de borrado (*) |
| ST-007 | Validación local de PIN + reporte de eventos | ST-006, ST-008 | 3 | Validar PIN ingresado contra PIN almacenado localmente en Preferences (NVS) — comparación directa en texto plano. Si coincide: LED verde. Si no: LED rojo 3s. Reportar evento via `POST /api/access-events`. Cola de reintentos si falla conexión |
| ST-008 | Almacenamiento de PIN en Preferences + polling | ST-006, HU-001 / ST-006 | 2 | Al iniciar, obtener PIN actual via `GET /api/pin/current` y guardarlo en memoria no volátil (Preferences). Hacer polling cada 10s para detectar cambios y actualizar copia local |
| ST-009 | Control LED RGB básico | ST-007 | 2 | Encender verde (PIN OK) / rojo 3s (PIN fallido). El canal azul no se utiliza. |
| ST-010 | Lectura sensor magnético | — | 2 | Leer estado del sensor del portón: HIGH = cerrado, LOW = abierto |
| ST-011 | ~~Actuador servo/rele portón~~ | — | — | **Eliminado** — no se implementa actuador físico |

> **Nota:** La ventana de 30s post-PIN correcto se implementa en HU-002 (ST-010).

---

## HU-002: Bloqueo por Fuerza Bruta y Ventana de Tiempo

**ID:** HU-002  
**Épica:** Control de Acceso — Ingreso  
**RF base:** RF-01.3, RF-01.4, RF-01.5, RF-05.1  
**Story Points:** 22  
**Depende de:** HU-001

### Descripción

Como **operador del depósito**, quiero **que el sistema se proteja contra intentos repetidos de PIN y tenga una ventana de tiempo limitada tras un PIN correcto** para **evitar accesos no autorizados por fuerza bruta y garantizar que solo personal autorizado ingrese dentro del plazo establecido**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | Si ocurren **≥5 intentos fallidos en una ventana de 45s**, el PIN se bloquea automáticamente | RF-01.3 |
| AC-02 | Mientras el PIN esté bloqueado, cualquier intento (incluso el correcto) es rechazado. El firmware rechaza localmente sin consultar al backend. LED rojo fijo y teclado ignora inputs | RF-01.3 |
| AC-03 | Al dispararse el bloqueo por fuerza bruta, el firmware reporta `POST /api/access-events { cause: "BLOCKED" }` | RF-05.1 |
| AC-04 | Tras ingresar el PIN correcto, se abre una **ventana de 30 segundos** para abrir el portón. LED verde fijo | RF-01.4 |
| AC-05 | Si la ventana de 30s expira sin que el sensor detecte apertura, el firmware re-bloquea automáticamente y reporta `POST /api/access-events { cause: "TIMEOUT" }` | RF-01.5 |
| AC-06 | El bloqueo por fuerza bruta dura **15 minutos**. Pasado ese tiempo, desbloquea automáticamente y vuelve a estado `LOCKED` | RF-01.3 |
| AC-07 | El administrador puede **desbloquear desde el frontend** en cualquier momento via `POST /api/pin/unblock` | — |
| AC-08 | Mientras el firmware está bloqueado, hace polling a `GET /api/pin/status` cada 5s para detectar desbloqueo manual o fin de 15 min | — |
| AC-09 | El LED del panel refleja: **rojo fijo** (bloqueado), **verde fijo** (ventana abierta), **rojo titilante 1Hz** (alarma fuerza bruta) | — |
| AC-10 | El frontend puede visualizar y modificar los parámetros de seguridad (`maxAttempts`, `windowSeconds`, `blockMinutes`, `postPinWindowSeconds`) | — |

### Sub-tareas

#### 🔙 Backend (4)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Entity `BlockEvent` + Repository | — | 3 | Crear la tabla y entidad JPA para persistir bloqueos (cuándo arrancó, cuánto dura, si sigue activo, qué lo causó). Repositorio para consultar y guardar. |
| ST-002 | `BlockService` | ST-001 | 3 | Lógica de crear un bloqueo, cerrarlo (manual o por tiempo), y consultar si hay uno activo con el tiempo restante. |
| ST-003 | `GET /api/pin/status` + `POST /api/pin/unblock` | ST-002 | 3 | Endpoint para que el firmware consulte si está bloqueado y cuánto falta. Endpoint para que el admin desbloquee desde el frontend. |
| ST-004 | `GET /api/security/config` + `PUT /api/security/config` | — | 3 | Endpoints para leer y modificar los parámetros de seguridad (intentos máximos, ventana de tiempo, duración de bloqueo, etc.). Datos insertados por Liquibase con defaults. |

#### 📟 Firmware (4)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-005 | Config bootstrap + polling status | `HU-001 / ST-006` | 3 | Al iniciar el ESP32, pedir la configuración al backend (`GET /api/security/config`) y guardarla. Mientras esté bloqueado, preguntar cada 5s si ya fue desbloqueado (`GET /api/pin/status`). Si no hay red, usar valores por defecto. |
| ST-006 | Enforcement fuerza bruta (local) | `HU-001 / ST-007` | 3 | Llevar la cuenta de fallos consecutivos con una ventana de 45s. Si llega a 5, bloquear el teclado, poner LED rojo fijo, avisar al backend y arrancar el timer de 15 min. |
| ST-007 | Ventana post-PIN (30s) | `HU-001 / ST-007`, `HU-001 / ST-010` | 3 | Cuando el PIN es correcto, dar 30s para que abran el portón. Si el sensor magnético detecta apertura, queda desbloqueado hasta cerrar. Si pasa el tiempo, re-bloquear y avisar al backend. |
| ST-008 | Extensión LED para HU-002 | ST-006, ST-007 | 1 | Sumar los estados de LED que no estaban en HU-001: rojo fijo (bloqueado), verde fijo (ventana abierta), rojo titilante (alarma fuerza bruta). |

---

> **Nota sobre flujo:** El enforcement es 100% local en el firmware. El backend solo persiste eventos (`BlockEvent` para trazabilidad, `AccessEvent` desde HU-001). El firmware reporta bloqueos/desbloqueos vía `POST /api/access-events` con las causas `BLOCKED`, `TIMEOUT`, `UNBLOCKED`.

---

## HU-003: Gestión de PIN, Configuración y Visualización en Dashboard

**ID:** HU-003  
**Épica:** Control de Acceso — Ingreso · Interfaz de Operador  
**RF base:** RF-01.7, RF-06.1, RF-07.2, RF-07.3, NF-09  
**Story Points:** 19  
**Depende de:** HU-001, HU-002

### Descripción

Como **administrador del depósito**, quiero **poder cambiar el PIN del portón, consultar el historial de accesos, desbloquear el sistema manualmente y ver el estado del portón desde el dashboard** para **gestionar la seguridad del sistema sin intervención técnica**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El administrador puede cambiar el PIN desde el frontend indicando: PIN antiguo + PIN nuevo + confirmación | RF-01.7 |
| AC-02 | El backend valida que el PIN nuevo cumpla con el formato (4 dígitos numéricos) y que el PIN antiguo sea correcto antes de persistir | RF-01.7 |
| AC-03 | El frontend muestra el estado del portón en tiempo real reflejando los estados del sistema: bloqueado por fuerza bruta, esperando PIN, ventana post-PIN abierta, portón abierto. Incluye tiempo restante cuando esté bloqueado | RF-06.1 |
| AC-04 | El dashboard lista los **últimos ingresos exitosos** con timestamp y método (PIN/RFID) | RF-07.2 |
| AC-05 | El dashboard lista los **últimos intentos fallidos** con timestamp, método y causa (PIN inválido / bloqueado / timeout) | RF-07.3 |
| AC-06 | El dashboard se actualiza automáticamente cada N segundos mediante polling, sin necesidad de refresh manual del navegador | NF-09 |
| AC-07 | El administrador puede **desbloquear el PIN manualmente** desde el frontend con un botón, con confirmación antes de enviar | — |

### Sub-tareas

#### 🔙 Backend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Endpoint `PUT /api/pin/change` | `HU-001 / ST-003` | 3 | Recibe PIN antiguo + nuevo del frontend, valida que el antiguo coincida, actualiza el PIN activo, persiste el cambio con timestamp, confirma la operación |
| ST-002 | Endpoint `GET /api/access-events` | `HU-001 / ST-005` | 3 | Devuelve eventos de acceso con paginación, filtro por tipo (éxito/fallo) y orden cronológico descendente. Sirve al frontend para mostrar el historial |

> Los endpoints `GET /api/pin/status` y `POST /api/pin/unblock` son creados por HU-002. HU-003 los consume desde el frontend.

#### 🖥️ Frontend (5)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-003 | Formulario de cambio de PIN | ST-001 | 3 | Pantalla con campos para PIN antiguo, PIN nuevo y confirmación. Valida formato localmente (4 dígitos numéricos) y envía al backend. Muestra mensaje de éxito o error |
| ST-004 | Panel de estado del portón | `HU-002 / ST-003` | 2 | Componente que muestra el estado actual del sistema consultando `GET /api/pin/status`. Refleja si está bloqueado, el tiempo restante, y los distintos estados del portón |
| ST-005 | Tabla de historial de accesos | ST-002 | 3 | Lista eventos de acceso con paginación. Muestra timestamp, método, si fue éxito o fallo, y la causa en caso de fallo. Distingue visualmente ingresos exitosos de intentos fallidos |
| ST-006 | Botón de desbloqueo manual | `HU-002 / ST-003` | 2 | Botón visible solo cuando el portón está bloqueado. Pide confirmación y envía `POST /api/pin/unblock`. Muestra resultado de la operación |
| ST-007 | Polling del dashboard | ST-003, ST-004, ST-005, ST-006 | 3 | Mecanismo que consulta periódicamente los endpoints necesarios y actualiza todos los componentes del dashboard sin recargar la página |

---

## HU-004: Funcionamiento del RFID en el ESP32 (Puerta del mostrador)

**ID:** HU-004  
**Épica:** Control de Acceso — Ingreso  
**RF base:** RF-02.1, RF-02.2, RF-02.3, RF-02.4, RF-02.5, RF-02.6, RF-02.7, RF-02.8  
**Story Points:** 14  
**Depende de:** HU-001

### Descripción

Como **empleado del depósito**, quiero **pasar mi tarjeta RFID por el lector de la puerta del mostrador** para **acceder al depósito cuando estoy autorizado, y que la puerta se cierre sola después de un tiempo**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El lector RFID escanea la tarjeta y envía el UID al backend para validar si está autorizada | RF-02.1 |
| AC-02 | Si la tarjeta es válida, el LED pasa a **verde** y se abre una ventana de **10 segundos** para abrir la puerta | RF-02.2, RF-02.3 |
| AC-03 | Si la ventana de 10s expira sin abrir la puerta, el LED vuelve a **rojo** y se bloquea | RF-02.4 |
| AC-04 | Si la puerta se abre dentro de la ventana, arranca un **contador de 3 minutos** y suena un **zumbido** en el último minuto | RF-02.5, RF-02.6 |
| AC-05 | Al terminar el zumbido, la puerta se **bloquea automáticamente** y el LED vuelve a rojo | RF-02.7 |
| AC-06 | Si el empleado sale antes y pasa la tarjeta de nuevo, la puerta se bloquea **de inmediato** | RF-02.8 |

### Sub-tareas

#### 📟 Firmware (4)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Driver lector RFID | — | 4 | Leer el UID de la tarjeta cuando se acerca al lector. Manejar errores de lectura y múltiples lecturas de la misma tarjeta |
| ST-002 | Comunicación con backend para validar tarjeta | ST-001 | 3 | Enviar el UID al backend para saber si la tarjeta está autorizada. Recibir respuesta y actuar según el resultado |
| ST-003 | Máquina de estados de la puerta del mostrador | ST-002 | 4 | Implementar los estados: esperando tarjeta, ventana 10s, puerta abierta (contador 3 min), zumbido 1 min, bloqueada. Manejar las transiciones entre cada uno |
| ST-004 | Control del buzzer | ST-003 | 3 | Activar el zumbido durante el último minuto antes del bloqueo automático, y desactivarlo al bloquear |

---

## HU-005: Gestión de Tarjetas RFID (Backend y Frontend)

**ID:** HU-005  
**Épica:** Control de Acceso — Ingreso · Interfaz de Operador  
**RF base:** RF-02.1, RF-02.2  
**Story Points:** 13  
**Depende de:** HU-004

### Descripción

Como **administrador del depósito**, quiero **gestionar las tarjetas RFID autorizadas desde el dashboard** para **controlar quién tiene acceso al depósito por la puerta del mostrador**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El administrador puede **listar** todas las tarjetas RFID registradas con su alias y fecha de alta | — |
| AC-02 | El administrador puede **agregar** una nueva tarjeta RFID indicando su UID y un alias para identificar al dueño | — |
| AC-03 | El administrador puede **eliminar** una tarjeta RFID, desautorizando ese acceso | — |
| AC-04 | El backend expone un endpoint para que el firmware valide si un UID está autorizado | RF-02.1 |

### Sub-tareas

#### 🔙 Backend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Endpoint `POST /api/rfid/validate` | — | 3 | Recibe un UID del firmware y responde si la tarjeta está autorizada y activa. Sirve para que HU-004 valide cada intento |
| ST-002 | CRUD de tarjetas RFID | — | 4 | Endpoints para listar, agregar y eliminar tarjetas. Cada tarjeta tiene UID, alias y fecha de alta. Persistencia en PostgreSQL |

#### 🖥️ Frontend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-003 | Pantalla de gestión de tarjetas | ST-002 | 3 | Tabla con las tarjetas registradas, botón para agregar (formulario con UID y alias) y botón para eliminar con confirmación |
| ST-004 | Integración con el dashboard | ST-003 | 3 | Agregar acceso a la gestión de tarjetas desde el menú del dashboard, con navegación y estado de carga |

---

## HU-006: Sensor Infrarrojo y Detección de Intrusión

**ID:** HU-006  
**Épica:** Seguridad  
**RF base:** RF-03.2, RF-04.1, RF-04.2, RF-04.3, RF-05.2, RF-05.3  
**Story Points:** 9  
**Depende de:** HU-001

### Descripción

Como **sistema de seguridad del depósito**, quiero **detectar movimiento dentro del depósito con el sensor infrarrojo** para **identificar posibles intrusiones y alertar al administrador**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El sensor infrarrojo detecta movimiento y envía los pulsos al firmware | RF-04.1 |
| AC-02 | Eliminado por decisión de firmware: el ESP32 solo envía eventos IR cuando hay intrusión real (puertas cerradas, múltiples pulsos) | RF-04.2 |
| AC-03 | Si todas las puertas están cerradas y se detectan múltiples pulsos IR, se **dispara la alarma** | RF-04.3 |
| AC-04 | El estado de alarma por IR se persiste en el backend para consulta histórica | RF-05.3 |

### Sub-tareas

#### 📟 Firmware (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Driver sensor infrarrojo | — | 3 | Leer pulsos del sensor IR. Implementar debounce y filtro para evitar falsos positivos |
| ST-002 | Lógica de alerta vs alarma | ST-001, `HU-001 / ST-010` | 3 | Consultar estado de las puertas (sensor magnético). Si hay puertas abiertas: alerta informativa. Si todas cerradas y múltiples pulsos: alarma. Reportar al backend |

#### 🔙 Backend (1)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-003 | Endpoint para recibir eventos del IR | — | 3 | Recibe reportes de alerta o alarma desde el firmware, los persiste y los pone a disposición del frontend |

---

## HU-007: Estado de Alarma en el Dashboard

**ID:** HU-007  
**Épica:** Seguridad · Interfaz de Operador  
**RF base:** RF-05.1, RF-05.2, RF-05.3, RF-05.4, RF-07.4  
**Story Points:** 12  
**Depende de:** HU-002, HU-006

### Descripción

Como **administrador del depósito**, quiero **ver el estado de la alarma y el historial de eventos de alarma desde el dashboard** para **saber si hubo una intrusión y tomar medidas**.

### Criterios de Aceptación

| ID | Criterio | RF |
|---|---|---|
| AC-01 | El dashboard muestra si la alarma está **activa** o **inactiva**, con un indicador visual claro | RF-05.4 |
| AC-02 | El dashboard lista el **historial de alarmas** con timestamp, causa (fuerza bruta, puerta forzada, movimiento irregular) y estado | RF-07.4 |
| AC-03 | El administrador puede **desactivar** la alarma desde el dashboard con confirmación | — |
| AC-04 | El dashboard se actualiza automáticamente mediante polling, sin refresh manual | — |

### Sub-tareas

#### 🔙 Backend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Endpoint para listar eventos de alarma | `HU-006 / ST-003` | 3 | Devuelve eventos de alarma con paginación, filtro por causa y orden cronológico. Sirve al frontend para el historial |
| ST-002 | Endpoint para desactivar alarma | — | 2 | Recibe una solicitud de desactivación desde el frontend, registra quién la desactivó y cuándo |

#### 🖥️ Frontend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-003 | Indicador visual de alarma | ST-001 | 3 | Componente que muestra si la alarma está activa (rojo titilante) o inactiva, con la causa de la última alarma |
| ST-004 | Historial de alarmas + botón desactivar | ST-001, ST-002 | 4 | Tabla con eventos de alarma (timestamp, causa, estado) y botón para desactivar con confirmación. Integrado al dashboard con polling |

---

## HU-008: Algoritmos de Análisis de Datos Persistidos

**ID:** HU-008  
**Épica:** Analítica y Algoritmos · Interfaz de Operador  
**RF base:** NF-21, NF-23, CONSIGNA 2.4  
**Story Points:** 21  
**Depende de:** HU-001, HU-003

### Descripción

Como **administrador del sistema**, quiero que el backend analice los datos históricos persistidos en PostgreSQL para detectar patrones de uso, anomalías y horarios pico, de modo que el dashboard pueda mostrar métricas procesadas y alertas inteligentes sin depender de cálculos en el frontend.

> **Nota importante:** Los 3 algoritmos son **unidades independientes** en el backend. El patrón **Strategy** se implementará en una **historia separada** (HU-009) para la capa de notificaciones, no en esta HU.

### Criterios de Aceptación

| ID | Criterio | Cómo verificar |
|---|---|---|
| **AC-01** | El backend expone un endpoint `GET /api/analytics/access-frequency` que devuelve la **frecuencia de accesos** con **media móvil** en una ventana de tiempo configurable. | Test de integración: generar eventos, consultar endpoint, validar promedio. |
| **AC-02** | El backend expone un endpoint `GET /api/analytics/failure-anomaly` que devuelve un **score de anomalía** (Z-Score) sobre la cantidad de intentos fallidos en ventanas de 15 minutos. | Test unitario: serie con outlier → score > 2.5. |
| **AC-03** | El backend expone un endpoint `GET /api/analytics/pin-security` que devuelve el **estado de salud del PIN** (`Seguro` / `Advertencia` / `Crítico`) con días desde el último cambio y recomendación de acción en español. | Test unitario: PIN con 35 días → `status: Crítico`, `recommendation: "Cambio de PIN obligatorio"`. |
| **AC-04** | Cada algoritmo lee datos **desde PostgreSQL** (`access_events` y `pin_credentials`) y genera resultados que se exponen vía API. | Revisión de código: queries SQL en repositorios. |
| **AC-05** | Los endpoints usan el **envelope unificado** (`{data, error, pagination}`). | Test de controller: validar estructura de respuesta. |
| **AC-06** | Los resultados de los algoritmos se **reflejan en el dashboard** mediante polling (HU-003). | PR de frontend: nuevas llamadas a endpoints `/api/analytics/*`. |
| **AC-07** | Los 3 algoritmos tienen **nombre, propósito, entradas y salidas diferenciables** y están vinculados al uso de PostgreSQL. | Revisión de código: 3 servicios independientes con DTOs distintos, queries SQL visibles. |
| **AC-08** | Los diagramas UML (clases + secuencia) están versionados en `docs/` **antes** del merge de este PR. | Checklist en PR: `docs/diagrams/class-backend-algorithms.png` y `docs/diagrams/sequence-backend-analytics.png`. |
| **AC-09** | Todos los tests unitarios pasan (backend) y el coverage de los nuevos algoritmos es ≥70%. | `./gradlew test` + reporte de coverage. |

---

### Algoritmos Definidos

#### Algoritmo 1 — AccessFrequencyRollingAverage

**Tipo:** Agregación por ventana temporal + media móvil  
**Propósito:** Analizar la frecuencia de accesos al depósito en intervalos de tiempo para detectar patrones de uso (horarios pico, inactividad anormal).  
**Datos:** `access_events` (PostgreSQL) — `created_at`, `method`, `success`  
**Transformación:** Agrupar en intervalos de N minutos, contar eventos, calcular media móvil de los últimos 3 intervalos, calcular ratio de éxito.  
**Salida:** `AccessFrequencyResponse` — serie de `{intervalStart, totalCount, successCount, failureCount, pinCount, rfidCount, rollingAverage, successRate}`  
**Endpoint:** `GET /api/analytics/access-frequency?window=1H&intervalMinutes=15` (ventanas soportadas: `1H`, `6H`, `24H`)  
**Widget frontend:** Gráfico de barras o línea con eventos por intervalo + línea de media móvil.

#### Algoritmo 2 — FailedAccessAnomalyDetector

**Tipo:** Detección de anomalías estadística (Z-Score)  
**Propósito:** Detectar si la cantidad de intentos fallidos en un intervalo es estadísticamente anómala comparada con el patrón histórico reciente.  
**Datos:** `access_events` (PostgreSQL) — `created_at`, `success`, `method` (filtrar `success = false` y `method = PIN/RFID`)  
**Transformación:** Filtrar fallos por método (PIN o RFID), agrupar en intervalos de 15 min, calcular media (μ) y desviación estándar (σ) de los últimos 7 días, calcular Z-Score = (x - μ) / σ. Clasificar: `|Z| ≤ 2.0` → `NORMAL`, `2.0 < |Z| ≤ 2.5` → `SOSPECHOSO`, `|Z| > 2.5` → `ANOMALIA`.  
**Salida:** `AnomalyScoreResponse` — `{method, score, isAnomaly, threshold, classification, currentIntervalFailures, historicalMean, historicalStdDev, recommendation}`  
**Endpoint:** `GET /api/analytics/failure-anomaly?windowMinutes=15&method=PIN` (method obligatorio: PIN o RFID)  
**Widget frontend:** Indicador semáforo (verde/amarillo/rojo) que muestra el método analizado, score numérico y clasificación en español.

#### Algoritmo 3 — PinLifespanSecurityAnalyzer

**Tipo:** Análisis de salud de credenciales  
**Propósito:** Analizar cuánto tiempo lleva el PIN actual activo y evaluar si debe cambiarse por motivos de seguridad. En un depósito de farmacia, un PIN antiguo es un riesgo operacional.  
**Datos:** `pin_credentials` (PostgreSQL) — `pin`, `active`, `created_at`, `updated_at`. `access_events` (opcional, para enriquecer métricas).  
**Transformación:** Identificar PIN actual (`active = true`), calcular `daysSinceChange` desde `updated_at`, calcular `averageLifespanDays` de PINs históricos inactivos, contar `totalPinChanges`, contar `accessCountSinceChange` desde `updated_at`. Clasificar: `Seguro` (≤15 días), `Advertencia` (16-30 días), `Crítico` (>30 días). Recomendación: >15 días → "Cambiar PIN recomendado", >30 días → "Cambio de PIN obligatorio". Todos los textos de estado y recomendación se devuelven en español para consumo directo del frontend.  
**Salida:** `PinLifespanResponse` — `{currentPin, daysSinceChange, averageLifespanDays, totalPinChanges, accessCountSinceChange, status, recommendation, nextChangeDate}`  
**Endpoint:** `GET /api/analytics/pin-security`  
**Widget frontend:** Tarjeta de estado con badge de color (verde/amarillo/rojo), días desde último cambio en grande, mensaje de recomendación, botón que redirige al formulario de cambio de PIN.

---

### Sub-tareas

#### 🔙 Backend (7)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| **ST-001** | `AccessFrequencyService` + `AccessFrequencyResponse` | `HU-001 / ST-005` | 5 | Servicio que lee `access_events`, agrupa por intervalos, calcula media móvil y ratio de éxito. DTOs con envelope unificado. |
| **ST-002** | `AnomalyDetectionService` + `AnomalyScoreResponse` | `HU-001 / ST-005` | 5 | Servicio que lee `access_events` (fallos por método PIN/RFID), calcula Z-Score con histórico de 7 días, clasifica anomalía. Recomendaciones en español. Edge case: < 3 muestras → score 0.0. |
| **ST-003** | `PinSecurityService` + `PinLifespanResponse` | `HU-001 / ST-001` | 5 | Servicio que lee `pin_credentials` (y opcionalmente `access_events`), calcula días desde último cambio, vida promedio histórica, clasifica salud, genera recomendación. |
| **ST-004** | `AnalyticsController` | ST-001, ST-002, ST-003 | 3 | Controller con 3 endpoints: `GET /api/analytics/access-frequency`, `GET /api/analytics/failure-anomaly`, `GET /api/analytics/pin-security`. Usa envelope unificado. |
| **ST-005** | Tests unitarios de algoritmos | ST-001, ST-002, ST-003 | 4 | Tests con JUnit 5 + Mockito: validar cálculos de media móvil, Z-score, y clasificación de salud del PIN. Usar datos de prueba en H2. |
| **ST-006** | Tests de integración de endpoints | ST-004 | 3 | `@SpringBootTest` con `TestRestTemplate`: validar que los endpoints responden 200 con envelope correcto y datos persistidos en H2. |

#### 🖥️ Frontend (3)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| **ST-008** | Widget `AccessFrequencyChart` | `HU-003 / ST-007`, `HU-008 / ST-004` | 3 | Gráfico de barras o línea que consume `GET /api/analytics/access-frequency`. Muestra eventos por intervalo + línea de media móvil. |
| **ST-009** | Widget `AnomalyIndicator` | `HU-003 / ST-007`, `HU-008 / ST-004` | 3 | Indicador semáforo (verde/amarillo/rojo) que consume `GET /api/analytics/failure-anomaly?method=PIN/RFID`. Muestra método analizado, score numérico y clasificación en español. |
| **ST-010** | Widget `PinSecurityCard` | `HU-003 / ST-007`, `HU-008 / ST-004` | 3 | Tarjeta de estado que consume `GET /api/analytics/pin-security`. Muestra días desde último cambio en grande, badge de color, mensaje de recomendación, botón para redirigir al formulario de cambio de PIN. |

#### 📋 Documentación (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| **ST-011** | Diagrama de clases del backend (algoritmos) | ST-001, ST-002, ST-003 | 2 | Diagrama de clases UML mostrando los 3 servicios, DTOs, `AnalyticsController`, y `NotificationStrategy`. |
| **ST-012** | Diagrama de secuencia (flujo de análisis) | ST-011 | 2 | Diagrama de secuencia: frontend → `AnalyticsController` → servicio → PostgreSQL → respuesta. |

---

## HU-009: Notificaciones de Alarma (Strategy Pattern)

**ID:** HU-009  
**Épica:** Seguridad · Notificaciones  
**RF base:** —  
**Story Points:** 5  
**Depende de:** HU-007

### Descripción

Como **sistema de seguridad del depósito**, quiero **notificar al administrador cuando se detecte una alarma** para que pueda tomar medidas a tiempo, usando diferentes canales de notificación según el entorno.

### Criterios de Aceptación

| ID | Criterio |
|---|---|
| AC-01 | El sistema notifica automáticamente al crear una alarma (`AlarmEventService.createAlarm()` → `NotificationService.notifyAlarm()`) |
| AC-02 | Se pueden intercambiar canales de notificación desde el frontend via `PUT /api/admin/notification-strategy` sin reiniciar el backend |
| AC-03 | Existen ≥2 estrategias concretas implementadas (aunque sean stub) |

### Sub-tareas

#### 🔙 Backend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-001 | Strategy pattern + notificaciones persistentes | HU-007 ST-001 | 5 | `NotificationStrategy`, `ConsoleNotificationStrategy`, `EmailNotificationStrategy`, `SmsNotificationStrategy`, `NotificationService`, `AlarmDetails`. Conectado a `AlarmEventService`. Persiste `NotificationLog` y expone `GET /api/notifications`. |
| ST-002 | Admin API de configuración de canal | ST-001 | 2 | `NotificationConfig` (singleton row), `GET/PUT /api/admin/notification-strategy`, lectura desde DB en cada `notifyAlarm()` sin `@ConditionalOnProperty`. |

#### 🎨 Frontend (2)

| # | Sub-tarea | Depende de | SP | Descripción |
|---|---|---|---|---|
| ST-003 | UI de configuración del canal de notificación | ST-002 | 2 | Selector de estrategia (CONSOLE / EMAIL / SMS) en página de configuración. Consume `GET/PUT /api/admin/notification-strategy`. |
| ST-004 | Tabla de historial de notificaciones | ST-001 | 2 | `NotificationTable`, `notifications.service`, `useAlarmPolling`. Muestra canal, estado, timestamp de cada notificación. Consume `GET /api/notifications`. |

---

## Resumen por Historia

| Historia | Story Points | Sub-tareas | Backend | Firmware | Frontend | Depende de |
|---|---|---|---|---|---|---|
| **HU-001** · Validación Básica PIN | 28 | 11 | 6 | 5 | 0 | — |
| **HU-002** · Fuerza Bruta + Ventana | 22 | 8 | 4 | 4 | 0 | HU-001 |
| **HU-003** · Gestión + Dashboard | 19 | 7 | 2 | 0 | 5 | HU-001, HU-002 |
| **HU-004** · RFID Firmware | 14 | 4 | 0 | 4 | 0 | HU-001 |
| **HU-005** · Gestión Tarjetas RFID | 13 | 4 | 2 | 0 | 2 | HU-004 |
| **HU-006** · Sensor Infrarrojo | 9 | 3 | 1 | 2 | 0 | HU-001 |
| **HU-007** · Alarmas Dashboard | 12 | 4 | 2 | 0 | 2 | HU-002, HU-006 |
| **HU-008** · Algoritmos de Análisis | 18 | 11 | 6 | 0 | 3 | HU-001, HU-003 |
| **HU-009** · Notificaciones Strategy | 11 | 4 | 2 | 0 | 2 | HU-007 |
| **Total** | **146** | **56** | **25** | **15** | **14** | |

---

<div align="center">
  <img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

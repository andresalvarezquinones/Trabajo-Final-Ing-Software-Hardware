# Sistema de Monitoreo de Depósito de Farmacia

**DOCUMENTACION DE REQUERIMIENTOS**

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC  
**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-05-23  
**Versión:** 1.0

---

## RF — Requerimientos Funcionales

### RF-01: Control de Acceso por PIN (Portón de carga/descarga)

| ID | Descripción |
|---|---|
| RF-01.1 | El sistema debe validar un PIN de 4 dígitos ingresado en el teclado del portón de carga/descarga. |
| RF-01.2 | El portón debe contar con un sensor que indique si está **abierto** o **cerrado**. |
| RF-01.3 | Si se ingresan **≥5 intentos fallidos en 45 segundos**, el sistema debe bloquear el PIN y disparar la alarma. |
| RF-01.4 | Tras ingresar el PIN correcto, se abre una **ventana de 30 segundos** para abrir el portón. |
| RF-01.5 | Si la ventana de 30 s expira sin abrir el portón, el PIN debe bloquearse nuevamente. |
| RF-01.6 | Si el portón se abre durante la ventana, el sistema queda desbloqueado hasta que el portón se cierre. |
| RF-01.7 | El PIN debe poder modificarse desde el frontend. |

### RF-02: Control de Acceso por RFID (Puerta mostrador)

| ID | Descripción |
|---|---|
| RF-02.1 | El sistema debe permitir el escaneo de una tarjeta RFID para abrir la puerta del mostrador. |
| RF-02.2 | Mientras el sistema esté bloqueado, el LED debe ser **rojo**. Al escanear correctamente, debe pasar a **verde**. |
| RF-02.3 | El escaneo de la tarjeta abre una **ventana de 10 segundos** para abrir la puerta. |
| RF-02.4 | Si la ventana de 10 s expira sin abrir la puerta, el sistema debe bloquearse nuevamente. |
| RF-02.5 | Si la puerta se abre, se inicia un **contador de 3 minutos**. |
| RF-02.6 | Al término de los 3 min, debe sonar un **zumbido durante 1 minuto** en el interior del depósito. |
| RF-02.7 | Transcurrido el zumbido, la puerta debe **bloquearse automáticamente**. |
| RF-02.8 | Si el usuario sale del depósito antes del bloqueo automático, un nuevo escaneo debe bloquear el sistema inmediatamente. |

### RF-03: Sensor Magnético (Puerta principal)

| ID | Descripción |
|---|---|
| RF-03.1 | El sensor magnético debe detectar si la puerta principal está **abierta** o **cerrada**. |
| RF-03.2 | Si el sistema está bloqueado y el sensor detecta la puerta abierta, debe **activar la alarma**. |

### RF-04: Sensor Infrarrojo (Interior del depósito)

| ID | Descripción |
|---|---|
| RF-04.1 | El sensor infrarrojo debe detectar movimiento dentro del depósito. |
| RF-04.2 | Si **una o ambas puertas están abiertas**, las señales IR deben generar solo una **alerta informativa**. |
| RF-04.3 | Si **ninguna puerta está abierta** y se detectan múltiples pulsos IR, debe **disparar la alarma**. |

### RF-05: Sistema de Alarmas

| ID | Descripción |
|---|---|
| RF-05.1 | El sistema debe disparar la alarma por **fuerza bruta en PIN** (según RF-01.3). |
| RF-05.2 | El sistema debe disparar la alarma por **puerta bloqueada pero abierta** (según RF-03.2). |
| RF-05.3 | El sistema debe disparar la alarma por **movimiento irregular sin puertas abiertas** (según RF-04.3). |
| RF-05.4 | El estado de alarma debe ser visible en el frontend. |

### RF-06: Dashboard — Plano Esquemático

| ID | Descripción |
|---|---|
| RF-06.1 | El frontend debe mostrar un plano esquemático con la ubicación de las puertas y sensores. |
| RF-06.2 | El plano debe reflejar el estado de cada elemento en **tiempo real** (sin refresh manual). |

### RF-07: Dashboard — Vista de Información

| ID | Descripción |
|---|---|
| RF-07.1 | El frontend debe permitir gestionar (cambiar) la contraseña PIN. |
| RF-07.2 | El frontend debe mostrar el **historial de últimos ingresos** exitosos. |
| RF-07.3 | El frontend debe mostrar el **historial de últimos intentos fallidos**. |
| RF-07.4 | El frontend debe mostrar las **últimas activaciones de alarma** y sus causas. |

### RF-08: Persistencia de Datos

| ID | Descripción |
|---|---|
| RF-08.1 | Todo ingreso exitoso debe persistirse en PostgreSQL (timestamp, método, identidad). |
| RF-08.2 | Todo intento fallido debe persistirse en PostgreSQL. |
| RF-08.3 | Toda activación de alarma debe persistirse en PostgreSQL con su causa. |
| RF-08.4 | Todo cambio de PIN debe persistirse en PostgreSQL con timestamp. |
| RF-08.5 | Los datos históricos deben estar disponibles para consulta aunque el ESP32 esté desconectado. |

---

## NF — Requerimientos No Funcionales

### Stack Tecnológico

| ID | Descripción | Categoría |
|---|---|---|
| NF-01 | El código fuente, comentarios, identificadores y APIs deben estar en **inglés**. | Idioma |
| NF-02 | El firmware ESP32 debe implementarse en **C++17** con PlatformIO + Arduino Framework. | Stack |
| NF-03 | El backend debe implementarse con **Spring Boot 3+ / Java 21**. | Stack |
| NF-04 | El frontend debe implementarse con **Next.js + React + TypeScript**. | Stack |
| NF-05 | La base de datos debe ser **PostgreSQL** con migraciones (Liquibase o similar). | Stack |

### Integración

| ID | Descripción | Categoría |
|---|---|---|
| NF-06 | La comunicación ESP32 ↔ backend debe ser vía **HTTP REST**. | Integración |
| NF-07 | La comunicación frontend ↔ backend debe ser vía **HTTP REST**. | Integración |
| NF-08 | El frontend **no puede** comunicarse directamente con la ESP32. | Integración |
| NF-09 | La actualización del frontend debe hacerse mediante **polling** sin refresh manual del navegador. | Integración |

### API y Contratos

| ID | Descripción | Categoría |
|---|---|---|
| NF-20 | Debe existir un **contrato de API (OpenAPI)** versionado en `docs/` **antes** de que frontend o firmware consuman los endpoints. | Contratos |
| NF-19 | Los payloads inválidos deben responder con **código 4xx** y **no persistirse** en la base de datos. | API |

### Arquitectura y Diseño

| ID | Descripción | Categoría |
|---|---|---|
| NF-21 | El backend debe implementar **≥3 algoritmos distintos** sobre datos persistidos en PostgreSQL, con nombre, propósito, entradas y salidas diferenciables. | Algoritmos |
| NF-22 | Los diagramas UML (componentes, clases del backend, secuencia) deben estar versionados en `docs/` **antes** del desarrollo sustantivo. | Modelado |
| NF-23 | El sistema debe evidenciar los patrones GoF: **Observer ×2**, **Strategy ×1**, y **un tercer patrón GoF** justificado en `docs/`. | Patrones |
| NF-24 | La reactividad del frontend **no debe depender solo de `useState`** para datos de dominio — las actualizaciones relevantes deben pasar por las abstracciones Observer definidas. | Reactividad |

### Testing

| ID | Descripción | Categoría |
|---|---|---|
| NF-10 | Deben existir **tests unitarios** en backend con JUnit 5. | Testing |
| NF-11 | Deben existir **tests unitarios** en frontend. | Testing |
| NF-12 | Deben existir **tests unitarios** en firmware con GTest (ejecutables con `pio test`). | Testing |
| NF-27 | Los comandos de test deben coincidir entre **GitHub Actions**, **pre-push** y la documentación local. | Testing |

### Automatización y Calidad

| ID | Descripción | Categoría |
|---|---|---|
| NF-13 | **GitHub Actions** (`.github/workflows/`) debe ejecutar build + tests unitarios en PRs hacia integración para backend, frontend y firmware. | CI/CD |
| NF-14 | Debe existir un **hook `pre-commit`** que ejecute el linter. | Calidad |
| NF-15 | Debe existir un **hook `pre-push`** que ejecute los tests. | Calidad |
| NF-26 | Los hooks `pre-commit` y `pre-push` deben ser **instalables desde el repositorio**. | Calidad |
| NF-28 | Debe existir un **linter configurado y versionado** para cada componente activo (backend, frontend, firmware). | Calidad |

### Proceso y Gestión

| ID | Descripción | Categoría |
|---|---|---|
| NF-25 | Debe existir un **proyecto en Jira web** con backlog, historias de usuario, tareas asociadas y seguimiento. El repositorio debe referenciar nombre, URL y prefijo de claves. | Proceso |
| NF-16 | Debe usarse una **convención de commits documentada** en `docs/` con regla general, ≥3 ejemplos válidos, e inclusión de clave Jira. | Proceso |
| NF-17 | Debe documentarse el **workflow de ramas** en `docs/` (ramas de trabajo, integración, forma de PR, criterio de merge, relación con Jira). | Proceso |
| NF-18 | Las **PRs deben tener ≥2 aprobaciones** de personas distintas del equipo antes del merge (o ≥1 si el equipo tiene solo 2 integrantes). | Proceso |

---

**Documento generado el 25 de mayo de 2026**  
**Versión 1.0**

---

<div align="center">
  <img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

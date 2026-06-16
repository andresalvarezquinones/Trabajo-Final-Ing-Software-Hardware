# Convención de Nombres para Diagramas UML

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Fecha:** 2026-05-31

---

## Estructura general

```
<<tipo>>-<<componente>>-<<descripcion>>[-<<numero>>].png
```

| Parte | Opciones válidas | Ejemplo |
|---|---|---|
| `tipo` | `pattern`, `class`, `sequence`, `component`, `activity`, `usecase` | `pattern` |
| `componente` | `backend`, `firmware`, `frontend`, `system` | `backend` |
| `descripcion` | Descripción breve en minúsculas, separada por guiones | `alarm-notification` |
| `numero` (opcional) | `01`, `02`, etc. si hay varios del mismo tipo | `01` |

---

## Reglas generales

- Todo en **minúsculas**
- Separado por **guiones medios** (`-`)
- Sin espacios, sin tildes, sin caracteres especiales
- Máximo **3-4 palabras** en la descripción
- Si hay varias versiones: agregar `-01`, `-02` al final

---

## Ejemplos por tipo

### Patrones GoF
| Archivo | Representa |
|---|---|
| `pattern-backend-strategy-alarm.png` | Strategy para notificaciones de alarma (backend) |
| `pattern-frontend-observer-polling.png` | Observer del frontend (dashboard polling) |
| `pattern-frontend-observer-bridge.png` | Observer bridge React (`useAlarmSubscription`) |
| `pattern-system-state-access.png` | State para estados de control de acceso |

### Diagramas de Clases
| Archivo | Representa |
|---|---|
| `class-backend-access-control.png` | Clases del backend para control de accesos |
| `class-backend-persistence.png` | Entidades JPA y repositorios |
| `class-firmware-pin-module.png` | Clases del módulo PIN en ESP32 |
| `class-frontend-dashboard.png` | Componentes React del dashboard |

### Diagramas de Secuencia
| Archivo | Representa |
|---|---|
| `sequence-system-pin-validation.png` | Flujo de validación de PIN (firmware → backend → DB) |
| `sequence-backend-alarm-trigger.png` | Backend procesa y notifica una alarma |
| `sequence-frontend-pin-change.png` | Cambio de PIN desde el frontend |
| `sequence-firmware-sensor-reading.png` | Lectura de sensores en el ESP32 |

### Otros diagramas
| Archivo | Representa |
|---|---|
| `component-system-overview.png` | Vista general de todos los componentes |
| `component-backend-layers.png` | Capas del backend (controller, service, repository) |
| `activity-firmware-door-unlock.png` | Flujo de actividad para desbloquear portón |
| `usecase-system-access-control.png` | Casos de uso de control de accesos |

---

## ¿Cómo generar los PNG?

1. Ir a [Mermaid Live Editor](https://mermaid.live).
2. Pegar el código Mermaid y generar el diagrama.
3. Exportar como PNG.
4. Guardar el PNG en esta carpeta (`docs/diagrams/`) siguiendo esta convención de nombres.
5. Commitear el `.png`.

---

<div align="center">
  <img src="../logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

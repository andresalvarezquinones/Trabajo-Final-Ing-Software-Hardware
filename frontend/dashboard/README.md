# Dashboard — DemandaDeNintendo

**Frontend del Sistema de Monitoreo de Depósito de Farmacia**

Dashboard web para la visualización y gestión del sistema de control de accesos con ESP32, backend Spring Boot y PostgreSQL.

## Stack

- **Next.js 16** con App Router (Server Components + Client Components)
- **React 19** + TypeScript (strict mode)
- **Tailwind CSS 4** + shadcn/ui
- **Recharts** para gráficos
- **Vitest** + Testing Library para tests

## Requisitos

- Node.js 18+ (ver `.nvmrc`)
- Backend Spring Boot corriendo en `http://localhost:8080`

## Instalación

```bash
cd frontend/dashboard
npm ci
```

## Variables de Entorno

Crear o modificar `frontend/dashboard/.env.local`:

```
NEXT_PUBLIC_API_URL=http://localhost:8080
```

> ⚠️ El valor debe coincidir con el puerto donde corre el backend Spring Boot. Por default `8080`.

## Scripts Disponibles

| Comando              | Descripción                                              |
| -------------------- | -------------------------------------------------------- |
| `npm run dev`        | Inicia servidor de desarrollo (puerto 3000)              |
| `npm run build`      | Compila y optimiza para producción                       |
| `npm run start`      | Inicia servidor de producción (requiere `build` primero) |
| `npm run lint`       | Ejecuta ESLint                                           |
| `npm run test`       | Ejecuta tests una vez (Vitest)                           |
| `npm run test:watch` | Ejecuta tests en modo watch                              |

## Desarrollo

```bash
npm run dev
# Abrir http://localhost:3000
```

## Tests

```bash
npm run test
```

Tests unitarios con Vitest + Testing Library. Los tests están co-localizados con el código fuente (`*.test.ts`, `*.test.tsx`). Cubren servicios y componentes del dashboard.

Ver `docs/frontend-testing.md` para más detalles.

## Estructura de Carpetas

```
src/
├── app/           ← Rutas del dashboard (/dashboard, /pin, /rfid)
├── components/    ← Componentes React (auth, charts, rfid, widgets, ui)
├── context/       ← React Context (DashboardProvider)
├── hooks/         ← Custom hooks (useSensorPolling, useAlarmSubscription)
├── lib/           ← Utilidades + implementación del patrón Observer
├── services/      ← Capa de servicios (fetch al backend)
├── test/          ← Setup de Vitest
└── types/         ← Interfaces TypeScript
```

## Funcionalidades Principales

- **Dashboard en vivo:** polling cada 5s del estado del portón, puertas y eventos de acceso.
- **Analíticas:** gráfico de frecuencia de accesos, indicador de anomalías (Z-Score), tarjeta de salud del PIN.
- **Gestión de PIN:** cambio de PIN con validación de antiguo + nuevo + confirmación.
- **Gestión de RFID:** alta, listado y baja de tarjetas RFID autorizadas.
- **Navegación por tabs:** Estado, Accesos, RFID, Alarmas.

## Relación con el Backend

El frontend se comunica exclusivamente con el backend Spring Boot vía REST. No hay conexión directa con el firmware ESP32.

Endpoints consumidos:

| Método | Endpoint                          | Propósito                      |
| ------ | --------------------------------- | ------------------------------ |
| GET    | `/api/pin/status`                 | Estado del PIN y puerta        |
| GET    | `/api/access-events`              | Historial de eventos de acceso |
| PUT    | `/api/pin/change`                 | Cambio de PIN                  |
| GET    | `/api/rfid/cards`                 | Listado de tarjetas RFID       |
| POST   | `/api/rfid/cards`                 | Alta de tarjeta RFID           |
| DELETE | `/api/rfid/cards/{uid}`           | Baja de tarjeta RFID           |
| GET    | `/api/analytics/pin-security`     | Salud del PIN                  |
| GET    | `/api/analytics/failure-anomaly`  | Detección de anomalías         |
| GET    | `/api/analytics/access-frequency` | Frecuencia de accesos          |

## Documentación Relacionada

- [`docs/frontend-architecture.md`](../../docs/frontend-architecture.md) — Arquitectura completa del frontend
- [`docs/frontend-testing.md`](../../docs/frontend-testing.md) — Testing frontend
- [`docs/frontend-observability-and-patterns.md`](../../docs/frontend-observability-and-patterns.md) — Patrones de diseño
- [`docs/api-spec.md`](../../docs/api-spec.md) — Contratos de API
- [`docs/descripcionSistema.md`](../../docs/descripcionSistema.md) — Descripción del sistema

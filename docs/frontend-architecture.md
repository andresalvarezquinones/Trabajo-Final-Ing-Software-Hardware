# Frontend Architecture — DemandaDeNintendo

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Componente:** Frontend Dashboard  
**Tecnologías:** Next.js 16 · React 19 · TypeScript · Tailwind CSS 4 · Vitest  
**Última actualización:** 2026-06-16

---

## Índice

1. [Propósito](#1-propósito)
2. [Stack Tecnológico](#2-stack-tecnológico)
3. [Estructura de Carpetas](#3-estructura-de-carpetas)
4. [Responsabilidad de Cada Carpeta](#4-responsabilidad-de-cada-carpeta)
5. [Páginas Principales](#5-páginas-principales)
6. [Componentes Principales](#6-componentes-principales)
7. [Servicios Frontend](#7-servicios-frontend)
8. [Flujo de Datos](#8-flujo-de-datos)
9. [Manejo de Polling](#9-manejo-de-polling)
10. [Patrones Utilizados](#10-patrones-utilizados)
11. [Testing Frontend](#11-testing-frontend)
12. [Variables de Entorno](#12-variables-de-entorno)
13. [Estado Actual y Deudas Conocidas](#13-estado-actual-y-deudas-conocidas)

---

## 1. Propósito

El frontend es la **interfaz de operador** del sistema de monitoreo. Proporciona un dashboard web donde el administrador del depósito puede:

- Visualizar el estado en tiempo real de puertas, sensores y alarmas mediante polling.
- Gestionar el PIN de acceso al portón de carga/descarga.
- Administrar las tarjetas RFID autorizadas para la puerta del mostrador.
- Consultar el historial de eventos de acceso con paginación y filtros.
- Visualizar analíticas: frecuencia de accesos, detección de anomalías y salud del PIN.

Se comunica **exclusivamente con el backend Spring Boot** vía REST. No se conecta directamente al firmware ESP32 (NF-08).

---

## 2. Stack Tecnológico

| Tecnología | Versión | Propósito |
|---|---|---|
| **Next.js** | 16.2.2 | Framework con App Router (Server Components + Client Components) |
| **React** | 19.2.4 | Librería de UI |
| **TypeScript** | ~5.6 | Tipado estricto en toda la codebase |
| **Tailwind CSS** | 4 | Estilos utilitarios |
| **shadcn/ui + Base UI** | 1.3.0 | Componentes base (Button, etc.) |
| **Recharts** | 3.8.1 | Gráficos (frecuencia de accesos) |
| **Lucide React** | 1.7.0 | Íconos |
| **Vitest** | 4.1.8 | Corredor de tests |
| **Testing Library** | 6.x | Tests de componentes React |
| **class-variance-authority** | 0.7.1 | Variantes de componentes |
| **tailwind-merge / clsx** | — | Merge condicional de clases |
| **ESLint** | 9 | Linter |
| **Prettier** | — | Formateador |

---

## 3. Estructura de Carpetas

```
frontend/dashboard/
├── .env.local                  ← Variables de entorno locales
├── .eslint.config.mjs          ← Configuración de ESLint
├── .prettierrc                 ← Configuración de Prettier
├── .nvmrc                      ← Versión de Node.js
├── vitest.config.ts            ← Configuración de Vitest
├── tsconfig.json               ← TypeScript strict mode
├── next.config.ts              ← Configuración de Next.js
├── postcss.config.mjs          ← PostCSS + Tailwind
├── components.json             ← Configuración de shadcn/ui
├── package.json
│
├── public/                     ← Assets estáticos
├── .next/                      ← Build de Next.js (ignorado)
├── node_modules/               ← Dependencias (ignorado)
│
└── src/
    ├── app/                    ← App Router (páginas)
    ├── components/             ← Componentes React
    ├── context/                ← React Context providers
    ├── hooks/                  ← Custom hooks
    ├── lib/                    ← Utilidades + Observer pattern
    ├── services/               ← Capa de servicios (API calls)
    ├── test/                   ← Setup de tests
    └── types/                  ← TypeScript interfaces/types
```

---

## 4. Responsabilidad de Cada Carpeta

### `src/app/`

App Router de Next.js. Define las rutas del dashboard:

| Ruta | Archivo | Tipo | Descripción |
|---|---|---|---|
| `/` | `page.tsx` | RSC | Redirige a `/dashboard` |
| `/dashboard` | `page.tsx` + `dashboard-content.tsx` | RSC + Client | Dashboard principal con polling + widgets |
| `/pin` | `page.tsx` | RSC | Formulario de cambio de PIN |
| `/rfid` | `page.tsx` | Client | Gestión de tarjetas RFID |

### `src/components/`

| Subcarpeta | Contenido | Propósito |
|---|---|---|
| `auth/` | `ChangePinForm.tsx` | Formulario de cambio de PIN |
| `charts/` | `AccessFrequencyChart.tsx`, `TemperatureChart.tsx`, `HumidityChart.tsx`, `SensorComparisonChart.tsx` | Componentes de gráficos (Recharts) |
| `dashboard/` | `DashboardTabs.tsx` | Navegación por tabs (Estado, Accesos, RFID, Alarmas) |
| `rfid/` | `AddRfidCardForm.tsx`, `RfidCardTable.tsx` | CRUD de tarjetas RFID |
| `ui/` | `button.tsx` | Componente Button (shadcn/ui) |
| `widgets/` | `DoorStatusIndicator.tsx`, `AccessEventTable.tsx`, `AlertBadge.tsx`, `AnomalyIndicator.tsx`, `PinSecurityCard.tsx`, `LatestReadingCard.tsx` | Widgets del dashboard |

### `src/services/`

Capa de servicios que aísla toda la comunicación HTTP con el backend. Cada archivo exporta funciones async que encapsulan `fetch()`:

| Archivo | Endpoints que consume |
|---|---|
| `sensors.service.ts` | `GET /api/pin/status`, `GET /api/access-events` |
| `analytics.service.ts` | `GET /api/analytics/pin-security`, `GET /api/analytics/failure-anomaly`, `GET /api/analytics/access-frequency` |
| `access-events.service.ts` | `GET /api/access-events` (actualmente con mock data) |
| `rfid.service.ts` | `GET/POST/DELETE /api/rfid/cards` (actualmente con mock data) |
| `auth.service.ts` | `PUT /api/pin/change` |

### `src/hooks/`

| Hook | Propósito |
|---|---|
| `useSensorPolling.ts` | Loop de polling que consulta `pinStatus` y `accessEvents` cada N ms |
| `useAlarmSubscription.ts` | Bridge React para conectar un `Subject<T>` del Observer pattern al estado local |

### `src/context/`

| Archivo | Propósito |
|---|---|
| `dashboard-context.tsx` | `DashboardProvider` que inyecta datos de polling a todo el árbol del dashboard |

### `src/lib/`

| Subcarpeta | Contenido |
|---|---|
| `observer/` | Implementación del patrón GoF Observer (ver `docs/frontend-observability-and-patterns.md`) |
| `utils.ts` | Función `cn()` para merge condicional de clases Tailwind |

### `src/types/`

| Archivo | Interfaces que define |
|---|---|
| `access.types.ts` | `PinStatusResponse`, `AccessEventDTO`, `ApiResponseEnvelope`, `PaginationInfo` |
| `analytics.types.ts` | `AccessFrequencyData`, `IntervalData`, `AnomalyScoreResponse`, `PinLifespanResponse` |
| `auth.types.ts` | `ChangePinRequest`, `ChangePinData`, `ApiResponse` |
| `rfid.types.ts` | `RfidCard`, `CreateRfidCardRequest`, `RfidCardApiResponse` |
| `sensor.types.ts` | `SensorReading`, `Alert`, `PinStatusData`, `AccessEvent`, `DoorStatusIndicatorProps` |

### `src/test/`

| Archivo | Propósito |
|---|---|
| `setup.ts` | Configuración global de Vitest + Testing Library (`@testing-library/jest-dom`) |

---

## 5. Páginas Principales

### `/dashboard` — Dashboard Principal

- **Server Component:** `page.tsx` delega en `DashboardContent` (Client Component).
- **Client Component:** `DashboardContent` monta el `DashboardProvider` y renderiza los widgets.
- **Tabs:** `DashboardTabs` permite navegar entre Estado, Accesos (placeholder), RFID y Alarmas (placeholder).
- **Polling:** El `DashboardProvider` inicia un loop de polling cada 5 segundos.

### `/pin` — Cambio de PIN

- Renderiza `ChangePinForm` que permite al administrador cambiar el PIN del portón.
- Consume `PUT /api/pin/change` vía `auth.service.ts`.

### `/rfid` — Gestión de Tarjetas RFID

- Renderiza `AddRfidCardForm` (alta) y `RfidCardTable` (listado + baja).
- Consume endpoints CRUD vía `rfid.service.ts` (actualmente con mock data).
- También accesible desde el tab "RFID" del dashboard.

---

## 6. Componentes Principales

| Componente | Tipo | Datos que consume | Estado |
|---|---|---|---|
| `DashboardContent` | Container | `useDashboard()` del context | ✅ Funcional |
| `DashboardTabs` | Container | Ninguno (props de estado local) | ✅ Funcional (2 tabs placeholder) |
| `DoorStatusIndicator` | Presentacional | `PinStatusData` (props) | ✅ Funcional |
| `AccessEventTable` | Presentacional | Mock data vía `access-events.service.ts` | ⚠️ Mock pendiente |
| `AccessFrequencyChart` | Presentacional | `AccessFrequencyData` (vía analytics.service.ts) | ✅ Funcional |
| `AnomalyIndicator` | Presentacional | `AnomalyScoreResponse` (vía analytics.service.ts) | ✅ Funcional |
| `PinSecurityCard` | Presentacional | `PinLifespanResponse` (vía analytics.service.ts) | ✅ Funcional |
| `ChangePinForm` | Presentacional | `auth.service.ts` para enviar PUT | ✅ Funcional |
| `AddRfidCardForm` | Presentacional | `rfid.service.ts` para POST | ⚠️ Mock pendiente |
| `RfidCardTable` | Presentacional | `rfid.service.ts` para GET/DELETE | ⚠️ Mock pendiente |

> **Nota:** `TemperatureChart`, `HumidityChart` y `SensorComparisonChart` son componentes del template original y actualmente reciben arrays vacíos. No están integrados con datos reales.

---

## 7. Servicios Frontend

| Servicio | Método | Endpoint | Backend listo | Frontend conectado |
|---|---|---|---|---|
| `sensors.service.ts` | `getPinStatus()` | `GET /api/pin/status` | ✅ Sí | ✅ Sí |
| `sensors.service.ts` | `getAccessEvents()` | `GET /api/access-events` | ✅ Sí | ✅ Sí |
| `analytics.service.ts` | `getPinSecurity()` | `GET /api/analytics/pin-security` | ✅ Sí | ✅ Sí |
| `analytics.service.ts` | `getFailureAnomaly()` | `GET /api/analytics/failure-anomaly` | ✅ Sí | ✅ Sí |
| `analytics.service.ts` | `getAccessFrequency()` | `GET /api/analytics/access-frequency` | ✅ Sí | ✅ Sí |
| `access-events.service.ts` | `getAccessEvents()` | `GET /api/access-events` | ✅ Sí | ⚠️ Usa mock data |
| `rfid.service.ts` | `getRfidCards()` | `GET /api/rfid/cards` | ✅ Sí | ⚠️ Usa mock data |
| `rfid.service.ts` | `addRfidCard()` | `POST /api/rfid/cards` | ✅ Sí | ⚠️ Usa mock data |
| `rfid.service.ts` | `deleteRfidCard()` | `DELETE /api/rfid/cards/{uid}` | ✅ Sí | ⚠️ Usa mock data |
| `auth.service.ts` | `changePin()` | `PUT /api/pin/change` | ✅ Sí | ✅ Sí |

---

## 8. Flujo de Datos

### Flujo general

```
Backend (Spring Boot)
      ↓ HTTP (JSON)
services/*.ts           ← Capa de servicios: fetch() + validación de envelope
      ↓
hooks/                  ← Custom hooks: polling, transformación
context/                ← Provider: inyecta datos en el árbol
      ↓
components/widgets/     ← Componentes presentacionales: reciben datos por props
      ↓
UI (Tailwind)
```

### Flujo detallado del dashboard

```
1. DashboardProvider monta useSensorPolling(5000)
2. Cada 5s, useSensorPolling llama:
   → sensors.service.getPinStatus()     → GET /api/pin/status
   → sensors.service.getAccessEvents()  → GET /api/access-events
3. Resultados se guardan en useState y se exponen via Context
4. DashboardContent consume useDashboard() y pasa datos a widgets
5. Widgets reciben datos por props y renderizan UI
```

### Flujo de analytics (una sola vez al montar)

```
1. DashboardContent monta:
   → analytics.service.getPinSecurity()       → GET /api/analytics/pin-security
   → analytics.service.getFailureAnomaly()    → GET /api/analytics/failure-anomaly
   → analytics.service.getAccessFrequency()   → GET /api/analytics/access-frequency
2. Resultados se guardan en useState local de DashboardContent
3. Se pasan como props a PinSecurityCard, AnomalyIndicator, AccessFrequencyChart
```

### Flujo de Observer Pattern

```
AlarmSubject (singleton)
  ↓ attach(observer)
  ↓ notify(data)
useAlarmSubscription() hook
  ↓ useState()
Componente React
```

Ver `docs/frontend-observability-and-patterns.md` para la documentación completa del Observer.

---

## 9. Manejo de Polling

### `useSensorPolling(intervalMs)`

Hook personalizado que implementa un loop de polling con las siguientes características:

- **Intervalo default:** 5000 ms (5 segundos).
- **Ejecución inmediata:** El primer fetch se dispara al montar el hook, sin esperar el primer intervalo.
- **Auto-programación:** Usa `setTimeout` recursivo con `useRef` para mantener la referencia y poder cancelarlo.
- **Limpieza:** Al desmontar el componente, cancela el timeout pendiente y marca `mountedRef` como `false` para evitar actualizaciones de estado en componentes desmontados.
- **Estados que expone:** `pinStatus`, `accessEvents`, `loading`, `error`.

### `DashboardProvider`

Provider que envuelve el contenido del dashboard e inyecta el resultado de `useSensorPolling` via React Context. Cualquier componente hijo puede acceder a los datos usando `useDashboard()`.

---

## 10. Patrones Utilizados

| Patrón | Implementación | Ubicación |
|---|---|---|
| **Service Layer** | Clases/funciones que abstraen `fetch()` y la validación de respuestas | `services/*.ts` |
| **Provider Pattern** | `DashboardContext.Provider` inyecta datos de polling en el árbol | `context/dashboard-context.tsx` |
| **Observer (GoF)** | `Subject<T>`, `BaseSubject<T>`, y concretos (`AlarmSubject`, `DashboardSubject`, `PinStatusSubject`) | `lib/observer/` |
| **Observer Bridge React** | `useAlarmSubscription<T>(subject)` conecta Subject → React state | `hooks/useAlarmSubscription.ts` |
| **Custom Hooks** | `useSensorPolling`, `useAlarmSubscription` | `hooks/` |
| **Container / Presentational** | `DashboardContent` obtiene datos; `DoorStatusIndicator`, `PinSecurityCard`, etc. solo reciben props | `components/` |
| **RSC / Client Boundary** | Server Components (`app/*/page.tsx`) delegan en Client Components (`"use client"`) | `app/` |

> La documentación completa de cada patrón con diagramas y justificación está en [`docs/frontend-observability-and-patterns.md`](frontend-observability-and-patterns.md).

---

## 11. Testing Frontend

### Stack

| Herramienta | Propósito |
|---|---|
| **Vitest** | Corredor de tests (configurado en `vitest.config.ts`) |
| **@testing-library/react** | Renderizado y consulta de componentes |
| **@testing-library/jest-dom** | Matchers DOM adicionales (`toBeInTheDocument`, etc.) |
| **jsdom** | Entorno de navegador simulado |
| **@vitejs/plugin-react** | Transformación JSX para tests |

### Ejecución

```bash
cd frontend/dashboard
npm run test        # Una ejecución
npm run test:watch  # Modo watch
```

### Archivos de test (11)

Ver `docs/frontend-testing.md` para la lista completa y convenciones.

---

## 12. Variables de Entorno

| Variable | Obligatoria | Default | Descripción |
|---|---|---|---|
| `NEXT_PUBLIC_API_URL` | Sí | — | URL base del backend (sin trailing slash) |

### ⚠️ Inconsistencia detectada

| Archivo | Valor |
|---|---|
| `.env` (raíz del proyecto) | `http://localhost:5000` (Flask) |
| `frontend/dashboard/.env.local` | `http://localhost:8080` (Spring Boot) |

El frontend usa `.env.local` que apunta a Spring Boot (`:8080`), que es el backend activo del proyecto. El `.env` raíz debe actualizarse para reflejar el mismo valor. **Deuda técnica:** mantener sincronizados ambos archivos.

---

## 13. Estado Actual y Deudas Conocidas

### Pendientes técnicos

| Ítem | Prioridad | Detalle |
|---|---|---|
| **Servicios con mock data** | Alta | `access-events.service.ts` y `rfid.service.ts` usan mock data. El backend ya tiene los endpoints listos |
| **Tabs "Accesos" y "Alarmas"** | Media | Son placeholders en `DashboardTabs.tsx`. "Accesos" podría mostrar `AccessEventTable` ya implementado |
| **Charts con datos vacíos** | Media | `TemperatureChart`, `HumidityChart`, `SensorComparisonChart` reciben arrays vacíos. Son del template original |
| **Layout metadata genérica** | Baja | `app/layout.tsx` title dice "Create Next App" |
| **.env inconsistente** | Baja | `.env` raíz apunta a Flask (`:5000`) y `.env.local` a Spring Boot (`:8080`) |
| **ABOUT.md desactualizado** | Baja | Menciona 3 backends y roadmap incompleto |
| **Sin commit ni push** | — | La documentación se genera sin commits |

---

<div align="center">
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

# Testing Frontend — DemandaDeNintendo

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Componente:** Frontend Dashboard  
**Última actualización:** 2026-06-16

---

## Índice

1. [Stack de Testing](#1-stack-de-testing)
2. [Ejecución de Tests](#2-ejecución-de-tests)
3. [Ubicación de los Tests](#3-ubicación-de-los-tests)
4. [Archivos de Test](#4-archivos-de-test)
5. [Qué se Testea Actualmente](#5-qué-se-testea-actualmente)
6. [Convenciones para Nuevos Tests](#6-convenciones-para-nuevos-tests)
7. [Uso de Mocks](#7-uso-de-mocks)
8. [Tests de Servicios vs Componentes](#8-tests-de-servicios-vs-componentes)
9. [Cobertura y Estado](#9-cobertura-y-estado)

---

## 1. Stack de Testing

| Herramienta | Versión | Propósito |
|---|---|---|
| **Vitest** | 4.1.8 | Corredor de tests (configurado en `vitest.config.ts`) |
| **@testing-library/react** | 16.x | Renderizado y query de componentes React |
| **@testing-library/jest-dom** | 6.x | Matchers DOM adicionales (`toBeInTheDocument`, `toHaveTextContent`) |
| **@testing-library/user-event** | 14.x | Simulación de eventos de usuario (click, tipeo) |
| **jsdom** | 29.x | Entorno de navegador simulado para tests de componentes |
| **@vitejs/plugin-react** | 6.x | Transformación JSX/TSX para Vitest |

### Configuración

Archivo: `frontend/dashboard/vitest.config.ts`

```ts
import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";
import path from "node:path";

export default defineConfig({
  plugins: [react()],
  test: {
    environment: "jsdom",
    setupFiles: ["./src/test/setup.ts"],
    include: ["src/**/*.test.{ts,tsx}", "src/**/*.spec.{ts,tsx}"],
  },
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
});
```

El archivo de setup (`src/test/setup.ts`) importa `@testing-library/jest-dom` para habilitar los matchers personalizados.

---

## 2. Ejecución de Tests

```bash
# Desde la raíz del proyecto
cd frontend/dashboard

# Una ejecución (modo CI)
npm run test

# Modo watch (desarrollo)
npm run test:watch
```

Salida esperada: los tests corren con Vitest y muestran resumen de pasados/fallidos. No requieren conexión al backend ni base de datos.

---

## 3. Ubicación de los Tests

Los tests están **co-localizados** con el código fuente que prueban, siguiendo la convención del proyecto (ver `AGENTS.md`):

```
src/
├── components/
│   ├── charts/
│   │   ├── AccessFrequencyChart.tsx
│   │   └── AccessFrequencyChart.test.tsx      ← co-localizado
│   ├── widgets/
│   │   ├── AnomalyIndicator.tsx
│   │   ├── AnomalyIndicator.test.tsx           ← co-localizado
│   │   ├── DoorStatusIndicator.tsx
│   │   ├── DoorStatusIndicator.test.tsx        ← co-localizado
│   │   └── ... (similar para el resto)
│   └── rfid/
│       ├── AddRfidCardForm.tsx
│       ├── AddRfidCardForm.test.tsx            ← co-localizado
│       └── ...
├── services/
│   ├── analytics.service.ts
│   ├── analytics.service.test.ts               ← co-localizado
│   └── ... (similar para el resto)
└── test/
    └── setup.ts                                ← setup global
```

---

## 4. Archivos de Test

### Tests de Servicios (5 archivos)

| Archivo | Lo que testea |
|---|---|
| `services/sensors.service.test.ts` | `getPinStatus()` y `getAccessEvents()` — verifica construcción de URL, manejo de errores HTTP, respuesta vacía |
| `services/analytics.service.test.ts` | `getPinSecurity()`, `getFailureAnomaly()`, `getAccessFrequency()` — verifica errores de configuración, respuestas exitosas, manejo de errores HTTP |
| `services/access-events.service.test.ts` | `getAccessEvents()` — verifica filtrado por tipo, paginación, orden cronológico descendente, edge cases (página vacía) |
| `services/rfid.service.test.ts` | `getRfidCards()`, `addRfidCard()`, `deleteRfidCard()` — CRUD completo con mock store, incluyendo validación de UID duplicado |
| `services/auth.service.test.ts` | `changePin()` — verifica request, response y manejo de errores |

### Tests de Componentes (6 archivos)

| Archivo | Lo que testea |
|---|---|
| `components/widgets/AccessEventTable.test.tsx` | Renderizado de tabla, formato de fechas, indicador de tipo de acceso |
| `components/widgets/AnomalyIndicator.test.tsx` | Renderizado condicional: normal, anomalía, loading, error |
| `components/widgets/DoorStatusIndicator.test.tsx` | 4 estados visuales: PIN bloqueado, puerta abierta, puerta cerrada + PIN activo, indefinido |
| `components/widgets/PinSecurityCard.test.tsx` | Renderizado de datos de seguridad del PIN, estados loading/error |
| `components/charts/AccessFrequencyChart.test.tsx` | Renderizado de gráfico con datos, selector de ventana de tiempo |
| `components/rfid/AddRfidCardForm.test.tsx` | Validación de formulario, envío, manejo de errores |
| `components/rfid/RfidCardTable.test.tsx` | Renderizado de tabla, indicador de carga, tabla vacía |

**Total: 11 archivos de test.**

---

## 5. Qué se Testea Actualmente

### Tests de Servicios

Cada test de servicio cubre:

- **Configuración faltante:** Verifica que `NEXT_PUBLIC_API_URL` no configurada lance error.
- **Respuesta exitosa:** Verifica que el parseo del envelope `{ data, error, pagination }` funcione correctamente.
- **Error HTTP:** Verifica que códigos 4xx/5xx lancen error con mensaje descriptivo.
- **Respuesta vacía:** Verifica que `data: null` lance error.
- **Casos específicos:** Filtros, paginación, edge cases de datos.

### Tests de Componentes

Cada test de componente cubre:

- **Renderizado nominal:** El componente se renderiza con datos válidos.
- **Estados vacío/loading/error:** El componente maneja correctamente la ausencia de datos, el estado de carga y los errores.
- **Estados condicionales:** Variantes visuales según los props (ej: PIN bloqueado vs activo).
- **Interacciones:** Click, tipeo, submit (en formularios).

---

## 6. Convenciones para Nuevos Tests

### Naming

- Archivos: `<nombre>`.test.ts o `<nombre>`.test.tsx (según corresponda).
- Co-localizados con el archivo que testean.
- Describir el componente/servicio con `describe()`.
- Cada caso con `it()` (estilo BDD).

### Estructura

```ts
// services/ejemplo.service.test.ts
import { describe, it, expect, vi, beforeEach } from "vitest";

describe("ejemploService", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("hace algo cuando ...", async () => {
    // Arrange
    // Act
    // Assert
  });
});
```

```tsx
// components/widgets/Ejemplo.test.tsx
import { describe, it, expect } from "vitest";
import { render, screen } from "@testing-library/react";
import { Ejemplo } from "./Ejemplo";

describe("Ejemplo", () => {
  it("renderiza correctamente", () => {
    render(<Ejemplo />);
    expect(screen.getByText("...")).toBeInTheDocument();
  });
});
```

### Reglas

1. Todo test debe ser **determinístico** — no depender de datos externos (red, DB).
2. Usar `vi.fn()` y `vi.spyOn()` para mocks.
3. Para servicios: mockear `global.fetch` con `vi.spyOn(global, "fetch")`.
4. Para componentes: pasar props directamente, no mockear el context a menos que sea necesario.
5. No testear implementación interna — testear comportamiento observable (lo que renderiza o retorna).
6. Cubrir: happy path, errores, edge cases, estados vacíos.

---

## 7. Uso de Mocks

### Mock de `fetch` en servicios

```ts
import { describe, it, expect, vi, beforeEach } from "vitest";

beforeEach(() => {
  vi.restoreAllMocks();
});

it("devuelve datos cuando la API responde ok", async () => {
  const mockResponse = { data: { ... }, error: null, pagination: null };
  vi.spyOn(global, "fetch").mockResolvedValueOnce({
    ok: true,
    json: async () => mockResponse,
  } as Response);

  const result = await miServicio();
  expect(result).toEqual(mockResponse.data);
});
```

### Mock de variables de entorno

```ts
import { vi } from "vitest";

vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");

// Al final
vi.unstubAllEnvs();
```

### Mock de datos en servicios con mock store interno

`rfid.service.ts` y `access-events.service.ts` mantienen un store mutable interno que los tests manipulan. Ambos exportan una función `__resetMockCards()` o similar para resetear el estado entre tests.

---

## 8. Tests de Servicios vs Componentes

### Tests de Servicios

- **Propósito:** Verificar que las funciones que llaman al backend construyen bien las URLs, manejan errores HTTP, parsean el envelope de respuesta.
- **No requieren DOM:** Corren en entorno Node.
- **Mockean `global.fetch`:** Cada test define la respuesta que el backend debería devolver.
- **Verifican:** Que los datos se transforman correctamente, que los errores se propagan con mensaje adecuado.

### Tests de Componentes

- **Propósito:** Verificar que el componente renderiza correctamente según los props que recibe.
- **Requieren DOM:** Usan `jsdom` como entorno de navegador simulado.
- **No mockean servicios directamente:** Pasan datos por props o envuelven el componente en el provider necesario.
- **Verifican:** Que el texto, clases CSS, elementos y estructura del DOM sean correctos.

---

## 9. Cobertura y Estado

| Categoría | Archivos de test | Estado |
|---|---|---|
| Servicios | 5 | ✅ Todos pasan |
| Componentes | 6 | ✅ Todos pasan |
| Setup global | 1 | ✅ Configurado |
| **Total** | **11** | **✅ Completos** |

### Pendientes

| Componente/Archivo | Cobertura | Prioridad |
|---|---|---|
| `ChangePinForm` | ❌ Sin test | Media |
| `AlertBadge` | ❌ Sin test | Baja |
| `LatestReadingCard` | ❌ Sin test | Baja |
| `TemperatureChart` / `HumidityChart` / `SensorComparisonChart` | ❌ Sin test | Baja (candidatos a refactor) |
| `DashboardTabs` | ❌ Sin test | Baja |
| `DashboardContent` | ❌ Sin test | Baja (test de integración) |
| `useSensorPolling` | ❌ Sin test | Media |
| `dashboard-context.tsx` | ❌ Sin test | Media |

---

<div align="center">
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

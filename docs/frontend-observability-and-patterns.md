# Patrones de Diseño — Frontend

**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Grupo:** DemandadeNintendo  
**Componente:** Frontend Dashboard  
**Última actualización:** 2026-06-16

---

## Índice

1. [Introducción](#1-introducción)
2. [Observer Pattern (GoF)](#2-observer-pattern-gof)
3. [Provider Pattern](#3-provider-pattern)
4. [Service Layer](#4-service-layer)
5. [Custom Hooks](#5-custom-hooks)
6. [Container / Presentational](#6-container--presentational)
7. [RSC / Client Component Boundary](#7-rsc--client-component-boundary)
8. [Resumen de Patrones](#8-resumen-de-patrones)

---

## 1. Introducción

El frontend del dashboard aplica múltiples patrones de diseño para lograr **separación de responsabilidades**, **testeabilidad** y **bajo acoplamiento**. Estos patrones están distribuidos en las capas de la aplicación y responden a requisitos específicos del dominio (NF-24 exige que la reactividad no dependa solo de `useState`).

---

## 2. Observer Pattern (GoF)

### 2.1 Propósito

El patrón **Observer** (GoF) define una dependencia uno-a-muchos entre objetos, de modo que cuando un objeto cambia su estado, todos sus dependientes son notificados automáticamente.

En el frontend, se usa para **desacoplar la fuente de datos (alarmas, estado del dashboard) de los componentes que reaccionan a esos datos**, cumpliendo NF-24.

### 2.2 Implementación

La implementación está en `src/lib/observer/` con los siguientes elementos:

```
lib/observer/
├── observer.ts           ← Interface Observer<T>
├── subject.ts            ← Interface Subject<T> + BaseSubject<T>
├── alarm.types.ts        ← Tipos de datos del dominio
├── alarm-subject.ts      ← Subjects concretos
└── index.ts              ← Re-exportaciones
```

### 2.3 Participantes

#### Interface `Observer<T>`

```typescript
export interface Observer<T> {
  update(data: T): void;
}
```

Define el contrato que cualquier observador debe implementar. El método `update` es llamado por el Subject cuando hay nuevos datos disponibles.

#### Interface `Subject<T>`

```typescript
export interface Subject<T> {
  attach(observer: Observer<T>): void;
  detach(observer: Observer<T>): void;
  notify(data: T): void;
}
```

Define el contrato que cualquier sujeto debe implementar para gestionar observadores.

#### `BaseSubject<T>`

Clase abstracta que implementa `Subject<T>` con un `Set<Observer<T>>` interno. Provee la maquinaria compartida de attach/detach/notify para que los subjects concretos solo implementen su lógica de negocio.

#### Subjects Concretos

| Clase | Tipo de datos | Propósito |
|---|---|---|
| `AlarmSubject` | `AlarmEventData` | Notifica eventos de alarma (BRUTE_FORCE, DOOR_FORCED, IR_INTRUSION). Singleton. |
| `DashboardSubject` | `DashboardUpdateData` | Notifica actualizaciones completas del dashboard (pinStatus + accessEvents). Singleton. |
| `PinStatusSubject` | `PinStatusData` | Notifica solo cambios de estado del PIN/puerta. Singleton. |

Cada subject concreto:

- Mantiene el **último valor** notificado (`getLatest()`) para que observers que se registran tarde puedan obtener el estado actual.
- Es **singleton** porque representa una fuente de datos única en la aplicación.
- Expone un método de notificación específico del dominio (`notifyAlarm()`, `notifyDashboard()`, `notifyPinStatus()`).

### 2.4 Bridge React — `useAlarmSubscription`

```typescript
function useAlarmSubscription<T>(subject: Subject<T>, initial?: T): T | undefined
```

Este hook conecta el patrón Observer GoF con el modelo de React:

1. Recibe un `Subject<T>` (por ejemplo, `AlarmSubject.getInstance()`).
2. Se suscribe al Subject via `attach()`.
3. Cuando el Subject notifica, el hook actualiza su estado interno con `useState`.
4. El componente se re-renderiza con los nuevos datos.
5. Al desmontarse, se desuscribe via `detach()`.

```typescript
// Ejemplo de uso
function AlarmStatus() {
  const alarm = useAlarmSubscription(AlarmSubject.getInstance());
  return <div>{alarm?.active ? "🚨 ACTIVE" : "✅ Safe"}</div>;
}
```

### 2.5 Diagrama de Clases (Mermaid)

```mermaid
classDiagram
    class Observer~T~ {
        <<interface>>
        +update(data: T)
    }

    class Subject~T~ {
        <<interface>>
        +attach(observer: Observer~T~)
        +detach(observer: Observer~T~)
        +notify(data: T)
    }

    class BaseSubject~T~ {
        #Set~Observer~T~~ observers
        +attach(observer: Observer~T~)
        +detach(observer: Observer~T~)
        +notify(data: T)
    }

    class AlarmSubject {
        -AlarmEventData latest
        +getInstance() AlarmSubject
        +getLatest() AlarmEventData
        +notifyAlarm(data: AlarmEventData)
    }

    class DashboardSubject {
        -DashboardUpdateData latest
        +getInstance() DashboardSubject
        +getLatest() DashboardUpdateData
        +notifyDashboard(data: DashboardUpdateData)
    }

    class PinStatusSubject {
        -PinStatusData latest
        +getInstance() PinStatusSubject
        +getLatest() PinStatusData
        +notifyPinStatus(data: PinStatusData)
    }

    class useAlarmSubscription {
        +useAlarmSubscription(subject, initial?) T
    }

    Subject~T~ <|.. BaseSubject~T~ : implements
    BaseSubject~T~ <|-- AlarmSubject : extends
    BaseSubject~T~ <|-- DashboardSubject : extends
    BaseSubject~T~ <|-- PinStatusSubject : extends
    useAlarmSubscription --> Subject~T~ : subscribes
    useAlarmSubscription ..> Observer~T~ : creates
```

### 2.6 ¿Por qué cumple la consigna?

- **Observer implementado con interfaz y clases concretas:** `Observer<T>`, `Subject<T>`, `BaseSubject<T>`, `AlarmSubject`, `DashboardSubject`, `PinStatusSubject`.
- **Acoplamiento dinámico:** Los componentes se suscriben y desuscriben en tiempo de ejecución (via `useEffect`).
- **Notificación uno-a-muchos:** Un Subject puede tener N observers.
- **Justificado en el dominio:** Las alarmas y el estado del dashboard son eventos que múltiples componentes deben reflejar sin acoplamiento directo.
- **Bridge a React:** `useAlarmSubscription` permite que componentes React reaccionen a notificaciones del Subject sin depender solo de `useState` (NF-24).

---

## 3. Provider Pattern

### 3.1 Propósito

El patrón **Provider** utiliza React Context para inyectar datos y funciones a través del árbol de componentes sin pasarlos manualmente por props (prop drilling).

### 3.2 Implementación

`DashboardProvider` en `context/dashboard-context.tsx`:

```typescript
export function DashboardProvider({ intervalMs = 5000, children }) {
  const polling = useSensorPolling(intervalMs);
  return <DashboardContext.Provider value={polling}>{children}</DashboardContext.Provider>;
}
```

**Valor del contexto:**

| Campo | Tipo | Descripción |
|---|---|---|
| `pinStatus` | `PinStatusResponse \| null` | Estado actual del PIN y puerta |
| `accessEvents` | `AccessEventDTO[]` | Últimos eventos de acceso |
| `loading` | `boolean` | `true` durante el primer fetch |
| `error` | `string \| null` | Mensaje de error si falla el polling |

### 3.3 Consumo

```typescript
function DashboardInner() {
  const { pinStatus, loading, error } = useDashboard();
  // ...
}
```

El hook `useDashboard()` es un wrapper sobre `useContext` que agrega validación:

```typescript
export function useDashboard(): DashboardContextValue {
  const ctx = useContext(DashboardContext);
  if (!ctx) throw new Error("useDashboard must be used inside <DashboardProvider>");
  return ctx;
}
```

---

## 4. Service Layer

### 4.1 Propósito

Aislar toda la comunicación HTTP con el backend en una capa dedicada, separando la lógica de fetching de la lógica de UI.

### 4.2 Implementación

Cada archivo en `services/` exporta funciones asíncronas que:

1. Validan que `NEXT_PUBLIC_API_URL` esté configurada.
2. Construyen la URL con query params.
3. Ejecutan `fetch()`.
4. Validan el código de respuesta HTTP.
5. Extraen y validan el envelope unificado `{ data, error, pagination }`.
6. Retornan solo `body.data`, lanzando error si algo falla.

```typescript
// Ejemplo del patrón (sensors.service.ts)
async function request<T>(path: string): Promise<T> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");

  const res = await fetch(`${apiBase}${path}`);
  if (!res.ok) { /* manejo de error */ }

  const body: ApiResponseEnvelope<T> = await res.json();
  if (body.data === null) throw new Error("Unexpected empty response");

  return body.data;
}
```

### 4.3 Beneficios

- **Testeabilidad:** Los servicios se testean mockeando `global.fetch`.
- **Centralización:** Toda la lógica de fetching está en un solo lugar.
- **Consistencia:** Todos los endpoints usan el mismo patrón de validación de envelope.
- **Desacoplamiento:** Los componentes no saben cómo se obtienen los datos.

---

## 5. Custom Hooks

### 5.1 Propósito

Extraer lógica de estado y efectos en funciones reutilizables, separando la complejidad de los componentes.

### 5.2 Hooks Implementados

#### `useSensorPolling(intervalMs)`

Implementa un loop de polling infinito con las siguientes características:

| Aspecto | Detalle |
|---|---|
| **Trigger inicial** | El primer fetch ocurre al montar el hook (sin esperar el intervalo) |
| **Mecanismo** | `setTimeout` recursivo con `useRef` para mantener referencia cancelable |
| **Limpieza** | Al desmontar: timeout cancelado + flag `mountedRef` para evitar actualizaciones en componentes desmontados |
| **Estados** | `pinStatus`, `accessEvents`, `loading`, `error` |
| **Paralelismo** | `Promise.all()` para consultar ambos endpoints simultáneamente |

```typescript
export function useSensorPolling(intervalMs = 5000): UseSensorPollingReturn {
  // ...
  const fetchData = useCallback(async () => {
    const [status, events] = await Promise.all([getPinStatus(), getAccessEvents()]);
    setPinStatus(status);
    setAccessEvents(events);
  }, []);

  const scheduleNext = useCallback(() => {
    timeoutRef.current = setTimeout(async () => {
      await fetchData();
      scheduleNext();
    }, intervalMs);
  }, [fetchData, intervalMs]);

  useEffect(() => {
    fetchData().then(() => scheduleNext());
    return () => { /* cleanup */ };
  }, [fetchData, scheduleNext]);

  return { pinStatus, accessEvents, loading, error };
}
```

#### `useAlarmSubscription(subject, initial)`

Bridge entre el Observer pattern y React (documentado en sección 2.4).

---

## 6. Container / Presentational

### 6.1 Propósito

Separar componentes en dos categorías:

- **Contenedores:** Se preocupan por **cómo funcionan las cosas** (obtienen datos, manejan estado, lógica).
- **Presentacionales:** Se preocupan por **cómo se ven las cosas** (reciben datos por props, renderizan UI).

### 6.2 Implementación

| Componente | Tipo | Responsabilidad |
|---|---|---|
| `DashboardContent` | **Contenedor** | Obtiene datos del context y de analytics services, maneja estados de carga y error, pasa props a hijos |
| `DoorStatusIndicator` | **Presentacional** | Recibe `PinStatusData` y renderiza el card de estado |
| `PinSecurityCard` | **Presentacional** | Recibe `PinLifespanResponse` y renderiza badge + métricas |
| `AnomalyIndicator` | **Presentacional** | Recibe `AnomalyScoreResponse` y renderiza semáforo |
| `AccessFrequencyChart` | **Presentacional** | Recibe `IntervalData[]` y renderiza gráfico Recharts |
| `ChangePinForm` | **Presentacional** | Recibe solo props de callback y maneja su propio estado de formulario |
| `AddRfidCardForm` | **Presentacional** | Similar a ChangePinForm |

---

## 7. RSC / Client Component Boundary

### 7.1 Propósito

Next.js App Router permite decidir qué componentes se renderizan en el servidor (RSC) y cuáles en el cliente. Esta separación reduce el JavaScript enviado al navegador.

### 7.2 Implementación

```
app/
├── layout.tsx           ← Server Component (sin "use client")
├── page.tsx             ← Server Component (redirect)
├── dashboard/
│   ├── page.tsx         ← Server Component (delega en DashboardContent)
│   └── dashboard-content.tsx  ← "use client" (polling, estado interactivo)
├── pin/page.tsx         ← Server Component (delega en ChangePinForm)
└── rfid/page.tsx        ← "use client" (estado de refreshKey)
```

**Regla:** Los Server Components se usan para páginas que solo delegan. El "use client" se agrega solo cuando el componente necesita hooks, estado o event handlers.

---

## 8. Resumen de Patrones

| Patrón | Tipo | Ubicación | Propósito principal |
|---|---|---|---|
| **Observer** | GoF (Creacional) | `lib/observer/` | Desacoplar fuente de alarmas/dashboard de los componentes que reaccionan |
| **Observer Bridge React** | Arquitectural | `hooks/useAlarmSubscription.ts` | Conectar Subject<T> al modelo de estado de React |
| **Provider** | Arquitectural | `context/dashboard-context.tsx` | Inyectar datos de polling sin prop drilling |
| **Service Layer** | Arquitectural | `services/*.ts` | Aislar comunicación HTTP del backend |
| **Custom Hooks** | React | `hooks/` | Extraer lógica de estado y efectos reutilizable |
| **Container / Presentational** | Arquitectural | `components/` vs `app/` | Separar lógica de datos de la UI |
| **RSC / Client Boundary** | Next.js | `app/` | Optimizar bundle minimizando componentes cliente |

---

<div align="center">
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

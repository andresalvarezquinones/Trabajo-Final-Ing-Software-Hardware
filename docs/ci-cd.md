# CI/CD

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC  
**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-06-02  
**Versión:** 1.0

---

## Objetivo

Pipeline de Integración Continua (CI) que valida automáticamente el código en cada `push` o `pull request` sobre las ramas protegidas, detectando errores de compilación, fallos en pruebas y violaciones de lint antes de llegar a revisión.

## Tecnologías por Componente

| Componente | Lenguaje | Framework / Runtime | Testing | Lint / Calidad |
|---|---|---|---|---|
| **Backend** | Java 21 | Spring Boot 3.5.11 + Gradle | JUnit 5 + Mockito | Compilación (`./gradlew test`) |
| **Frontend** | TypeScript | Next.js 16 | _No instalado aún_ | ESLint (`npm run lint`) |
| **Firmware** | C++ | PlatformIO | GoogleTest (native) | CppCheck |
| **Infraestructura** | — | Docker Compose + Liquibase | — | — |

## Pipeline CI (GitHub Actions)

El pipeline se define en `.github/workflows/ci.yml` y consta de tres trabajos independientes que se ejecutan en paralelo:

### Backend

1. **Compilar** — `./gradlew test` compila y corre las pruebas unitarias.
2. **Test** — JUnit 5 + Mockito. No hay herramientas de análisis estático (Checkstyle, SpotBugs) configuradas; la validación se basa en compilación + tests.

### Frontend

1. **Instalar** — `npm ci` en `frontend/dashboard`.
2. **Lint** — `npm run lint` (ESLint).
3. **Build** — `npm run build` (compilación TypeScript + optimización Next.js).

### Firmware

1. **Compilar (native)** — `pio test -e native_test` compila y ejecuta GoogleTest en entorno nativo.
2. **Test** — GoogleTest vía PlatformIO.

## Estructura de Workflows

Actualmente existe un único archivo:

```
.github/
└── workflows/
    └── ci.yml              ← CI al pushear o abrir PR contra ramas protegidas
```

Los triggers están limitados a `push` y `pull_request` sobre `develop`, `main`, `story/*` y `subtask/*`.

## Ejecución Local

Cada componente se puede validar de forma independiente antes de abrir un PR:

### Backend

```bash
cd backend/
./gradlew test
```

### Frontend

```bash
cd frontend/dashboard/
npm ci
npm run lint
npm run build
```

### Firmware

```bash
cd firmware/esp32/
pip install platformio
pio test -e native_test
```

## Reglas

1. CI debe pasar **completamente** (los tres jobs verdes) antes de mergear a `develop` o `main`.
2. Las ramas `main` y `develop` están protegidas: no se puede pushear directamente, solo mediante PR con CI verde.
3. Si el pipeline falla, el responsable debe corregirlo antes de solicitar re-revisión.
4. Los workflows se ejecutan contra la rama destino del PR, no contra la rama origen.

---

<div align="center">
  <img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

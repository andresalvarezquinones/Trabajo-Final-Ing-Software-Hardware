# Commit Convention

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC  
**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-05-25  
**Versión:** 1.0
---

## Regla general

Cada mensaje de commit debe seguir esta estructura:

```
<DN> #<número-issue>
<tipo>(<alcance>): <descripción en presente>
[cuerpo opcional]
```

- **header**: incluye obligatoriamente la clave de Jira. En nuestro caso como somos grupo DemandaDeNintendo, la Key sera DN
- **tipo**: indica la naturaleza del cambio (ver sección *Tipos*).
- **alcance**: opcional, indica el módulo afectado (ver seccion *Alcances recomendados*).
- **descripción**: imperativo presente, minúscula, sin punto final.
- **cuerpo**: opcional — explicación adicional del *por qué* y *cómo* del cambio.


### Tipos

| Tipo | Uso |
|---|---|
| `feat` | Nueva funcionalidad para el usuario o el sistema |
| `fix` | Corrección de un bug |
| `docs` | Cambios exclusivos en documentación |
| `refactor` | Cambio en el código que no agrega funcionalidad ni corrige bugs |
| `test` | Adición o corrección de tests |
| `chore` | Cambios en herramientas, configuración, dependencias, CI/CD |
| `style` | Cambios de formato (espacios, punto y coma, etc.) que no afectan el código |
| `perf` | Mejora de rendimiento |

### Alcances recomendados

| Alcance | Módulo |
|---|---|
| `firmware` | Código del ESP32 (PlatformIO, C++) |
| `backend` | Servidor Spring Boot |
| `frontend` | Dashboard Next.js |
| `db` | Migraciones, esquema de base de datos |
| `docs` | Documentación |
| `infra` | Docker, CI/CD, herramientas |
| `api` | Contrato de API |
---

## Ejemplos

### 1. Nueva funcionalidad en el backend

```
DN-42
feat(backend): extend access event types for blocked and timeout

Update POST /api/access-events to accept BLOCKED and TIMEOUT causes.
Firmware handles brute-force and time-window locally.
```

### 2. Corrección en el firmware

```
DN-58
fix(firmware): reset IR pulse counter on door close

Door status change was not clearing the infrared sensor
pulse buffer, causing false alarms after legitimate access.
```

### 3. Documentación de requerimientos

```
DN-12
docs: add functional and non-functional requirements

Covers RF-01 through RF-08 and NF-01 through NF-28.
```


## Reglas adicionales

1. **Un solo cambio por commit** — no mezclar `feat` con `fix` ni cambios no relacionados.
2. **Clave Jira obligatoria** — todo commit debe incluir `KEY-NNN` en el footer.
3. **No commits sin mensaje** — ni `wip`, ni `fix`, ni `cambios`.
4. **Idioma inglés** — el mensaje del commit debe estar en inglés por requerimiento de la consigna.
5. **PRs referencian la historia** — la descripción de la PR debe incluir la clave Jira además de los commits individuales.

---

## Referencias

- [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0-beta.4/)
- GitFlow (documentado en `docs/git-workflow.md`)

---

<div align="center">
  <img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

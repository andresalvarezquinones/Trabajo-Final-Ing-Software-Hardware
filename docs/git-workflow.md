# Git Workflow

**DemandadeNintendo** — Ingeniería de Software · FCEFyN · UNC  
**Proyecto:** Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-05-27  
**Versión:** 1.0

---

## Estructura de Ramas

El repositorio maneja una jerarquía de 4 niveles:

```
main                         ← producción (versiones estables)
 └── develop                 ← integración (estado actual del proyecto)
      └── story/*            ← una por cada historia de usuario (HU)
           └── subtask/*     ← una por cada sub-tarea, por persona
```

| Nivel | Rama | Propósito | ¿Se mergea directo? |
|---|---|---|---|
| 1 | `main` | Código en producción. Solo se actualiza cuando una historia completa está lista y genera una nueva versión | ❌ Solo desde `develop` vía PR |
| 2 | `develop` | Integración continua. Contiene el trabajo de todas las historias terminadas y validadas | ❌ Solo desde `story/*` vía PR |
| 3 | `story/*` | Una por cada historia de usuario del backlog (HU-001, HU-002, etc.). Agrupa todas las sub-tareas de esa historia | ❌ Solo desde `subtask/*` vía PR |
| 4 | `subtask/*` | Una por cada sub-tarea de Jira. **Rama de trabajo individual** — cada persona trabaja en su propia sub-tarea | No |

---

## Convención de Nombres

### `story/<clave-jira>`

```
story/DN-042
story/DN-043
story/DN-044
```

| Parte | Regla |
|---|---|
| `story/` | Prefijo fijo para ramas de historia |
| `<clave-jira>` | Clave del issue en Jira (formato `DN-NNN`) |

> La descripción de la historia vive en **Jira**, no en el nombre de la rama. La rama solo necesita la clave para trazabilidad.

### `subtask/<clave-jira>-<st-nnn>`

```
subtask/DN-042-ST-001
subtask/DN-042-ST-006
subtask/DN-044-ST-021
```

| Parte | Regla |
|---|---|
| `subtask/` | Prefijo fijo para ramas de sub-tarea |
| `<clave-jira>` | Clave del issue de la **historia padre** en Jira |
| `<st-nnn>` | Código de la sub-tarea (ST-001, ST-002, etc.) con numeración única global |

> Cada historia **reinicia su numeración** de sub-tareas desde ST-001:
> - HU-001: ST-001 a ST-010
> - HU-002: ST-001 a ST-007
> - HU-003: ST-001 a ST-007
> 
> Como la rama incluye la clave Jira (`subtask/DN-042-ST-001` vs `subtask/DN-043-ST-001`), no hay conflicto aunque el número ST se repita entre historias.

---

## Flujo de Trabajo

### 1. Iniciar una nueva historia

```bash
# Desde develop actualizado
git checkout develop
git pull

# Crear rama de historia (solo clave Jira, la descripcion esta en Jira)
git checkout -b story/DN-042

# Publicar
git push -u origin story/DN-042
```

### 2. Iniciar una sub-tarea (cada persona)

```bash
# Desde la rama de la historia
git checkout story/DN-042
git pull

# Crear rama de sub-tarea individual
git checkout -b subtask/DN-042-ST-001

# Publicar
git push -u origin subtask/DN-042-ST-001
```

> Cada integrante del equipo trabaja en su propia `subtask/*`. No se comparten ramas de sub-tarea entre personas.

### 3. Desarrollo y commits diarios

Durante el trabajo en la sub-tarea, se commitea normalmente siguiendo la [Commit Convention](commit-convention.md):

```bash
git add .
git commit -m "DN-042
feat(backend): add PinCredential JPA entity

Create entity with hash, salt, active flag and timestamps."
git push
```

### 4. Sub-tarea terminada → merge a la historia

Cuando la sub-tarea está completa, probada y lista:

```bash
# 1. Asegurarse de estar en la sub-tarea
git checkout subtask/DN-042-ST-001

# 2. Traer cambios de la historia (por si alguien más mergeó algo)
git fetch origin
git merge origin/story/DN-042

# 3. Resolver conflictos si los hay, commit, push

# 4. Abrir Pull Request: subtask/DN-042-ST-001 → story/DN-042
```

**Reglas de la PR de sub-tarea → historia:**

- **Revisor:** al menos un compañero del equipo (code review)
- **Merge:** merge commit (preserva el historial de la sub-tarea)
- **Aprobación:** ≥1 approval de otro integrante

### 5. Historia completa → merge a develop

Cuando TODAS las sub-tareas de la historia están mergeadas en `story/*` y la historia está funcionalmente completa:

```bash
# Pull Request: story/DN-042 → develop
```

**Reglas de la PR de historia → develop:**

- **Revisores:** ≥1 approval de otro integrante
- **Merge:** squash merge — comprime TODOS los commits de la story en UN SOLO commit en develop. Así `develop` queda con 1 commit por historia, no uno por sub-tarea.
  > **Nota:** El squash no pierde los commits individuales de cada subtask, esos quedan en la rama `story/*` si después se necesita revisarlos. Es solo para mantener `develop` limpio.
- **Descripción de PR:** debe incluir la clave Jira de la historia y el listado de sub-tareas incluidas

### 6. Release → merge a main

Cuando `develop` tiene un conjunto de historias terminado y se desea generar una nueva versión:

```bash
# Pull Request: develop → main
```

**Reglas de la PR de release:**

- **Revisores:** ≥1 approval de otro integrante
- **Merge:** merge commit con tag semántico
- **Tag:** `v1.0.0`, `v1.1.0`, etc. (semver)
- **Descripción:** incluir el listado de historias incluidas en la release

Post-merge:

```bash
git checkout main
git pull
git tag v1.0.0
git push origin v1.0.0
```

---

## Política de Pull Requests

| Merge | Desde | Hacia | Estrategia | Approvals |
|---|---|---|---|---|
| Sub-tarea → Historia | `subtask/*` | `story/*` | Merge commit | ≥1 |
| Historia → Develop | `story/*` | `develop` | Squash merge | ≥1 |
| Develop → Main | `develop` | `main` | Merge commit + tag | ≥1 |

### Reglas generales

1. **Nadie se mergea su propia PR** — siempre otro integrante aprueba y mergea.
2. **Toda PR debe tener descripción** incluyendo la clave Jira y un resumen del cambio.
3. **Los commits deben seguir la convención** definida en `commit-convention.md`.
4. **Si hay conflictos**, se resuelven en la rama de origen antes del merge.
5. **Las PR a `develop` y `main`** requieren que los tests pasen.
6. **No se pushea directo** a `develop`, `main` ni a ramas `story/*` de otros.

---

## Relación con Jira

| Elemento Git | Elemento Jira |
|---|---|
| `story/DN-042-...` | Historia DN-042 |
| `subtask/DN-042-ST-001-...` | Sub-tarea de DN-042 |
| Commit con `DN-042` en header | Issue DN-042 vinculado |
| PR description con `DN-042` | Issue DN-042 referenciado |

### Trazabilidad

1. **Branch → Jira**: el nombre de la branch incluye la clave Jira.
2. **Commit → Jira**: el header del commit incluye `DN-NNN`.
3. **PR → Jira**: la descripción de la PR referencia la historia.
4. **Merge a develop**: el commit squash de la PR incluye todas las referencias.

De esta forma se puede rastrear cualquier cambio desde el código hasta la historia de usuario y viceversa.

---

## Diagrama

El siguiente diagrama muestra el ciclo completo desde que una sub-tarea se desarrolla hasta que llega a producción.

### Ciclo completo (ejemplo visual)

```
main      ─────●───────────────────────────────────────────● v1.0.0
               ╲                                         ╱
develop    ─────●─────────────────────●──────────────────●─────
                ╲                   ╱ ╲                ╱
                 ╲                 ╱   ╲              ╱
story/DN-042  ────○───────────────●     ○────────────●
                  ▲               ▲     ▲            ▲
                  ╲              ╱       ╲          ╱
                   ╲            ╱         ╲        ╱
subtask/*     ──────○──────○───●           ○──○───●
                    P1      P2             P1   P3
```

---

## Resumen de Reglas

| # | Regla |
|---|---|
| 1 | `main` solo recibe merges desde `develop` vía PR con tag de versión |
| 2 | `develop` solo recibe merges desde `story/*` vía PR con squash |
| 3 | `story/*` solo recibe merges desde `subtask/*` vía PR con merge commit |
| 4 | Cada persona trabaja en su propia `subtask/*` — intransferible |
| 5 | Toda PR requiere al menos un revisor distinto del autor |
| 6 | Toda PR requiere ≥1 approval de otro integrante |
| 7 | Toda branch incluye clave Jira en el nombre |
| 8 | Todo commit incluye clave Jira en el header (primera línea) |
| 9 | No se pushea directo a `develop`, `main` ni ramas ajenas |
| 10 | Merge a `main` genera tag semántico (`v1.0.0`, `v1.1.0`, etc.) |

---

<div align="center">
  <img src="./logoDemandaNintendo.png" width="180" alt="DemandadeNintendo" />
  <br />
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

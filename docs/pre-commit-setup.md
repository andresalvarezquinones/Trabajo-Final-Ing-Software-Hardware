# Guía de Instalación — Pre-commit Hooks

**Proyecto:** DemandaDeNintendo — Sistema de Monitoreo de Depósito de Farmacia  
**Fecha:** 2026-06-03  
**Versión:** 1.0

---

## ¿Qué es esto?

El proyecto tiene **tres hooks** que corren en momentos distintos del flujo de Git:

| Hook | Cuándo corre | Qué hace |
|---|---|---|
| **pre-commit** | Antes de `git commit` | **Arregla formato** automáticamente + **SpotBugs** detecta bugs |
| **commit-msg** | Después de escribir el mensaje | **Valida** que el mensaje siga la convención (`DN-XXX`, `type(scope): description`) |
| **pre-push** | Antes de `git push` | Corre **tests solo de los módulos que cambiaron** antes de subir al remoto |

**Solo SpotBugs y el formato del mensaje te bloquean.** Todo lo demás se arregla automáticamente.

---

## Requisitos previos

Asegurate de tener instalado:

| Herramienta | ¿Para qué? | Comando de verificación |
|---|---|---|
| `clang-format` | Formatear código C++ | `clang-format --version` |
| Node.js + npm | Prettier y ESLint | `node --version && npm --version` |
| Java 21 + Gradle | Compilar backend | `java -version && ./gradlew --version` |

### Instalar clang-format (si no lo tenés)

```bash
sudo apt update && sudo apt install -y clang-format
```

---

## Instalación de los hooks

### 1. Clonar o actualizar el repo

```bash
git pull origin development
```

### 2. Instalar los hooks

En la raíz del proyecto, corré:

```bash
./scripts/install-hooks.sh
```

Esto crea automáticamente:
- `.git/hooks/pre-commit` → revisa formato antes de commit
- `.git/hooks/commit-msg` → valida el mensaje de commit
- `.git/hooks/pre-push` → corre todos los tests antes de push

> **Importante:** si ya tenés los hooks instalados de antes, volvé a correr `./scripts/install-hooks.sh` para que se registren los nuevos `commit-msg` y `pre-push`.

### 3. Verificar que quedó instalado

```bash
cat .git/hooks/pre-commit | head -5
```

Deberías ver algo como:
```
#!/usr/bin/env bash
# Hook pre-commit — ejecuta linters antes de cada commit
```

---

## Uso diario

### Flujo normal de trabajo

```bash
# 1. Editás archivos normalmente
# 2. Los guardás (Ctrl+S)

# 3. Preparás para commit
git add <archivos>

# 4. Intentás commit
git commit -m "DN-xxx tipo(scope): descripción"

# Los hooks corren automáticamente en secuencia:
#
# [pre-commit]
#   → Spotless arregla el formato Java (SOLO)
#   → Prettier arregla el formato frontend (SOLO)
#   → clang-format arregla el formato firmware (SOLO)
#   → SpotBugs revisa bugs...
#
# [commit-msg]
#   → Valida que el mensaje tenga DN-XXX
#   → Valida formato: type(scope): description
#
# Si SpotBugs NO encuentra bugs Y el mensaje es válido:
# ✅ Commit exitoso (ya está todo formateado)
#
# Si SpotBugs encuentra bugs:
# ❌ "BUILD FAILED — SpotBugs found X bugs"
#    Abrí backend/build/reports/spotbugs/html.html para ver los detalles
#
# Si el mensaje está mal:
# ❌ "ERROR: Commit message must include a Jira key 'DN-XXX'"
# ❌ "ERROR: Commit message must contain a valid conventional commit line."
#
# 5. Arreglás lo que falló (bugs o mensaje)
#
# 6. Volvés a hacer git add y commit
git add <archivos>
git commit -m "DN-xxx tipo(scope): descripción"

# ✅ Ahora pasa todo
```

### Pre-push: antes de subir al remoto

Cuando hacés `git push`, corre el pre-push:

```bash
git push origin story/DN-xxx

# [pre-push] — solo testea los módulos que modificaste:
#   → Si cambiaste backend/     → ./gradlew test
#   → Si cambiaste frontend/    → npm run lint + npm run build
#   → Si cambiaste firmware/    → pio test -e native_test
#   → Si no cambió nada de eso   → saltea tests, push directo
#
# Si todo pasa:
# ✅ Push enviado al remoto
#
# Si falla algún test:
# ❌ Push CANCELA. Arreglás, commiteás, y volvés a intentar.
```

> **Nota:** El pre-push detecta automáticamente qué módulos cambiaron en los commits que se van a pushear. Si no tenés `node_modules` o `pio` instalado pero **no tocaste** ese módulo, el push pasa igual.

### Verificar formato y bugs sin commitear

Si querés revisar antes de intentar el commit:

```bash
# Backend (formato + bugs)
cd backend && ./gradlew spotlessCheck spotbugsMain

# Frontend
cd frontend/dashboard && npx prettier --check .

# Firmware
cd firmware/esp32 && find src include -name "*.cpp" -o -name "*.hpp" -o -name "*.h" | xargs clang-format --style=file --dry-run
```

---

## Solución de problemas

### "clang-format: command not found"

Instalalo:
```bash
sudo apt install -y clang-format
```

### "npx prettier --write ." tarda mucho

Normal la primera vez. Las siguientes solo revisa archivos modificados. O usá:
```bash
npx prettier --write "src/**/*.{ts,tsx}"
```

### El hook no corre

Verificá que existe:
```bash
ls -la .git/hooks/pre-commit
```

Si no existe, reinstalalo:
```bash
./scripts/install-hooks.sh
```

### "BUILD FAILED" en Spotless pero no sé qué archivo

Corré con más info:
```bash
cd backend && ./gradlew spotlessCheck --info
```

---

## Estructura de archivos relevantes

```
sof-eng-2026-demandadenintendo/
├── .pre-commit-config.yaml          # Configuración de hooks (referencia)
├── scripts/
│   ├── install-hooks.sh             # Script de instalación
│   ├── commit-msg.sh                # Valida formato del mensaje de commit
│   ├── pre-commit-spotless.sh       # Backend linter
│   ├── pre-commit-prettier.sh       # Frontend linter
│   ├── pre-commit-clang-format.sh   # Firmware linter
│   └── pre-push.sh                  # Tests completos antes de push
├── backend/
│   ├── build.gradle.kts             # Spotless + SpotBugs configurados
│   └── config/spotbugs-exclude.xml  # Exclusiones de falsos positivos
├── frontend/dashboard/
│   ├── .prettierrc                   # Configuración de Prettier
│   └── eslint.config.mjs            # ESLint + Prettier integrados
└── firmware/esp32/
    └── .clang-format                  # Configuración Allman
```

---

## Reglas de formato por componente

### Backend (Google Java Format)

| Aspecto | Valor |
|---|---|
| Indentación | 2 espacios |
| Llaves | Misma línea (K&R) |
| Ancho máximo | 100 caracteres |
| Imports | Ordenados por grupo (java, jakarta, org, com) |

### Frontend (Prettier)

| Aspecto | Valor |
|---|---|
| Indentación | 2 espacios |
| Comillas | Dobles |
| Punto y coma | Sí |
| Ancho máximo | 100 caracteres |
| Trailing comma | ES5 |

### Firmware (clang-format Allman)

| Aspecto | Valor |
|---|---|
| Indentación | 4 espacios |
| Llaves | Línea nueva (Allman) |
| Ancho máximo | 120 caracteres |
| Punteros | Alineados a la izquierda (`String* ptr`) |

---

<div align="center">
  <strong>DemandadeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

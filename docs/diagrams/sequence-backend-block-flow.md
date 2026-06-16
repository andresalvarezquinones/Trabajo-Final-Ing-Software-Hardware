```mermaid
---
title: HU-002 — Brute Force Block & Admin Unblock (ST-001–ST-003)
---
sequenceDiagram
    participant F as Firmware (ESP32)
    participant AEC as AccessEventController
    participant PSC as PinStatusController
    participant PS as PinService
    participant BS as BlockService
    participant SCS as SecurityConfigService
    participant DB as Database

    Note over F: 5 failed PIN attempts in 45s window (local tracking)

    F->>AEC: POST /api/access-events { method: PIN, success: false, cause: BLOCKED }
    AEC->>PS: recordAccessEvent(PIN, false, "BLOCKED")
    PS->>DB: save(AccessEvent)
    DB-->>PS: AccessEvent(id=1)
    PS-->>AEC: AccessEventResponse
    AEC->>SCS: getConfig()
    SCS-->>AEC: SecurityConfig(blockMinutes=15)
    AEC->>BS: createBlock("BLOCKED", 15)
    BS->>DB: save(BlockEvent)
    DB-->>BS: BlockEvent(id=1)
    AEC-->>F: 201 { data: { eventId: 1, ... } }

    Note over F: Blocks locally: LED rojo fijo, ignora teclado, timer 15 min

    loop Every 5s while blocked
        F->>PSC: GET /api/pin/status
        PSC->>BS: getBlockStatus()
        BS->>DB: findByActiveTrue()
        DB-->>BS: BlockEvent(active=true, startTime=..., durationMinutes=15)
        alt Remaining time > 0
            BS-->>PSC: BlockStatusResponse(blocked=true, remainingSeconds=840, blockedAt=...)
            PSC-->>F: 200 { data: { blocked: true, remainingSeconds: 840, ... } }
            Note over F: Stays blocked, continues polling
        else Time expired (> 15 min)
            BS-->>PSC: BlockStatusResponse(blocked=false, remainingSeconds=0, blockedAt=null)
            PSC-->>F: 200 { data: { blocked: false, remainingSeconds: 0 } }
            Note over F: Unblocks locally: LED normal, accepts input
        end
    end

    Note over PSC: — OR Admin unblocks from frontend —

    alt Admin unblock (via frontend)
        Note over PSC: POST /api/pin/unblock (from dashboard)
        PSC->>PS: recordAccessEvent(PIN, false, "UNBLOCKED")
        PS->>DB: save(AccessEvent)
        PSC->>BS: closeActiveBlock()
        BS->>DB: findByActiveTrue() → set active=false, cause=UNBLOCKED
        PSC-->>Frontend: 200 { data: { unblockedAt: ... } }

        Note over F: Next poll (5s max) sees blocked: false → unblocks locally
    end
```

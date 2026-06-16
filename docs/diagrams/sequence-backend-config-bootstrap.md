```mermaid
---
title: HU-002 — Firmware Boot: Config Bootstrap (ST-004)
---
sequenceDiagram
    participant F as Firmware (ESP32)
    participant SCC as SecurityConfigController
    participant SCS as SecurityConfigService
    participant DB as Database

    Note over F: ESP32 boots / restarts
    F->>SCC: GET /api/security/config
    SCC->>SCS: getConfig()
    SCS->>DB: findById(1)
    DB-->>SCS: SecurityConfig(id=1, maxAttempts=5, ...)
    SCS-->>SCC: SecurityConfig
    SCC-->>F: 200 { data: { maxAttempts: 5, windowSeconds: 45, blockMinutes: 15, postPinWindowSeconds: 30 } }

    Note over F: Stores params in NVS (Preferences)
    Note over F: Falls back to hardcoded defaults if network unavailable
```

```mermaid
---
title: HU-002 Backend — Block & Config (ST-001–004)
---
classDiagram
    class BlockEvent {
        +Integer id
        +Instant startTime
        +int durationMinutes
        +boolean active
        +String cause
    }

    class BlockEventRepository {
        +findByActiveTrue() Optional~BlockEvent~
    }

    class BlockService {
        +createBlock(cause, durationMinutes) BlockEvent
        +closeActiveBlock() void
        +getBlockStatus() BlockStatusResponse
    }

    class BlockStatusResponse {
        +boolean blocked
        +long remainingSeconds
        +Instant blockedAt
    }

    class UnblockResponse {
        +Instant unblockedAt
    }

    class PinStatusController {
        +getStatus() ResponseEntity
        +unblock() ResponseEntity
    }

    class SecurityConfig {
        +Integer id
        +int maxAttempts
        +int windowSeconds
        +int blockMinutes
        +int postPinWindowSeconds
    }

    class SecurityConfigRepository {
        +findById(id) Optional~SecurityConfig~
    }

    class SecurityConfigService {
        +getConfig() SecurityConfig
        +updateConfig(maxAttempts, windowSeconds, blockMinutes, postPinWindowSeconds) SecurityConfig
    }

    class SecurityConfigController {
        +getConfig() ResponseEntity
        +updateConfig(request) ResponseEntity
    }

    class SecurityConfigRequest {
        +int maxAttempts
        +int windowSeconds
        +int blockMinutes
        +int postPinWindowSeconds
    }

    BlockService --> BlockEventRepository
    BlockService --> BlockStatusResponse
    BlockService --> UnblockResponse
    PinStatusController --> BlockService
    PinStatusController --> PinService
    SecurityConfigService --> SecurityConfigRepository
    SecurityConfigController --> SecurityConfigService
    SecurityConfigController --> SecurityConfigRequest
```

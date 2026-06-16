# Tests Nuevos Implementados — DemandaDeNintendo

**Fecha:** 2026-06-15  
**Sprint/Contexto:** HU-001 a HU-005 — Backend + Firmware

---

## Backend — Services

### `backend/src/test/java/com/iot/services/PinServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios del servicio de negocio `PinService`

| # | Test | Qué verifica |
|---|---|---|
| 1 | `getActivePin_returnsPinWhenExists()` | Devuelve `Optional<PinCurrentResponse>` con pin y updatedAt |
| 2 | `getActivePin_returnsEmptyWhenNone()` | Devuelve `Optional.empty()` cuando no hay PIN activo |
| 3 | `recordAccessEvent_savesEventWithCorrectFields()` | Persiste evento con campos correctos |
| 4 | `recordAccessEvent_setsCauseNullWhenSuccessTrue()` | Verifica cause=null cuando success=true |
| 5 | `recordAccessEvent_ignoresFirmwareTimestamp()` | Verifica createdAt=null antes de save (server-side timestamp) |

---

### `backend/src/test/java/com/iot/services/BlockServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `BlockService` (HU-002 — bloqueo por fuerza bruta)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `createBlock_savesNewBlockWhenNoActiveBlock()` | Crea un block event si no hay uno activo |
| 2 | `createBlock_deactivatesPreviousActiveBlock()` | Desactiva el block anterior antes de crear uno nuevo |
| 3 | `closeActiveBlock_setsInactiveAndCauseUnblocked()` | Cierra el bloqueo activo con causa UNBLOCKED |
| 4 | `closeActiveBlock_doesNothingWhenNoActiveBlock()` | No falla si no hay bloqueo activo |
| 5 | `getBlockStatus_returnsNotBlockedWhenNoActiveBlock()` | Devuelve no bloqueado sin eventos |
| 6 | `getBlockStatus_returnsBlockedWithRemainingTime()` | Devuelve bloqueado con tiempo restante |
| 7 | `getBlockStatus_returnsNotBlockedWhenTimeExpired()` | Devuelve no bloqueado si expiró el tiempo |

---

### `backend/src/test/java/com/iot/services/AccessEventServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `AccessEventService` (HU-003 — listado con paginación y filtro)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `returnsAllEventsWhenFilterIsNull()` | Sin filtro devuelve todos los eventos |
| 2 | `returnsOnlySuccessfulEventsWhenFilterIsTrue()` | Filtro success=true |
| 3 | `returnsOnlyFailedEventsWhenFilterIsFalse()` | Filtro success=false |
| 4 | `preservesPaginationMetadata()` | La paginación se mantiene correctamente |
| 5 | `returnsEmptyPageWhenNoEvents()` | Página vacía cuando no hay eventos |
| 6 | `mapsEntityToResponseCorrectly()` | Mapeo correcto de entidad a DTO |

---

### `backend/src/test/java/com/iot/services/RfidValidationServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `RfidValidationService` (HU-005 — validación de tarjetas RFID)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `validate_returnsAuthorizedTrueWhenCardExistsAndActive()` | Tarjeta activa → authorized=true |
| 2 | `validate_returnsAuthorizedFalseWhenCardIsInactive()` | Tarjeta inactiva → authorized=false |
| 3 | `validate_returnsAuthorizedFalseWhenCardNotFound()` | UID no encontrado → authorized=false |

---

### `backend/src/test/java/com/iot/services/RfidCardServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `RfidCardService` (HU-005 — CRUD de tarjetas RFID)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `getCards_returnsPaginatedList()` | Listado paginado de tarjetas |
| 2 | `getCards_returnsEmptyPageWhenNoCards()` | Página vacía cuando no hay tarjetas |
| 3 | `createCard_createsAndReturnsCard()` | Crea tarjeta y devuelve respuesta |
| 4 | `createCard_throwsDuplicateUidExceptionWhenUidExists()` | UID duplicado → 409 |
| 5 | `deactivateCard_setsActiveToFalse()` | Soft delete → active=false |
| 6 | `deactivateCard_throwsNotFoundExceptionWhenUidNotFound()` | UID inexistente → 404 |

---

### `backend/src/test/java/com/iot/services/IrEventServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `IrEventService` (HU-006 — sensor infrarrojo + HU-007 integración)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `processEvent_returnsResponseWithId()` | Crea evento y devuelve `IrEventResponse` con id y timestamp |
| 2 | `processEvent_createsAlarmWhenPulseCountExceedsThreshold()` | pulseCount >= 3 → llama `AlarmEventService.createAlarm()` |
| 3 | `processEvent_doesNotCreateAlarmWhenBelowThreshold()` | pulseCount < 3 → no crea alarma |
| 4 | `processEvent_setsCorrectDefaults()` | doorOpen=false, alertType=ALARM, cause descriptiva |

---

### `backend/src/test/java/com/iot/services/AlarmEventServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests unitarios de `AlarmEventService` (HU-007 — alarmas)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `createsAndReturnsActiveAlarmAndNotifies()` | Crea alarma activa y dispara `NotificationService.notifyAlarm()` |
| 2 | `returnsAllAlarmsWhenCauseIsNull()` | Sin filtro devuelve todas |
| 3 | `filtersAlarmsByCause()` | Filtro por causa específica |
| 4 | `returnsEmptyPageWhenNoAlarms()` | Sin alarmas → página vacía |
| 5 | `dismissAlarm_deactivatesAndRecordsDismissedBy()` | Desactiva alarma con dismissedAt y dismissedBy |
| 6 | `dismissAlarm_throwsNotFoundWhenIdMissing()` | ID inexistente → 404 |
| 7 | `dismissAlarm_throwsAlreadyInactiveWhenAlreadyInactive()` | Alarma ya inactiva → 409 |

---

### `backend/src/test/java/com/iot/services/NotificationServiceTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `NotificationService` (DN-096 — strategy pattern)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `notifyAlarm_delegatesToStrategy()` | Delega a la estrategia activa |

---

### `backend/src/test/java/com/iot/services/ConsoleNotificationStrategyTest.java`

**Framework:** JUnit 5  
**Propósito:** Tests de `ConsoleNotificationStrategy` (DN-096 — default)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `sendAlarmNotification_logsWithoutError()` | Loggea sin tirar excepción |

---

### `backend/src/test/java/com/iot/services/EmailNotificationStrategyTest.java`

**Framework:** JUnit 5  
**Propósito:** Tests de `EmailNotificationStrategy` (DN-096 — stub EMAIL)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `sendAlarmNotification_logsWithoutError()` | Loggea sin tirar excepción |

---

### `backend/src/test/java/com/iot/services/SmsNotificationStrategyTest.java`

**Framework:** JUnit 5  
**Propósito:** Tests de `SmsNotificationStrategy` (DN-096 — stub SMS)

| # | Test | Qué verifica |
|---|---|---|
| 1 | `sendAlarmNotification_logsWithoutError()` | Loggea sin tirar excepción |

---

## Backend — Controllers

### `backend/src/test/java/com/iot/web/PinControllerTest.java`

| # | Test |
|---|---|
| 1 | `returnPinWhenActivePinExists()` |
| 2 | `return404WithErrorBodyWhenNoActivePin()` |
| 3 | `changePinReturns200WithUpdatedAt()` |
| 4 | `changePinRejectsMissingOldPin()` |
| 5 | `changePinRejectsMissingNewPin()` |
| 6 | `changePinRejectsMissingConfirmPin()` |
| 7 | `changePinReturns400WhenNewPinInvalid()` |
| 8 | `changePinReturns400WhenConfirmMismatch()` |
| 9 | `changePinReturns422WhenOldPinWrong()` |
| 10 | `changePinReturns404WhenNoActivePin()` |

---

### `backend/src/test/java/com/iot/web/AccessEventControllerTest.java`

| # | Test |
|---|---|
| 1 | `acceptAccessGrantedEvent()` |
| 2 | `acceptAccessDeniedEventWithCause()` |
| 3 | `rejectMissingMethod()` |
| 4 | `rejectMissingSuccess()` |
| 5 | `rejectCauseMissingOnFailure()` |
| 6 | `rejectCausePresentOnSuccess()` |
| 7 | `rejectInvalidCauseValue()` |
| 8 | `rejectUnsupportedMethod()` |
| 9 | `rejectEmptyBody()` |
| 10 | `returnsAllEventsWithPagination()` |
| 11 | `filtersBySuccess()` |
| 12 | `filtersByFailure()` |
| 13 | `respectsPaginationParams()` |
| 14 | `returnsEmptyListWhenNoEvents()` |

---

### `backend/src/test/java/com/iot/web/PinStatusControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `PinStatusController` (HU-002 — estado del PIN y desbloqueo)

| # | Test |
|---|---|
| 1 | `getStatus_returnsNotBlocked()` |
| 2 | `getStatus_returnsBlockedWithRemainingTime()` |
| 3 | `unblock_returnsOkWithTimestamp()` |

---

### `backend/src/test/java/com/iot/web/SecurityConfigControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `SecurityConfigController` (HU-002 — configuración de seguridad)

| # | Test |
|---|---|
| 1 | `getConfig_returnsDefaults()` |
| 2 | `updateConfig_returnsUpdatedValues()` |
| 3 | `rejectMaxAttemptsBelowMin()` |
| 4 | `rejectPostPinWindowBelowMin()` |

---

### `backend/src/test/java/com/iot/web/RfidCardControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `RfidCardController` (HU-005 — CRUD de tarjetas RFID)

| # | Test |
|---|---|
| 1 | `getCards_returnsPaginatedList()` |
| 2 | `getCards_returnsEmptyList()` |
| 3 | `getCards_respectsPaginationParams()` |
| 4 | `createCard_returns201()` |
| 5 | `createCard_returns400WhenUidIsBlank()` |
| 6 | `createCard_returns400WhenAliasIsBlank()` |
| 7 | `createCard_returns409WhenUidExists()` |
| 8 | `deactivateCard_returns200()` |
| 9 | `deactivateCard_returns404WhenUidNotFound()` |

---

### `backend/src/test/java/com/iot/web/IrEventControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `IrEventController` (HU-006 — endpoint sensor infrarrojo)

| # | Test |
|---|---|
| 1 | `reportIrEvent_returns201WithEventId()` |
| 2 | `reportIrEvent_returns400WhenSensorIdIsBlank()` |

---

### `backend/src/test/java/com/iot/web/AlarmControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `AlarmController` (HU-007 — endpoint de alarmas)

| # | Test |
|---|---|
| 1 | `getAlarms_returns200WithPagination()` |
| 2 | `getAlarms_returns200WithCauseFilter()` |
| 3 | `getAlarms_returns400WhenInvalidCause()` |
| 4 | `dismissAlarm_returns200()` |
| 5 | `dismissAlarm_returns404WhenNotFound()` |
| 6 | `dismissAlarm_returns409WhenAlreadyInactive()` |

---

### `backend/src/test/java/com/iot/web/RfidValidationControllerTest.java`

**Framework:** JUnit 5 + MockitoExtension  
**Propósito:** Tests de `RfidValidationController` (HU-005 — validación en tiempo real)

| # | Test |
|---|---|
| 1 | `validate_returns200WithAuthorizedTrue()` |
| 2 | `validate_returns200WithAuthorizedFalse()` |
| 3 | `validate_returns400WhenUidIsBlank()` |

---

### `backend/src/test/java/com/iot/LiquibaseChangelogTest.java`

**Framework:** JUnit 5 + `@SpringBootTest`  
**Propósito:** Tests de integración que verifican que Liquibase ejecutó los changesets correctamente

| # | Test |
|---|---|
| 1 | `allExpectedTablesExist()` |
| 2 | `defaultPinIsInserted()` |
| 3 | `defaultSecurityConfigIsInserted()` |
| 4 | `sensorReadingsTableIsDropped()` |

---

### `backend/src/test/java/com/iot/IotApplicationTests.java`

| # | Test |
|---|---|
| 1 | `contextLoads()` |

---

## Firmware — GoogleTest

### `firmware/esp32/test/test_state_machine.cpp`

**Propósito:** Tests de la máquina de estados del portón PIN (HU-001 + HU-002)

| # | Test | Fixture |
|---|---|---|
| 1 | `Locked_ValidPin_TransitionsToPinOk` | StateTestFixture |
| 2 | `Locked_WrongPin_ShowsFailure` | StateTestFixture |
| 3 | `Locked_Lockout_TransitionsToBlocked` | StateTestFixture |
| 4 | `Locked_ForcedDoor_TriggersAlarm` | StateTestFixture |
| 5 | `DoorOpens_TransitionsToUnlocked` | PinOkStateSuite |
| 6 | `WindowExpires_TransitionsToLocked` | PinOkStateSuite |
| 7 | `TimerExpires_TransitionsToLocked` | BlockedStateSuite |
| 8 | `ForcedDoor_TriggersAlarm` | BlockedStateSuite |
| 9 | `ValidPin_ClearsAlarm_ToPinOkState` | AlarmStateSuite |
| 10 | `ValidPinWhileBlocked_ToBlockedState` | AlarmStateSuite |
| 11 | `WrongPin_ShowsFailure` | AlarmStateSuite |

---

### `firmware/esp32/test/test_rfid_state_machine.cpp`

**Propósito:** Tests de la máquina de estados RFID (HU-004)

| # | Test | Fixture |
|---|---|---|
| 1 | `Idle_CardValid_TimeWindow` | RfidStateTestFixture |
| 2 | `Idle_CardInvalid_StaysIdle` | RfidStateTestFixture |
| 3 | `TimeWindow_DoorOpen_OpenPhase1` | TimeWindowSuite |
| 4 | `TimeWindow_Timeout_Locked` | TimeWindowSuite |
| 5 | `OpenPhase1_3minPassed_OpenPhase2` | OpenPhase1Suite |
| 6 | `OpenPhase1_CardRetapped_Locked` | OpenPhase1Suite |
| 7 | `OpenPhase2_4minPassed_Locked` | OpenPhase2Suite |
| 8 | `Locked_BuzzerOff` | LockedSuite |

---

## Comandos para ejecutar tests

```bash
# Backend — todos los tests
cd backend && ./gradlew test

# Backend — solo servicios
./gradlew test --tests "com.iot.services.*"

# Backend — solo controllers
./gradlew test --tests "com.iot.web.*"

# Backend — test específico
./gradlew test --tests "com.iot.services.RfidValidationServiceTest.validate_returnsAuthorizedTrueWhenCardExistsAndActive"

# Firmware — tests nativos
cd firmware/esp32 && pio test -e native_test
```

---

## Tests pendientes (por implementar)

### Backend
- [ ] **Tests de repositorio con H2** (`@DataJpaTest`)
  - `RfidCardRepository` operaciones CRUD
  - `AccessEventRepository` filtros y paginación
  - `BlockEventRepository` consulta de bloqueo activo
- [ ] **Tests de integración completos** (`@SpringBootTest`)
  - Flujo completo POST /api/rfid/validate con H2
  - Flujo PUT /api/pin/change con validación de PIN antiguo

### Firmware
- [ ] Tests de `PinEntry` (addDigit, deleteLast, validate, reset)
- [ ] Tests de `PinStorage` (save/load NVS)
- [ ] Tests de `ApiClient` (JSON parsing, backoff, retry queue)
- [ ] Tests de `Keyboard` (debounce, matrix scan)
- [ ] Tests de `LedController` (blink timing)
- [ ] Tests de `MagneticSensor` (debounce, transitions)

---

<div align="center">
  <strong>DemandaDeNintendo</strong>
  <br />
  Ingeniería de Software · FCEFyN · UNC
</div>

package com.iot.services;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.PinCredential;
import com.iot.repositories.AccessEventRepository;
import com.iot.repositories.PinCredentialRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PinSecurityServiceTest {

  @Mock private PinCredentialRepository pinCredentialRepository;
  @Mock private AccessEventRepository accessEventRepository;

  @InjectMocks private PinSecurityService pinSecurityService;

  // ─── Helper: create a PIN credential with specific dates ──────────────────

  private PinCredential pinChangedDaysAgo(int daysAgo) {
    Instant updatedAt = Instant.now().minusSeconds(daysAgo * 86400L);
    return PinCredential.builder()
        .id(1)
        .pin("1234")
        .active(true)
        .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
        .updatedAt(updatedAt)
        .build();
  }

  // ─── Test 1: no active PIN configured ─────────────────────────────────────

  @Test
  void testNoActivePin() {
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> pinSecurityService.analyze());
  }

  // ─── Test 2: secure PIN (≤ 15 days) ───────────────────────────────────────

  @Test
  void testSecurePin() {
    PinCredential pin = pinChangedDaysAgo(10);
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins())
        .thenReturn(
            List.of(
                PinCredential.builder()
                    .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                    .updatedAt(Instant.parse("2026-01-21T00:00:00Z"))
                    .build(),
                PinCredential.builder()
                    .createdAt(Instant.parse("2026-02-01T00:00:00Z"))
                    .updatedAt(Instant.parse("2026-02-21T00:00:00Z"))
                    .build()));
    when(pinCredentialRepository.count()).thenReturn(5L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(42L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals("1234", result.getCurrentPin());
    assertEquals(10, result.getDaysSinceChange());
    assertEquals(20.0, result.getAverageLifespanDays());
    assertEquals(4, result.getTotalPinChanges());
    assertEquals(42, result.getAccessCountSinceChange());
    assertEquals("Seguro", result.getStatus());
    assertEquals("PIN saludable", result.getRecommendation());
    assertNotNull(result.getNextChangeDate());
  }

  // ─── Test 3: warning PIN (16-30 days) ──────────────────────────────────

  @Test
  void testWarningPin() {
    PinCredential pin = pinChangedDaysAgo(25);
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins())
        .thenReturn(
            List.of(
                PinCredential.builder()
                    .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                    .updatedAt(Instant.parse("2026-01-21T00:00:00Z"))
                    .build()));
    when(pinCredentialRepository.count()).thenReturn(5L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(100L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals(25, result.getDaysSinceChange());
    assertEquals("Advertencia", result.getStatus());
    assertEquals("Cambiar PIN recomendado", result.getRecommendation());
  }

  @Test
  void testCriticalPin() {
    PinCredential pin = pinChangedDaysAgo(45);
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins())
        .thenReturn(
            List.of(
                PinCredential.builder()
                    .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                    .updatedAt(Instant.parse("2026-01-21T00:00:00Z"))
                    .build()));
    when(pinCredentialRepository.count()).thenReturn(5L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(200L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals(45, result.getDaysSinceChange());
    assertEquals("Crítico", result.getStatus());
    assertEquals("Cambio de PIN obligatorio", result.getRecommendation());
  }

  @Test
  void testNoHistoricalData() {
    PinCredential pin = pinChangedDaysAgo(5);
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins()).thenReturn(List.of());
    when(pinCredentialRepository.count()).thenReturn(1L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(0L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals(0.0, result.getAverageLifespanDays());
    assertEquals(0, result.getTotalPinChanges());
    assertEquals(0, result.getAccessCountSinceChange());
    assertEquals("Seguro", result.getStatus());
  }

  @Test
  void testFirstPin() {
    PinCredential pin = pinChangedDaysAgo(20);
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins()).thenReturn(List.of());
    when(pinCredentialRepository.count()).thenReturn(1L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(10L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals(20, result.getDaysSinceChange());
    assertEquals(0, result.getTotalPinChanges()); // 1 - 1 = 0, clamped to 0
    assertEquals("Advertencia", result.getStatus());
  }

  @Test
  void testNextChangeDateCalculation() {
    Instant updatedAt = Instant.parse("2026-06-01T00:00:00Z");
    PinCredential pin =
        PinCredential.builder()
            .id(1)
            .pin("5678")
            .active(true)
            .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
            .updatedAt(updatedAt)
            .build();

    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(pin));
    when(pinCredentialRepository.findInactivePins())
        .thenReturn(
            List.of(
                PinCredential.builder()
                    .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                    .updatedAt(Instant.parse("2026-01-16T00:00:00Z"))
                    .build()));
    when(pinCredentialRepository.count()).thenReturn(3L);
    when(accessEventRepository.countSuccessesSince(any())).thenReturn(50L);

    PinLifespanResponse result = pinSecurityService.analyze();

    assertEquals("2026-07-01T00:00:00Z", result.getNextChangeDate());
  }
}

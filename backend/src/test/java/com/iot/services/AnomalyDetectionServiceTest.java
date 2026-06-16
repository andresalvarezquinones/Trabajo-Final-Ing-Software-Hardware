package com.iot.services;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.enums.AccessMethod;
import com.iot.repositories.AccessEventRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnomalyDetectionServiceTest {

  @Mock private AccessEventRepository accessEventRepository;

  @InjectMocks private AnomalyDetectionService anomalyDetectionService;

  // ─── Test 1: normal pattern ────────────────────────────────────────────────

  @Test
  void testNormalPattern() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(2L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(1L, 2L, 3L, 2L, 1L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals("PIN", result.getMethod());
    assertEquals(2, result.getCurrentIntervalFailures());
    assertEquals("Normal", result.getClassification());
    assertFalse(result.isAnomaly());
    assertEquals("Patrón de accesos PIN normal", result.getRecommendation());
  }

  // ─── Test 2: anomaly detected for PIN ────────────────────────────────────

  @Test
  void testAnomalyDetectedForPin() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(15L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(1L, 2L, 3L, 2L, 1L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals("PIN", result.getMethod());
    assertEquals(15, result.getCurrentIntervalFailures());
    assertEquals("Anomalía", result.getClassification());
    assertTrue(result.isAnomaly());
    assertEquals("Alerta: posible ataque de fuerza bruta en PIN", result.getRecommendation());
  }

  // ─── Test 3: anomaly detected for RFID ───────────────────────────────────

  @Test
  void testAnomalyDetectedForRfid() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(10L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(1L, 2L, 1L, 2L, 1L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.RFID, 15);

    assertEquals("RFID", result.getMethod());
    assertEquals("Anomalía", result.getClassification());
    assertEquals("Alerta: posible intento de clonado de tarjetas RFID", result.getRecommendation());
  }

  // ─── Test 4: suspicious pattern ──────────────────────────────────────────

  @Test
  void testSuspiciousPattern() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(7L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(0L, 5L, 0L, 5L, 0L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals("Sospechoso", result.getClassification());
    assertFalse(result.isAnomaly());
    assertEquals("Revisar actividad inusual en PIN", result.getRecommendation());
  }

  // ─── Test 5: insufficient historical data ─────────────────────────────────

  @Test
  void testInsufficientHistoricalData() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(5L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(1L, 2L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.RFID, 15);

    assertEquals(99.0, result.getScore());
    assertEquals("Anomalía", result.getClassification());
    assertTrue(result.isAnomaly());
    assertEquals("Alerta: posible intento de clonado de tarjetas RFID", result.getRecommendation());
  }

  // ─── Test 6: zero failures ───────────────────────────────────────────────

  @Test
  void testZeroFailures() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(0L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(0L, 10L, 0L, 10L, 0L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals(0, result.getCurrentIntervalFailures());
    assertEquals("Normal", result.getClassification());
    assertFalse(result.isAnomaly());
  }

  // ─── Test 7: zero historical data ──────────────────────────────────────────

  @Test
  void testZeroHistoricalData() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(5L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of());

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals(99.0, result.getScore());
    assertEquals(0.0, result.getHistoricalMean());
    assertEquals(0.0, result.getHistoricalStdDev());
    assertEquals("Anomalía", result.getClassification());
    assertTrue(result.isAnomaly());
  }

  // ─── Test 8: constant historical pattern (stdDev = 0) with anomaly ─────────

  @Test
  void testConstantHistoricalPatternWithAnomaly() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(20L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(3L, 3L, 3L, 3L, 3L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals(20, result.getCurrentIntervalFailures());
    assertEquals(3.0, result.getHistoricalMean());
    assertEquals(0.0, result.getHistoricalStdDev());
    assertEquals(99.0, result.getScore());
    assertEquals("Anomalía", result.getClassification());
    assertTrue(result.isAnomaly());
    assertEquals("Alerta: posible ataque de fuerza bruta en PIN", result.getRecommendation());
  }

  // ─── Test 9: constant historical pattern (stdDev = 0) normal ───────────────

  @Test
  void testConstantHistoricalPatternNormal() {
    when(accessEventRepository.countFailuresByMethodSince(any(), any())).thenReturn(3L);
    when(accessEventRepository.countFailuresByMethodInIntervals(anyString(), any(), anyInt()))
        .thenReturn(List.of(3L, 3L, 3L, 3L, 3L));

    AnomalyScoreResponse result = anomalyDetectionService.analyze(AccessMethod.PIN, 15);

    assertEquals(3, result.getCurrentIntervalFailures());
    assertEquals(0.0, result.getScore());
    assertEquals("Normal", result.getClassification());
    assertFalse(result.isAnomaly());
  }
}

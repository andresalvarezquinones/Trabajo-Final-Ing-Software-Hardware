package com.iot.web;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.services.AccessFrequencyResponse;
import com.iot.services.AccessFrequencyService;
import com.iot.services.AnomalyDetectionService;
import com.iot.services.AnomalyScoreResponse;
import com.iot.services.IntervalData;
import com.iot.services.PinLifespanResponse;
import com.iot.services.PinSecurityService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnalyticsController.class)
class AnalyticsControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AccessFrequencyService accessFrequencyService;
  @MockitoBean private AnomalyDetectionService anomalyDetectionService;
  @MockitoBean private PinSecurityService pinSecurityService;

  // ─── Test 1: valid request returns 200 with data envelope ─────────────────

  @Test
  void testValidRequest() throws Exception {
    AccessFrequencyResponse response =
        new AccessFrequencyResponse(
            List.of(
                IntervalData.builder()
                    .intervalStart("2026-06-15T14:00:00Z")
                    .totalCount(5)
                    .successCount(4)
                    .failureCount(1)
                    .pinCount(3)
                    .rfidCount(2)
                    .rollingAverage(5.0)
                    .successRate(0.8)
                    .build()));

    when(accessFrequencyService.analyze(any(Instant.class), anyInt())).thenReturn(response);

    mockMvc
        .perform(
            get("/api/analytics/access-frequency")
                .param("window", "1H")
                .param("intervalMinutes", "15")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.intervals").isArray())
        .andExpect(jsonPath("$.data.intervals[0].intervalStart").value("2026-06-15T14:00:00Z"))
        .andExpect(jsonPath("$.data.intervals[0].totalCount").value(5))
        .andExpect(jsonPath("$.data.intervals[0].successCount").value(4))
        .andExpect(jsonPath("$.data.intervals[0].rollingAverage").value(5.0))
        .andExpect(jsonPath("$.data.intervals[0].successRate").value(0.8));
  }

  // ─── Test 2: invalid window returns 400 Bad Request ─────────────────────────

  @Test
  void testInvalidWindow() throws Exception {
    mockMvc
        .perform(
            get("/api/analytics/access-frequency")
                .param("window", "INVALID")
                .param("intervalMinutes", "15")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(
            jsonPath("$.error.message").value("Invalid window: INVALID. Supported: 1H, 6H, 24H"));
  }

  // ─── Test 3: invalid intervalMinutes returns 400 Bad Request ─────────────────

  @Test
  void testInvalidIntervalMinutes() throws Exception {
    mockMvc
        .perform(
            get("/api/analytics/access-frequency")
                .param("window", "1H")
                .param("intervalMinutes", "0")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.message").value("intervalMinutes must be greater than 0"));
  }

  // ─── Test 4: valid anomaly request returns 200 with data envelope ─────────

  @Test
  void testValidAnomalyRequest() throws Exception {
    AnomalyScoreResponse response =
        AnomalyScoreResponse.builder()
            .method("PIN")
            .score(0.24)
            .isAnomaly(false)
            .threshold(2.5)
            .classification("Normal")
            .currentIntervalFailures(2)
            .historicalMean(1.8)
            .historicalStdDev(0.84)
            .recommendation("Patrón de accesos PIN normal")
            .build();

    when(anomalyDetectionService.analyze(any(), anyInt())).thenReturn(response);

    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "15")
                .param("method", "PIN")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.method").value("PIN"))
        .andExpect(jsonPath("$.data.score").value(0.24))
        .andExpect(jsonPath("$.data.isAnomaly").value(false))
        .andExpect(jsonPath("$.data.classification").value("Normal"))
        .andExpect(jsonPath("$.data.currentIntervalFailures").value(2))
        .andExpect(jsonPath("$.data.recommendation").value("Patrón de accesos PIN normal"));
  }

  // ─── Test 5: invalid method returns 400 Bad Request ───────────────────────

  @Test
  void testInvalidMethod() throws Exception {
    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "15")
                .param("method", "INVALID")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.message").value("method must be PIN or RFID"));
  }

  // ─── Test 6: invalid windowMinutes (0) returns 400 Bad Request ──────────────

  @Test
  void testInvalidWindowMinutesZero() throws Exception {
    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "0")
                .param("method", "PIN")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.message").value("windowMinutes must be 15, 30, or 60"));
  }

  // ─── Test 7: invalid windowMinutes (unsupported value) returns 400 ──────────

  @Test
  void testInvalidWindowMinutesUnsupported() throws Exception {
    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "10")
                .param("method", "PIN")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.message").value("windowMinutes must be 15, 30, or 60"));
  }

  // ─── Test 8: valid windowMinutes (30) returns 200 ───────────────────────────

  @Test
  void testValidAnomalyRequestWindow30() throws Exception {
    AnomalyScoreResponse response =
        AnomalyScoreResponse.builder()
            .method("RFID")
            .score(1.2)
            .isAnomaly(false)
            .threshold(2.5)
            .classification("Normal")
            .currentIntervalFailures(5)
            .historicalMean(3.2)
            .historicalStdDev(1.1)
            .recommendation("Patrón de accesos RFID normal (30 min)")
            .build();

    when(anomalyDetectionService.analyze(any(), anyInt())).thenReturn(response);

    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "30")
                .param("method", "RFID")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.method").value("RFID"))
        .andExpect(jsonPath("$.data.score").value(1.2));
  }

  // ─── Test 9: valid windowMinutes (60) returns 200 ───────────────────────────

  @Test
  void testValidAnomalyRequestWindow60() throws Exception {
    AnomalyScoreResponse response =
        AnomalyScoreResponse.builder()
            .method("PIN")
            .score(0.5)
            .isAnomaly(false)
            .threshold(2.5)
            .classification("Normal")
            .currentIntervalFailures(1)
            .historicalMean(2.0)
            .historicalStdDev(0.9)
            .recommendation("Patrón de accesos PIN normal (60 min)")
            .build();

    when(anomalyDetectionService.analyze(any(), anyInt())).thenReturn(response);

    mockMvc
        .perform(
            get("/api/analytics/failure-anomaly")
                .param("windowMinutes", "60")
                .param("method", "PIN")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.method").value("PIN"))
        .andExpect(jsonPath("$.data.score").value(0.5));
  }

  // ─── Test 10: valid pin-security request returns 200 with data envelope ───

  @Test
  void testValidPinSecurityRequest() throws Exception {
    PinLifespanResponse response =
        PinLifespanResponse.builder()
            .currentPin("1234")
            .daysSinceChange(25)
            .averageLifespanDays(20.5)
            .totalPinChanges(8)
            .accessCountSinceChange(156)
            .status("Advertencia")
            .recommendation("Cambiar PIN recomendado")
            .nextChangeDate("2026-07-15T00:00:00Z")
            .build();

    when(pinSecurityService.analyze()).thenReturn(response);

    mockMvc
        .perform(get("/api/analytics/pin-security").accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.currentPin").value("1234"))
        .andExpect(jsonPath("$.data.daysSinceChange").value(25))
        .andExpect(jsonPath("$.data.averageLifespanDays").value(20.5))
        .andExpect(jsonPath("$.data.totalPinChanges").value(8))
        .andExpect(jsonPath("$.data.accessCountSinceChange").value(156))
        .andExpect(jsonPath("$.data.status").value("Advertencia"))
        .andExpect(jsonPath("$.data.recommendation").value("Cambiar PIN recomendado"))
        .andExpect(jsonPath("$.data.nextChangeDate").value("2026-07-15T00:00:00Z"));
  }
}

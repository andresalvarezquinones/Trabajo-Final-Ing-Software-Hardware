package com.iot.web;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iot.services.IrEventResponse;
import com.iot.services.IrEventService;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@WebMvcTest(IrEventController.class)
class IrEventControllerTest {

  @Autowired private MockMvcTester mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private IrEventService irEventService;

  // ─── Happy path ─────────────────────────────────────────────────────────────

  @Test
  void reportIrEvent_returns201WithEventId() {
    IrEventRequest request = new IrEventRequest("ir_gate", 3);
    IrEventResponse response = new IrEventResponse(1, Instant.now());

    when(irEventService.processEvent(anyString(), anyInt())).thenReturn(response);

    mockMvc
        .post()
        .uri("/api/sensor/ir-event")
        .contentType(MediaType.APPLICATION_JSON)
        .content(toJson(request))
        .assertThat()
        .hasStatus(HttpStatus.CREATED)
        .bodyJson()
        .extractingPath("$.data.eventId")
        .asNumber()
        .isEqualTo(1);
  }

  // ─── Validation errors ──────────────────────────────────────────────────────

  @Test
  void reportIrEvent_returns400WhenSensorIdIsBlank() {
    IrEventRequest request = new IrEventRequest("", 3);

    mockMvc
        .post()
        .uri("/api/sensor/ir-event")
        .contentType(MediaType.APPLICATION_JSON)
        .content(toJson(request))
        .assertThat()
        .hasStatus(HttpStatus.BAD_REQUEST);
  }

  // ─── Helper ────────────────────────────────────────────────────────────────

  private String toJson(Object obj) {
    try {
      return objectMapper.writeValueAsString(obj);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}

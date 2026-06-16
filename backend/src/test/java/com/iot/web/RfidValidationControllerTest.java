package com.iot.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iot.services.RfidValidationResponse;
import com.iot.services.RfidValidationService;

import static org.mockito.Mockito.when;

@WebMvcTest(RfidValidationController.class)
class RfidValidationControllerTest {

  @Autowired private MockMvcTester mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private RfidValidationService rfidValidationService;

  // ─── Valid request ─────────────────────────────────────────────────────────

  @Test
  void validate_returns200WithAuthorizedTrue() {
    RfidValidationRequest request = new RfidValidationRequest("A1B2C3D4");

    when(rfidValidationService.validate("A1B2C3D4"))
        .thenReturn(new RfidValidationResponse(true, "Juan Pérez"));

    mockMvc
        .post()
        .uri("/api/rfid/validate")
        .contentType(MediaType.APPLICATION_JSON)
        .content(toJson(request))
        .assertThat()
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$.data.authorized")
        .asBoolean()
        .isTrue();
  }

  @Test
  void validate_returns200WithAuthorizedFalse() {
    RfidValidationRequest request = new RfidValidationRequest("UNKNOWN");

    when(rfidValidationService.validate("UNKNOWN"))
        .thenReturn(new RfidValidationResponse(false, null));

    mockMvc
        .post()
        .uri("/api/rfid/validate")
        .contentType(MediaType.APPLICATION_JSON)
        .content(toJson(request))
        .assertThat()
        .hasStatusOk()
        .bodyJson()
        .extractingPath("$.data.authorized")
        .asBoolean()
        .isFalse();
  }

  // ─── Validation errors ─────────────────────────────────────────────────────

  @Test
  void validate_returns400WhenUidIsBlank() {
    RfidValidationRequest request = new RfidValidationRequest("");

    mockMvc
        .post()
        .uri("/api/rfid/validate")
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

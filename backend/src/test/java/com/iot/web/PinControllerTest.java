package com.iot.web;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.UnprocessableEntityException;
import com.iot.services.PinChangeResponse;
import com.iot.services.PinCurrentResponse;
import com.iot.services.PinService;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests for PinController: GET /current (200/404) and PUT /change (200/400/422/404). */
@WebMvcTest(PinController.class)
class PinControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private PinService pinService;

  // ─── GET /api/pin/current ─────────────────────────────────────────────────

  @Test
  void returnPinWhenActivePinExists() throws Exception {
    when(pinService.getActivePin())
        .thenReturn(
            Optional.of(new PinCurrentResponse("1234", Instant.parse("2026-06-03T12:00:00Z"))));

    mockMvc
        .perform(get("/api/pin/current"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.pin").value("1234"))
        .andExpect(jsonPath("$.data.updatedAt").value("2026-06-03T12:00:00Z"));
  }

  @Test
  void return404WithErrorBodyWhenNoActivePin() throws Exception {
    when(pinService.getActivePin()).thenReturn(Optional.empty());

    mockMvc
        .perform(get("/api/pin/current"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error.code").value("PIN_NOT_FOUND"))
        .andExpect(jsonPath("$.error.message").value("No active PIN configured"))
        .andExpect(jsonPath("$.error.details").isArray());
  }

  // ─── PUT /api/pin/change ──────────────────────────────────────────────────

  @Test
  void changePinReturns200WithUpdatedAt() throws Exception {
    when(pinService.changePin(anyString(), anyString(), anyString()))
        .thenReturn(new PinChangeResponse(Instant.parse("2026-06-03T12:00:00Z")));

    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","newPin":"5678","confirmPin":"5678"}"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.updatedAt").value("2026-06-03T12:00:00Z"));
  }

  @Test
  void changePinRejectsMissingOldPin() throws Exception {
    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"newPin":"5678","confirmPin":"5678"}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void changePinRejectsMissingNewPin() throws Exception {
    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","confirmPin":"5678"}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void changePinRejectsMissingConfirmPin() throws Exception {
    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","newPin":"5678"}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void changePinReturns400WhenNewPinInvalid() throws Exception {
    when(pinService.changePin(anyString(), anyString(), anyString()))
        .thenThrow(new BadRequestException("newPin must be exactly 4 digits"));

    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","newPin":"56","confirmPin":"56"}"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.message").value("newPin must be exactly 4 digits"));
  }

  @Test
  void changePinReturns400WhenConfirmMismatch() throws Exception {
    when(pinService.changePin(anyString(), anyString(), anyString()))
        .thenThrow(new BadRequestException("confirmPin must match newPin"));

    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","newPin":"5678","confirmPin":"9999"}"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
  }

  @Test
  void changePinReturns422WhenOldPinWrong() throws Exception {
    when(pinService.changePin(anyString(), anyString(), anyString()))
        .thenThrow(
            new UnprocessableEntityException(
                "The provided old PIN does not match the current PIN"));

    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"0000","newPin":"5678","confirmPin":"5678"}"""))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
  }

  @Test
  void changePinReturns404WhenNoActivePin() throws Exception {
    when(pinService.changePin(anyString(), anyString(), anyString()))
        .thenThrow(new java.util.NoSuchElementException("No active PIN configured"));

    mockMvc
        .perform(
            put("/api/pin/change")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                        {"oldPin":"1234","newPin":"5678","confirmPin":"5678"}"""))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error.code").value("PIN_NOT_FOUND"));
  }
}

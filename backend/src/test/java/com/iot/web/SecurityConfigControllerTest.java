package com.iot.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.models.entities.SecurityConfig;
import com.iot.services.SecurityConfigService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SecurityConfigController.class)
class SecurityConfigControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private SecurityConfigService securityConfigService;

  // ─── GET /api/security/config ──────────────────────────────────────────────

  @Test
  void getConfig_returnsDefaults() throws Exception {
    when(securityConfigService.getConfig())
        .thenReturn(
            SecurityConfig.builder()
                .id(1)
                .maxAttempts(5)
                .windowSeconds(45)
                .blockMinutes(15)
                .postPinWindowSeconds(30)
                .build());

    mockMvc
        .perform(get("/api/security/config"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.maxAttempts").value(5))
        .andExpect(jsonPath("$.data.windowSeconds").value(45))
        .andExpect(jsonPath("$.data.blockMinutes").value(15))
        .andExpect(jsonPath("$.data.postPinWindowSeconds").value(30));
  }

  // ─── PUT /api/security/config ──────────────────────────────────────────────

  @Test
  void updateConfig_returnsUpdatedValues() throws Exception {
    when(securityConfigService.updateConfig(3, 30, 10, 20))
        .thenReturn(
            SecurityConfig.builder()
                .id(1)
                .maxAttempts(3)
                .windowSeconds(30)
                .blockMinutes(10)
                .postPinWindowSeconds(20)
                .build());

    mockMvc
        .perform(
            put("/api/security/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"maxAttempts":3,"windowSeconds":30,"blockMinutes":10,"postPinWindowSeconds":20}"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.maxAttempts").value(3))
        .andExpect(jsonPath("$.data.windowSeconds").value(30))
        .andExpect(jsonPath("$.data.blockMinutes").value(10))
        .andExpect(jsonPath("$.data.postPinWindowSeconds").value(20));
  }

  // ─── 400 — validation ──────────────────────────────────────────────────────

  @Test
  void rejectMaxAttemptsBelowMin() throws Exception {
    mockMvc
        .perform(
            put("/api/security/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"maxAttempts":0,"windowSeconds":45,"blockMinutes":15,"postPinWindowSeconds":30}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectPostPinWindowBelowMin() throws Exception {
    mockMvc
        .perform(
            put("/api/security/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {"maxAttempts":5,"windowSeconds":45,"blockMinutes":15,"postPinWindowSeconds":1}"""))
        .andExpect(status().isBadRequest());
  }
}

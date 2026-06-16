package com.iot.web;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.services.BlockService;
import com.iot.services.BlockStatusResponse;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SystemLockController.class)
class SystemLockControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private BlockService blockService;

  // ─── GET /api/system/lock-status ─────────────────────────────────────────────

  @Test
  void getLockStatus_notBlocked() throws Exception {
    when(blockService.getBlockStatus()).thenReturn(new BlockStatusResponse(false, 0, null));

    mockMvc
        .perform(get("/api/system/lock-status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.blocked").value(false))
        .andExpect(jsonPath("$.data.remainingSeconds").value(0));
  }

  @Test
  void getLockStatus_blockedWithRemainingTime() throws Exception {
    Instant now = Instant.parse("2026-06-16T12:00:00Z");
    when(blockService.getBlockStatus()).thenReturn(new BlockStatusResponse(true, 840, now));

    mockMvc
        .perform(get("/api/system/lock-status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.blocked").value(true))
        .andExpect(jsonPath("$.data.remainingSeconds").value(840))
        .andExpect(jsonPath("$.data.blockedAt").value("2026-06-16T12:00:00Z"));
  }
}

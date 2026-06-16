package com.iot.web;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.models.enums.AccessMethod;
import com.iot.services.AccessEventResponse;
import com.iot.services.AlarmEventService;
import com.iot.services.BlockService;
import com.iot.services.BlockStatusResponse;
import com.iot.services.PinService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PinStatusController.class)
class PinStatusControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private BlockService blockService;
  @MockitoBean private PinService pinService;
  @MockitoBean private AlarmEventService alarmEventService;

  // ─── GET /api/pin/status ───────────────────────────────────────────────────

  @Test
  void getStatus_returnsNotBlocked() throws Exception {
    when(blockService.getBlockStatus()).thenReturn(new BlockStatusResponse(false, 0, null));

    mockMvc
        .perform(get("/api/pin/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.blocked").value(false))
        .andExpect(jsonPath("$.data.remainingSeconds").value(0));
  }

  @Test
  void getStatus_returnsBlockedWithRemainingTime() throws Exception {
    Instant now = Instant.parse("2026-06-03T12:00:00Z");
    when(blockService.getBlockStatus()).thenReturn(new BlockStatusResponse(true, 840, now));

    mockMvc
        .perform(get("/api/pin/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.blocked").value(true))
        .andExpect(jsonPath("$.data.remainingSeconds").value(840))
        .andExpect(jsonPath("$.data.blockedAt").value("2026-06-03T12:00:00Z"));
  }

  // ─── POST /api/pin/unblock ─────────────────────────────────────────────────

  @Test
  void unblock_returnsOkWithTimestamp() throws Exception {
    when(pinService.recordAccessEvent(any(AccessMethod.class), anyBoolean(), anyString()))
        .thenReturn(new AccessEventResponse(1, Instant.parse("2026-06-03T12:00:00Z")));
    doNothing().when(blockService).closeActiveBlock();

    mockMvc
        .perform(post("/api/pin/unblock"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.unblockedAt").isNotEmpty());
  }
}

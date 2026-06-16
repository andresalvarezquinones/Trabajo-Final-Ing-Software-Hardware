package com.iot.web;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.exceptions.AlarmAlreadyInactiveException;
import com.iot.exceptions.NotFoundException;
import com.iot.models.enums.AlarmCause;
import com.iot.services.AlarmEventItemResponse;
import com.iot.services.AlarmEventService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlarmController.class)
class AlarmControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AlarmEventService alarmEventService;

  private final List<AlarmEventItemResponse> sampleAlarms =
      List.of(
          new AlarmEventItemResponse(
              1,
              AlarmCause.BRUTE_FORCE,
              "PIN",
              true,
              Instant.parse("2026-06-15T10:00:00Z"),
              null,
              null),
          new AlarmEventItemResponse(
              2,
              AlarmCause.IR_INTRUSION,
              "IR",
              true,
              Instant.parse("2026-06-15T11:00:00Z"),
              null,
              null));

  // ─── GET /api/alarms (Dashboard Queries) ─────────────────────────────────

  @Test
  void returnsAllAlarmsWithPagination() throws Exception {
    Page<AlarmEventItemResponse> page = new PageImpl<>(sampleAlarms, PageRequest.of(0, 20), 2);
    when(alarmEventService.getAlarms(eq(null), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/alarms"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].id").value(1))
        .andExpect(jsonPath("$.data[0].cause").value("BRUTE_FORCE"))
        .andExpect(jsonPath("$.data[0].active").value(true))
        .andExpect(jsonPath("$.data[1].id").value(2))
        .andExpect(jsonPath("$.data[1].cause").value("IR_INTRUSION"))
        .andExpect(jsonPath("$.data[1].active").value(true))
        .andExpect(jsonPath("$.pagination.page").value(0))
        .andExpect(jsonPath("$.pagination.size").value(20))
        .andExpect(jsonPath("$.pagination.totalElements").value(2))
        .andExpect(jsonPath("$.pagination.totalPages").value(1));
  }

  @Test
  void returns400ForInvalidCause() throws Exception {
    mockMvc
        .perform(get("/api/alarms").param("cause", "INVALID"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void filtersByCause() throws Exception {
    Page<AlarmEventItemResponse> page =
        new PageImpl<>(List.of(sampleAlarms.getFirst()), PageRequest.of(0, 20), 1);
    when(alarmEventService.getAlarms(eq(AlarmCause.BRUTE_FORCE), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/alarms").param("cause", "BRUTE_FORCE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].cause").value("BRUTE_FORCE"));
  }

  @Test
  void respectsPaginationParams() throws Exception {
    Page<AlarmEventItemResponse> page = new PageImpl<>(List.of(), PageRequest.of(1, 5), 0);
    when(alarmEventService.getAlarms(any(), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/alarms").param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pagination.page").value(1))
        .andExpect(jsonPath("$.pagination.size").value(5));
  }

  @Test
  void returnsEmptyListWhenNoAlarms() throws Exception {
    Page<AlarmEventItemResponse> page = Page.empty();
    when(alarmEventService.getAlarms(eq(null), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/alarms"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(0))
        .andExpect(jsonPath("$.pagination.totalElements").value(0));
  }

  // ─── POST /api/alarms/{id}/dismiss ───────────────────────────────────────

  @Test
  void dismissAlarmReturns200() throws Exception {
    AlarmEventItemResponse dismissed =
        new AlarmEventItemResponse(
            1,
            AlarmCause.BRUTE_FORCE,
            "PIN",
            false,
            Instant.parse("2026-06-15T10:00:00Z"),
            Instant.parse("2026-06-15T12:00:00Z"),
            "admin");
    when(alarmEventService.dismissAlarm(1, null)).thenReturn(dismissed);

    mockMvc
        .perform(post("/api/alarms/1/dismiss"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.active").value(false))
        .andExpect(jsonPath("$.data.dismissedAt").isNotEmpty())
        .andExpect(jsonPath("$.data.dismissedBy").value("admin"))
        .andExpect(jsonPath("$.error").doesNotExist());
  }

  @Test
  void dismissAlarmReturns404OnNonExistent() throws Exception {
    when(alarmEventService.dismissAlarm(999, null))
        .thenThrow(new NotFoundException("Alarm not found with id: 999"));

    mockMvc
        .perform(post("/api/alarms/999/dismiss"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
        .andExpect(jsonPath("$.error.message").value("Alarm not found with id: 999"));
  }

  @Test
  void dismissAlarmReturns409OnAlreadyInactive() throws Exception {
    when(alarmEventService.dismissAlarm(2, null))
        .thenThrow(new AlarmAlreadyInactiveException("Alarm is already inactive with id: 2"));

    mockMvc
        .perform(post("/api/alarms/2/dismiss"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.error.code").value("ALARM_ALREADY_INACTIVE"))
        .andExpect(jsonPath("$.error.message").value("Alarm is already inactive with id: 2"));
  }

  // ─── GET /api/alarms/active ───────────────────────────────────────────────

  @Test
  void activeAlarmReturnsTrue() throws Exception {
    when(alarmEventService.isAnyAlarmActive()).thenReturn(true);

    mockMvc
        .perform(get("/api/alarms/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.active").value(true))
        .andExpect(jsonPath("$.error").doesNotExist());
  }

  @Test
  void activeAlarmReturnsFalse() throws Exception {
    when(alarmEventService.isAnyAlarmActive()).thenReturn(false);

    mockMvc
        .perform(get("/api/alarms/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.active").value(false))
        .andExpect(jsonPath("$.error").doesNotExist());
  }
}

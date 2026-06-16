package com.iot.web;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.iot.models.enums.AccessMethod;
import com.iot.services.AccessEventItemResponse;
import com.iot.services.AccessEventResponse;
import com.iot.services.AccessEventService;
import com.iot.services.PinService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccessEventController.class)
class AccessEventControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private PinService pinService;
  @MockitoBean private AccessEventService accessEventService;

  private final List<AccessEventItemResponse> sampleEvents =
      List.of(
          new AccessEventItemResponse(1, "PIN", true, null, Instant.parse("2026-06-13T10:00:00Z")),
          new AccessEventItemResponse(
              2, "RFID", false, "INVALID_PIN", Instant.parse("2026-06-13T10:01:00Z")));

  // ─── POST /api/access-events (Firmware Reporting) ─────────────────────────

  @Test
  void acceptAccessGrantedEvent() throws Exception {
    when(pinService.recordAccessEvent(
            any(AccessMethod.class), anyBoolean(), nullable(String.class)))
        .thenReturn(new AccessEventResponse(1, Instant.parse("2026-06-03T12:00:00Z")));

    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN","success":true}"""))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.eventId").value(1))
        .andExpect(jsonPath("$.data.receivedAt").value("2026-06-03T12:00:00Z"));
  }

  @Test
  void acceptAccessDeniedEventWithCause() throws Exception {
    when(pinService.recordAccessEvent(
            any(AccessMethod.class), anyBoolean(), nullable(String.class)))
        .thenReturn(new AccessEventResponse(2, Instant.parse("2026-06-03T12:00:01Z")));

    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN","success":false,"cause":"INVALID_PIN"}"""))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.eventId").value(2));
  }

  @Test
  void rejectMissingMethod() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"success":true}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectMissingSuccess() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN"}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectCauseMissingOnFailure() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN","success":false}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectCausePresentOnSuccess() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN","success":true,"cause":"INVALID_PIN"}"""))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void rejectInvalidCauseValue() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"PIN","success":false,"cause":"BOGUS"}"""))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void rejectUnsupportedMethod() throws Exception {
    mockMvc
        .perform(
            post("/api/access-events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                            {"method":"FACE","success":true}"""))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void rejectEmptyBody() throws Exception {
    mockMvc
        .perform(post("/api/access-events").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
  }

  // ─── GET /api/access-events (Dashboard Queries) ───────────────────────────

  @Test
  void returnsAllEventsWithPagination() throws Exception {
    Page<AccessEventItemResponse> page = new PageImpl<>(sampleEvents, PageRequest.of(0, 20), 2);
    when(accessEventService.getEvents(eq(null), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/access-events"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].id").value(1))
        .andExpect(jsonPath("$.data[0].method").value("PIN"))
        .andExpect(jsonPath("$.data[0].success").value(true))
        .andExpect(jsonPath("$.data[1].id").value(2))
        .andExpect(jsonPath("$.data[1].method").value("RFID"))
        .andExpect(jsonPath("$.data[1].success").value(false))
        .andExpect(jsonPath("$.data[1].cause").value("INVALID_PIN"))
        .andExpect(jsonPath("$.pagination.page").value(0))
        .andExpect(jsonPath("$.pagination.size").value(20))
        .andExpect(jsonPath("$.pagination.totalElements").value(2))
        .andExpect(jsonPath("$.pagination.totalPages").value(1));
  }

  @Test
  void filtersBySuccess() throws Exception {
    Page<AccessEventItemResponse> page =
        new PageImpl<>(List.of(sampleEvents.getFirst()), PageRequest.of(0, 20), 1);
    when(accessEventService.getEvents(eq(true), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/access-events").param("success", "true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].success").value(true));
  }

  @Test
  void filtersByFailure() throws Exception {
    Page<AccessEventItemResponse> page =
        new PageImpl<>(List.of(sampleEvents.get(1)), PageRequest.of(0, 20), 1);
    when(accessEventService.getEvents(eq(false), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/access-events").param("success", "false"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].success").value(false))
        .andExpect(jsonPath("$.data[0].cause").value("INVALID_PIN"));
  }

  @Test
  void respectsPaginationParams() throws Exception {
    Page<AccessEventItemResponse> page = new PageImpl<>(List.of(), PageRequest.of(1, 5), 0);
    when(accessEventService.getEvents(any(), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/access-events").param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pagination.page").value(1))
        .andExpect(jsonPath("$.pagination.size").value(5));
  }

  @Test
  void returnsEmptyListWhenNoEvents() throws Exception {
    Page<AccessEventItemResponse> page = Page.empty();
    when(accessEventService.getEvents(eq(null), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/access-events"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(0))
        .andExpect(jsonPath("$.pagination.totalElements").value(0));
  }
}

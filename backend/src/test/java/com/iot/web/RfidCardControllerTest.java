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

import com.iot.exceptions.DuplicateUidException;
import com.iot.exceptions.NotFoundException;
import com.iot.services.RfidCardResponse;
import com.iot.services.RfidCardService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RfidCardController.class)
class RfidCardControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private RfidCardService rfidCardService;

  private final Instant now = Instant.parse("2026-06-14T12:00:00Z");

  private final RfidCardResponse sampleCard =
      new RfidCardResponse("A1B2C3D4", "Juan Pérez", true, now, now);

  // ─── GET /api/rfid/cards ──────────────────────────────────────────────────

  @Test
  void getCards_returnsPaginatedList() throws Exception {
    Page<RfidCardResponse> page = new PageImpl<>(List.of(sampleCard), PageRequest.of(0, 20), 1);
    when(rfidCardService.getCards(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/rfid/cards"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].uid").value("A1B2C3D4"))
        .andExpect(jsonPath("$.data[0].description").value("Juan Pérez"))
        .andExpect(jsonPath("$.data[0].active").value(true))
        .andExpect(jsonPath("$.pagination.page").value(0))
        .andExpect(jsonPath("$.pagination.size").value(20))
        .andExpect(jsonPath("$.pagination.totalElements").value(1))
        .andExpect(jsonPath("$.pagination.totalPages").value(1));
  }

  @Test
  void getCards_returnsEmptyList() throws Exception {
    Page<RfidCardResponse> page = Page.empty();
    when(rfidCardService.getCards(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/rfid/cards"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(0))
        .andExpect(jsonPath("$.pagination.totalElements").value(0));
  }

  @Test
  void getCards_respectsPaginationParams() throws Exception {
    Page<RfidCardResponse> page = new PageImpl<>(List.of(), PageRequest.of(1, 5), 0);
    when(rfidCardService.getCards(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/rfid/cards").param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.pagination.page").value(1))
        .andExpect(jsonPath("$.pagination.size").value(5));
  }

  // ─── POST /api/rfid/cards ─────────────────────────────────────────────────

  @Test
  void createCard_returns201() throws Exception {
    when(rfidCardService.createCard("A1B2C3D4", "Juan Pérez")).thenReturn(sampleCard);

    mockMvc
        .perform(
            post("/api/rfid/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                        {"uid":"A1B2C3D4","description":"Juan Pérez"}"""))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.uid").value("A1B2C3D4"))
        .andExpect(jsonPath("$.data.description").value("Juan Pérez"))
        .andExpect(jsonPath("$.data.active").value(true));
  }

  @Test
  void createCard_returns400WhenUidIsBlank() throws Exception {
    mockMvc
        .perform(
            post("/api/rfid/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                        {"uid":"","description":"Juan Pérez"}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createCard_returns400WhenAliasIsBlank() throws Exception {
    mockMvc
        .perform(
            post("/api/rfid/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                        {"uid":"A1B2C3D4","description":""}"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createCard_returns409WhenUidExists() throws Exception {
    when(rfidCardService.createCard("A1B2C3D4", "Juan Pérez"))
        .thenThrow(new DuplicateUidException("A card with this UID is already registered"));

    mockMvc
        .perform(
            post("/api/rfid/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                        {"uid":"A1B2C3D4","description":"Juan Pérez"}"""))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.error.code").value("DUPLICATE_UID"));
  }

  // ─── DELETE /api/rfid/cards/{uid} ─────────────────────────────────────────

  @Test
  void deactivateCard_returns200() throws Exception {
    RfidCardResponse deactivated = new RfidCardResponse("A1B2C3D4", "Juan Pérez", false, now, now);
    when(rfidCardService.deactivateCard("A1B2C3D4")).thenReturn(deactivated);

    mockMvc
        .perform(delete("/api/rfid/cards/A1B2C3D4"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.message").value("Tarjeta A1B2C3D4 desactivada correctamente"));
  }

  @Test
  void deactivateCard_returns404WhenUidNotFound() throws Exception {
    when(rfidCardService.deactivateCard("UNKNOWN"))
        .thenThrow(new NotFoundException("No card found with UID: UNKNOWN"));

    mockMvc
        .perform(delete("/api/rfid/cards/UNKNOWN"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
  }
}

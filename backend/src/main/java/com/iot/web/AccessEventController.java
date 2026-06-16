package com.iot.web;

import java.util.HashMap;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.UnprocessableEntityException;
import com.iot.models.enums.AccessMethod;
import com.iot.services.AccessEventItemResponse;
import com.iot.services.AccessEventResponse;
import com.iot.services.AccessEventService;
import com.iot.services.PinService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for access-event reporting from the firmware.
 *
 * <p>The firmware validates the PIN locally and reports the result here. The backend does NOT
 * re-validate the PIN — it only persists what happened and returns a confirmation with the
 * server-side timestamp.
 *
 * @see PinService#recordAccessEvent
 * @see AccessEventRequest Controller for access-event queries consumed by the frontend dashboard.
 * @see AccessEventService
 */
@RestController
@RequestMapping("/api/access-events")
@RequiredArgsConstructor
public class AccessEventController {

  private final PinService pinService;

  @PostMapping
  public ResponseEntity<Map<String, Object>> reportAccessEvent(
      @Valid @RequestBody AccessEventRequest request) {

    if (Boolean.FALSE.equals(request.success()) && request.cause() == null) {
      throw new BadRequestException("cause is required when success is false");
    }

    if (request.cause() != null && !AccessEventRequest.VALID_CAUSES.contains(request.cause())) {
      throw new UnprocessableEntityException("cause is invalid");
    }

    if (!"PIN".equals(request.method()) && !"RFID".equals(request.method())) {
      throw new UnprocessableEntityException("method is invalid");
    }

    if (Boolean.TRUE.equals(request.success()) && request.cause() != null) {
      throw new UnprocessableEntityException("cause must be null when success is true");
    }

    AccessMethod method = AccessMethod.valueOf(request.method());
    AccessEventResponse response =
        pinService.recordAccessEvent(method, request.success(), request.cause());

    Map<String, Object> body = new HashMap<>();
    body.put("data", response);
    body.put("error", null);
    return ResponseEntity.status(HttpStatus.CREATED).body(body);
  }

  private final AccessEventService accessEventService;

  @GetMapping
  public ResponseEntity<Map<String, Object>> getEvents(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) Boolean success) {

    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

    Page<AccessEventItemResponse> resultPage = accessEventService.getEvents(success, pageable);

    Map<String, Object> pagination =
        Map.of(
            "page", resultPage.getNumber(),
            "size", resultPage.getSize(),
            "totalElements", resultPage.getTotalElements(),
            "totalPages", resultPage.getTotalPages());

    Map<String, Object> body = new HashMap<>();
    body.put("data", resultPage.getContent());
    body.put("error", null);
    body.put("pagination", pagination);
    return ResponseEntity.ok(body);
  }
}

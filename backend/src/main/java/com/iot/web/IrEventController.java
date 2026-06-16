package com.iot.web;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.services.IrEventResponse;
import com.iot.services.IrEventService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/sensor")
@RequiredArgsConstructor
public class IrEventController {

  private final IrEventService irEventService;

  @PostMapping("/ir-event")
  public ResponseEntity<Map<String, IrEventResponse>> reportIrEvent(
      @Valid @RequestBody IrEventRequest request) {

    IrEventResponse response =
        irEventService.processEvent(request.sensorId(), request.pulseCount());

    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("data", response));
  }
}

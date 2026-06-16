package com.iot.web;

import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iot.repositories.NotificationLogRepository;
import com.iot.services.NotificationLogResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationLogController {

  private final NotificationLogRepository notificationLogRepository;

  @GetMapping
  public ResponseEntity<Map<String, Object>> getNotifications(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {

    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "sentAt"));

    Page<NotificationLogResponse> resultPage =
        notificationLogRepository
            .findAllByOrderBySentAtDesc(pageable)
            .map(NotificationLogResponse::fromEntity);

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

package com.iot.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.iot.models.entities.AccessEvent;
import com.iot.repositories.AccessEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service layer for access-event queries consumed by the dashboard. Each event is immutable after
 * creation — this service only handles reads.
 */
@Service
@RequiredArgsConstructor
public class AccessEventService {

  private final AccessEventRepository accessEventRepository;

  /**
   * Returns a paginated page of access events, optionally filtered by success/failure.
   *
   * @param success {@code true} for successful attempts, {@code false} for failures, or {@code
   *     null} to return all events
   * @param pageable pagination and sort parameters
   * @return page of response items ordered by {@code createdAt} descending
   */
  public Page<AccessEventItemResponse> getEvents(Boolean success, Pageable pageable) {
    Page<AccessEvent> page;
    if (success == null) {
      page = accessEventRepository.findAll(pageable);
    } else {
      page = accessEventRepository.findBySuccess(success, pageable);
    }
    return page.map(AccessEventItemResponse::fromEntity);
  }
}

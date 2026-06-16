package com.iot.services;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.iot.models.entities.AccessEvent;
import com.iot.models.enums.AccessMethod;
import com.iot.repositories.AccessEventRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessEventServiceTest {

  @Mock private AccessEventRepository accessEventRepository;

  @InjectMocks private AccessEventService accessEventService;

  @Captor private ArgumentCaptor<Pageable> pageableCaptor;

  private final AccessEvent successEvent =
      AccessEvent.builder()
          .id(1)
          .method(AccessMethod.PIN)
          .success(true)
          .cause(null)
          .createdAt(Instant.parse("2026-06-13T10:00:00Z"))
          .build();

  private final AccessEvent failureEvent =
      AccessEvent.builder()
          .id(2)
          .method(AccessMethod.RFID)
          .success(false)
          .cause("INVALID_PIN")
          .createdAt(Instant.parse("2026-06-13T10:01:00Z"))
          .build();

  // ─── getEvents — no filter (null) ─────────────────────────────────────────

  @Test
  void returnsAllEventsWhenFilterIsNull() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
    when(accessEventRepository.findAll(any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(successEvent, failureEvent)));

    Page<AccessEventItemResponse> result = accessEventService.getEvents(null, pageable);

    assertThat(result.getContent()).hasSize(2);
    assertThat(result.getContent().get(0).method()).isEqualTo("PIN");
    assertThat(result.getContent().get(1).method()).isEqualTo("RFID");
    verify(accessEventRepository).findAll(any(Pageable.class));
  }

  // ─── getEvents — filter by success=true ────────────────────────────────────

  @Test
  void returnsOnlySuccessfulEventsWhenFilterIsTrue() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
    when(accessEventRepository.findBySuccess(true, pageable))
        .thenReturn(new PageImpl<>(List.of(successEvent)));

    Page<AccessEventItemResponse> result = accessEventService.getEvents(true, pageable);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).success()).isTrue();
    assertThat(result.getContent().get(0).cause()).isNull();
    verify(accessEventRepository).findBySuccess(true, pageable);
  }

  // ─── getEvents — filter by success=false ───────────────────────────────────

  @Test
  void returnsOnlyFailedEventsWhenFilterIsFalse() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
    when(accessEventRepository.findBySuccess(false, pageable))
        .thenReturn(new PageImpl<>(List.of(failureEvent)));

    Page<AccessEventItemResponse> result = accessEventService.getEvents(false, pageable);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).success()).isFalse();
    assertThat(result.getContent().get(0).cause()).isEqualTo("INVALID_PIN");
    verify(accessEventRepository).findBySuccess(false, pageable);
  }

  // ─── getEvents — pagination metadata ──────────────────────────────────────

  @Test
  void preservesPaginationMetadata() {
    Pageable pageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.DESC, "createdAt"));
    when(accessEventRepository.findAll(any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(successEvent), pageable, 20));

    Page<AccessEventItemResponse> result = accessEventService.getEvents(null, pageable);

    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(5);
    assertThat(result.getTotalElements()).isEqualTo(20);
    assertThat(result.getTotalPages()).isEqualTo(4);
  }

  // ─── getEvents — empty result ─────────────────────────────────────────────

  @Test
  void returnsEmptyPageWhenNoEvents() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
    when(accessEventRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

    Page<AccessEventItemResponse> result = accessEventService.getEvents(null, pageable);

    assertThat(result.getContent()).isEmpty();
    assertThat(result.getTotalElements()).isZero();
  }

  // ─── fromEntity mapping ───────────────────────────────────────────────────

  @Test
  void mapsEntityToResponseCorrectly() {
    AccessEventItemResponse response = AccessEventItemResponse.fromEntity(successEvent);

    assertThat(response.id()).isEqualTo(1);
    assertThat(response.method()).isEqualTo("PIN");
    assertThat(response.success()).isTrue();
    assertThat(response.cause()).isNull();
    assertThat(response.createdAt()).isEqualTo(Instant.parse("2026-06-13T10:00:00Z"));
  }
}

package com.iot.services;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.BlockEvent;
import com.iot.repositories.BlockEventRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockServiceTest {

  @Mock private BlockEventRepository blockEventRepository;

  @InjectMocks private BlockService blockService;

  // ─── createBlock ───────────────────────────────────────────────────────────

  @Test
  void createBlock_savesNewBlockWhenNoActiveBlock() {
    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.empty());
    when(blockEventRepository.save(any(BlockEvent.class)))
        .thenAnswer(
            inv -> {
              BlockEvent e = inv.getArgument(0);
              e.setId(1);
              return e;
            });

    BlockEvent result = blockService.createBlock("BLOCKED", 15);

    assertTrue(result.isActive());
    assertEquals("BLOCKED", result.getCause());
    assertEquals(15, result.getDurationMinutes());
    assertNotNull(result.getStartTime());
    verify(blockEventRepository).save(any(BlockEvent.class));
  }

  @Test
  void createBlock_deactivatesPreviousActiveBlock() {
    BlockEvent existing = BlockEvent.builder().id(1).active(true).cause("BLOCKED").build();

    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.of(existing));
    when(blockEventRepository.save(any(BlockEvent.class)))
        .thenAnswer(
            inv -> {
              BlockEvent e = inv.getArgument(0);
              if (e.getId() == null) e.setId(2);
              return e;
            });

    blockService.createBlock("TIMEOUT", 10);

    verify(blockEventRepository, times(2)).save(any(BlockEvent.class));
    assertFalse(existing.isActive());
  }

  // ─── closeActiveBlock ──────────────────────────────────────────────────────

  @Test
  void closeActiveBlock_setsInactiveAndCauseUnblocked() {
    BlockEvent active = BlockEvent.builder().id(1).active(true).cause("BLOCKED").build();

    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.of(active));

    blockService.closeActiveBlock();

    assertFalse(active.isActive());
    assertEquals("UNBLOCKED", active.getCause());
    verify(blockEventRepository).save(active);
  }

  @Test
  void closeActiveBlock_doesNothingWhenNoActiveBlock() {
    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.empty());

    blockService.closeActiveBlock();

    verify(blockEventRepository, never()).save(any());
  }

  // ─── getBlockStatus ────────────────────────────────────────────────────────

  @Test
  void getBlockStatus_returnsNotBlockedWhenNoActiveBlock() {
    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.empty());

    BlockStatusResponse status = blockService.getBlockStatus();

    assertFalse(status.blocked());
    assertEquals(0, status.remainingSeconds());
    assertNull(status.blockedAt());
  }

  @Test
  void getBlockStatus_returnsBlockedWithRemainingTime() {
    BlockEvent active =
        BlockEvent.builder()
            .startTime(Instant.now())
            .durationMinutes(15)
            .active(true)
            .cause("BLOCKED")
            .build();

    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.of(active));

    BlockStatusResponse status = blockService.getBlockStatus();

    assertTrue(status.blocked());
    assertTrue(status.remainingSeconds() > 0);
    assertTrue(status.remainingSeconds() <= 15 * 60);
    assertNotNull(status.blockedAt());
  }

  @Test
  void getBlockStatus_returnsNotBlockedWhenTimeExpired() {
    BlockEvent expired =
        BlockEvent.builder()
            .startTime(Instant.now().minusSeconds(16 * 60))
            .durationMinutes(15)
            .active(true)
            .cause("BLOCKED")
            .build();

    when(blockEventRepository.findByActiveTrue()).thenReturn(Optional.of(expired));

    BlockStatusResponse status = blockService.getBlockStatus();

    assertFalse(status.blocked());
    assertEquals(0, status.remainingSeconds());
    assertNull(status.blockedAt());
    assertFalse(expired.isActive(), "block must be deactivated in DB");
    verify(blockEventRepository).save(expired);
  }
}

package com.iot.services;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.models.entities.BlockEvent;
import com.iot.repositories.BlockEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * Business logic for PIN block lifecycle.
 *
 * <p>Creates blocks (brute-force / timeout), closes them (admin unblock), and reports status with
 * remaining time. The firmware enforces the block locally — BlockService only persists and reports.
 */
@Service
@RequiredArgsConstructor
public class BlockService {

  private final BlockEventRepository blockEventRepository;

  /**
   * Creates a new block, deactivating any previously active block.
   *
   * @param cause BLOCKED or TIMEOUT
   * @param durationMinutes how long the block lasts
   * @return the persisted BlockEvent
   */
  @Transactional
  public BlockEvent createBlock(String cause, int durationMinutes) {
    blockEventRepository.findByActiveTrue().ifPresent(this::deactivate);

    BlockEvent block =
        BlockEvent.builder()
            .startTime(Instant.now())
            .durationMinutes(durationMinutes)
            .active(true)
            .cause(cause)
            .build();
    return blockEventRepository.save(block);
  }

  /**
   * Closes any currently active block and marks it as UNBLOCKED.
   *
   * <p>Called by {@code POST /api/pin/unblock} when an admin manually unblocks from the frontend.
   */
  @Transactional
  public void closeActiveBlock() {
    blockEventRepository.findByActiveTrue().ifPresent(this::closeAsUnblocked);
  }

  /**
   * Returns the block status with remaining time.
   *
   * <p>If no block is active or the block has expired ({@code elapsed >= duration}), returns {@code
   * blocked: false}.
   */
  @Transactional
  public BlockStatusResponse getBlockStatus() {
    Optional<BlockEvent> active = blockEventRepository.findByActiveTrue();
    if (active.isEmpty()) {
      return new BlockStatusResponse(false, 0, null);
    }

    BlockEvent block = active.get();
    long elapsed = Duration.between(block.getStartTime(), Instant.now()).getSeconds();
    long totalSeconds = block.getDurationMinutes() * 60L;

    if (elapsed >= totalSeconds) {
      deactivate(block);
      return new BlockStatusResponse(false, 0, null);
    }

    return new BlockStatusResponse(true, totalSeconds - elapsed, block.getStartTime());
  }

  private void deactivate(BlockEvent block) {
    block.setActive(false);
    blockEventRepository.save(block);
  }

  private void closeAsUnblocked(BlockEvent block) {
    block.setActive(false);
    block.setCause("UNBLOCKED");
    blockEventRepository.save(block);
  }
}

package com.iot.services;

import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.models.entities.SecurityConfig;
import com.iot.repositories.SecurityConfigRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service for reading and modifying the singleton security configuration.
 *
 * <p>The firmware reads these parameters at boot and enforces them locally. The admin modifies them
 * from the frontend.
 */
@Service
@RequiredArgsConstructor
public class SecurityConfigService {

  private final SecurityConfigRepository repository;

  /** Returns the current security configuration. */
  @Transactional(readOnly = true)
  public SecurityConfig getConfig() {
    return repository
        .findById(1)
        .orElseThrow(() -> new NoSuchElementException("Security config not initialized"));
  }

  /**
   * Updates all security parameters in a single transaction.
   *
   * @return the updated {@link SecurityConfig}
   */
  @Transactional
  public SecurityConfig updateConfig(
      int maxAttempts, int windowSeconds, int blockMinutes, int postPinWindowSeconds) {
    SecurityConfig config = getConfig();
    config.setMaxAttempts(maxAttempts);
    config.setWindowSeconds(windowSeconds);
    config.setBlockMinutes(blockMinutes);
    config.setPostPinWindowSeconds(postPinWindowSeconds);
    return repository.save(config);
  }
}

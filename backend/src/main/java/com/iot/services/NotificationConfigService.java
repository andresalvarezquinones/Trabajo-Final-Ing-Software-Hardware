package com.iot.services;

import java.util.Arrays;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.exceptions.UnprocessableEntityException;
import com.iot.models.entities.NotificationConfig;
import com.iot.models.enums.NotificationChannel;
import com.iot.repositories.NotificationConfigRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service for reading and modifying the active notification strategy.
 *
 * <p>Stores a singleton row (id=1) in {@code notification_config}. The admin changes the strategy
 * from the frontend, and {@link NotificationService} reads the active channel on every {@link
 * #notifyAlarm(AlarmDetails) notifyAlarm} call — no restart needed.
 */
@Service
@RequiredArgsConstructor
public class NotificationConfigService {

  private final NotificationConfigRepository repository;

  /** Returns the current notification strategy configuration. */
  @Transactional(readOnly = true)
  public NotificationConfig getConfig() {
    return repository
        .findById(1)
        .orElseThrow(() -> new NoSuchElementException("Notification config not initialized"));
  }

  /**
   * Updates the active notification strategy.
   *
   * @param strategy the channel name — must be one of {@link NotificationChannel} values
   * @return the updated {@link NotificationConfig}
   * @throws UnprocessableEntityException if the strategy is not a valid channel name
   */
  @Transactional
  public NotificationConfig updateConfig(String strategy) {
    boolean valid =
        Arrays.stream(NotificationChannel.values()).anyMatch(ch -> ch.name().equals(strategy));
    if (!valid) {
      throw new UnprocessableEntityException(
          "Invalid strategy: "
              + strategy
              + ". Allowed values: "
              + Arrays.toString(NotificationChannel.values()));
    }

    NotificationConfig config = getConfig();
    config.setStrategy(strategy);
    return repository.save(config);
  }
}

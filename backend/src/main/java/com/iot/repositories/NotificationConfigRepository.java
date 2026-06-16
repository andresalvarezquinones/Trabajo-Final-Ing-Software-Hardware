package com.iot.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.NotificationConfig;

/**
 * Data access layer for {@link NotificationConfig} persistence.
 *
 * <p>Contains exactly one row (id=1). Liquibase inserts the default row ({@code
 * strategy='CONSOLE'}) on first deploy.
 */
@Repository
public interface NotificationConfigRepository extends JpaRepository<NotificationConfig, Integer> {}

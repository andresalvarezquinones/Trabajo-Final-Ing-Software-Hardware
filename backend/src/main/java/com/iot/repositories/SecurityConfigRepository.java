package com.iot.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.SecurityConfig;

/**
 * Data access layer for {@link SecurityConfig} persistence.
 *
 * <p>Contains exactly one row (id=1). Liquibase inserts the default row on first deploy.
 */
@Repository
public interface SecurityConfigRepository extends JpaRepository<SecurityConfig, Integer> {}

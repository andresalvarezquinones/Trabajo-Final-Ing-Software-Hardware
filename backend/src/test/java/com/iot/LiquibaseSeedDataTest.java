package com.iot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Seed data validation test.
 *
 * <p>Verifies that the dev seed data is inserted correctly when Liquibase runs with the {@code dev}
 * context. This test ensures the analytics algorithms have realistic data to work with in
 * development mode.
 *
 * <p>Uses a dedicated properties file that enables Liquibase with the {@code dev} context.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(locations = "classpath:application-seed-test.properties")
class LiquibaseSeedDataTest {

  @Autowired private JdbcTemplate jdbcTemplate;

  // ─── Test 1: seed PIN credentials are inserted ───────────────────────────

  @Test
  void seedPinCredentialsAreInserted() {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM pin_credentials WHERE active = false", Integer.class);
    assertEquals(3, count, "3 inactive (historical) PINs should be present from seed data");
  }

  // ─── Test 2: seed access events are inserted ───────────────────────────

  @Test
  void seedAccessEventsAreInserted() {
    Integer count =
        jdbcTemplate.queryForObject("SELECT COUNT(*) FROM access_events", Integer.class);
    assertTrue(
        count >= 115, "At least 115 access events should be present from seed data, got " + count);
  }

  // ─── Test 3: seed data includes both PIN and RFID events ─────────────────

  @Test
  void seedDataIncludesBothMethods() {
    Integer pinCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE method = 'PIN'", Integer.class);
    Integer rfidCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE method = 'RFID'", Integer.class);

    assertTrue(pinCount > 0, "PIN events should be present in seed data");
    assertTrue(rfidCount > 0, "RFID events should be present in seed data");
  }

  // ─── Test 4: seed data includes both success and failure events ─────────

  @Test
  void seedDataIncludesBothSuccessAndFailure() {
    Integer successCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE success = true", Integer.class);
    Integer failureCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE success = false", Integer.class);

    assertTrue(successCount > 0, "Successful events should be present in seed data");
    assertTrue(failureCount > 0, "Failed events should be present in seed data");
  }

  // ─── Test 5: historical PIN failures are present for anomaly detection ───

  @Test
  void historicalFailuresForAnomalyDetection() {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE method = 'PIN' AND success = false"
                + " AND created_at < CURRENT_TIMESTAMP - INTERVAL '24' HOUR",
            Integer.class);

    assertTrue(
        count >= 30,
        "At least 30 historical PIN failures older than 24h should be present for anomaly detection baseline, got "
            + count);
  }

  // ─── Test 6: active PIN exists alongside historical PINs ─────────────────

  @Test
  void activePinExistsWithHistoricalPins() {
    Integer activeCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM pin_credentials WHERE active = true", Integer.class);
    Integer inactiveCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM pin_credentials WHERE active = false", Integer.class);

    assertEquals(1, activeCount, "Default active PIN should exist");
    assertEquals(3, inactiveCount, "3 historical PINs should exist");
  }

  // ─── Test 7: outlier failure data exists for anomaly detection ───────────

  @Test
  void outlierFailureDataExists() {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM access_events WHERE method = 'PIN' AND success = false"
                + " AND created_at >= CURRENT_TIMESTAMP - INTERVAL '16' HOUR"
                + " AND created_at < CURRENT_TIMESTAMP - INTERVAL '15' HOUR + INTERVAL '30' MINUTE",
            Integer.class);

    assertTrue(
        count >= 1,
        "At least 1 PIN failure should exist in a recent 30-min window for outlier detection, got "
            + count);
  }

  // ─── Test 8: notification logs from seed are present ────────────────────

  @Test
  void seedNotificationLogsArePresent() {
    Integer count =
        jdbcTemplate.queryForObject("SELECT COUNT(*) FROM notification_logs", Integer.class);
    assertTrue(
        count >= 5,
        "At least 5 notification logs should be present from seed data for strategy demo, got "
            + count);
  }

  @Test
  void seedNotificationLogsIncludeMultipleChannels() {
    Integer consoleCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM notification_logs WHERE channel = 'CONSOLE'", Integer.class);
    Integer emailCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM notification_logs WHERE channel = 'EMAIL'", Integer.class);
    Integer smsCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM notification_logs WHERE channel = 'SMS'", Integer.class);

    assertTrue(consoleCount > 0, "Console notifications should be present");
    assertTrue(emailCount > 0, "Email (failed) notifications should be present");
    assertTrue(smsCount > 0, "SMS notifications should be present");
  }

  @Test
  void seedNotificationLogsIncludeFailedStatus() {
    Integer failedCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM notification_logs WHERE status = 'FAILED'", Integer.class);

    assertTrue(
        failedCount >= 1,
        "At least 1 failed notification should be present to demo error state, got " + failedCount);
  }
}

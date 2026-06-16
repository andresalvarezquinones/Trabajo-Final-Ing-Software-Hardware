package com.iot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Liquibase changelog validation test.
 *
 * <p>Verifies that all expected tables are created by Liquibase when the application context starts
 * with an in-memory H2 database.
 *
 * <p>Uses a dedicated {@code application-liquibase-test.properties} so that Liquibase is enabled
 * (unlike the main test suite which disables it for speed).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(locations = "classpath:application-liquibase-test.properties")
class LiquibaseChangelogTest {

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void allExpectedTablesExist() {
    assertTableExists("pin_credentials");
    assertTableExists("block_events");
    assertTableExists("security_config");
    assertTableExists("access_events");
    assertTableExists("rfid_cards");
    assertTableExists("ir_events");
    assertTableExists("alarm_events");
    assertTableExists("notification_logs");
    assertTableExists("notification_config");
  }

  @Test
  void defaultPinIsInserted() {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM pin_credentials WHERE active = true AND pin = '1234'",
            Integer.class);
    assertEquals(1, count, "Default PIN '1234' should be present");
  }

  @Test
  void defaultSecurityConfigIsInserted() {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM security_config WHERE max_attempts = 5", Integer.class);
    assertEquals(1, count, "Default security config should be present");
  }

  @Test
  void sensorReadingsTableIsDropped() {
    // After the changelog runs, sensor_readings should NOT exist
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'SENSOR_READINGS'",
            Integer.class);
    assertEquals(0, count, "Legacy sensor_readings table should be dropped");
  }

  private void assertTableExists(String tableName) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = ?",
            Integer.class,
            tableName.toUpperCase());
    assertEquals(1, count, "Table '" + tableName + "' should be created by Liquibase");
  }
}

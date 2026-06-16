#include <gtest/gtest.h>

#include "sensors/InfraredSensor.cpp"

// ═══════════════════════════════════════════════════════════════════════════
// InfraredSensor Tests
// ═══════════════════════════════════════════════════════════════════════════

class InfraredSensorTest : public ::testing::Test
{
protected:
    InfraredSensor sensor;

    void SetUp() override
    {
        // Reset mock state before each test
        mockMillisValue() = 0;
        mockDigitalReadValue() = LOW;
    }
};

// ── Warm-up period: no triggers during first 60s ───────────────────────────

TEST_F(InfraredSensorTest, WarmUpPeriod_NoTrigger)
{
    sensor.begin(38);

    // During warm-up: simulate LOW->HIGH transition
    mockDigitalReadValue() = HIGH;
    sensor.update();

    // Should NOT trigger during warm-up
    EXPECT_FALSE(sensor.wasTriggered());
    EXPECT_TRUE(sensor.isDetected());
}

// ── LOW->HIGH transition: motion detected ──────────────────────────────────

TEST_F(InfraredSensorTest, LowToHighTransition_Triggered)
{
    sensor.begin(38);

    // Skip warm-up
    mockMillisValue() = 61000;

    // Simulate LOW -> HIGH transition
    mockDigitalReadValue() = LOW;
    sensor.update(); // _lastReading = LOW, _state = LOW

    mockDigitalReadValue() = HIGH;
    sensor.update(); // transition: LOW -> HIGH

    EXPECT_TRUE(sensor.wasTriggered());
    EXPECT_TRUE(sensor.isDetected());
}

// ── HIGH->LOW transition: no motion detected ───────────────────────────────

TEST_F(InfraredSensorTest, HighToLowTransition_NotTriggered)
{
    sensor.begin(38);

    // Skip warm-up
    mockMillisValue() = 61000;

    // First, set to HIGH
    mockDigitalReadValue() = HIGH;
    sensor.update();
    sensor.clearTriggered();

    // Now simulate HIGH -> LOW transition
    mockDigitalReadValue() = LOW;
    sensor.update();

    // Should NOT trigger on HIGH->LOW
    EXPECT_FALSE(sensor.wasTriggered());
    EXPECT_FALSE(sensor.isDetected());
}

// ── clearTriggered() resets the flag ───────────────────────────────────────

TEST_F(InfraredSensorTest, ClearTriggered_ResetsFlag)
{
    sensor.begin(38);

    // Skip warm-up
    mockMillisValue() = 61000;

    // Trigger motion
    mockDigitalReadValue() = HIGH;
    sensor.update();

    EXPECT_TRUE(sensor.wasTriggered());

    // Clear the flag
    sensor.clearTriggered();

    EXPECT_FALSE(sensor.wasTriggered());
}

// ── Multiple triggers without clearing ─────────────────────────────────────

TEST_F(InfraredSensorTest, MultipleTriggers_OnceFlag)
{
    sensor.begin(38);

    // Skip warm-up
    mockMillisValue() = 61000;

    // First trigger
    mockDigitalReadValue() = LOW;
    sensor.update();
    mockDigitalReadValue() = HIGH;
    sensor.update();
    EXPECT_TRUE(sensor.wasTriggered());

    // Simulate the sensor returning to LOW
    mockDigitalReadValue() = LOW;
    sensor.update();

    // Second trigger (HIGH again)
    mockDigitalReadValue() = HIGH;
    sensor.update();

    // Still triggered (wasTriggered stays true until cleared)
    EXPECT_TRUE(sensor.wasTriggered());
}

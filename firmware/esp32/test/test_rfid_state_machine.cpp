#include "mocks/MockContext.hpp"
#include <gtest/gtest.h>

// ── Source files for the linker (test_build_project_src = false) ──────────
#include "states/RfidDoorController.cpp"
#include "states/rfid/RfidIdleState.cpp"
#include "states/rfid/RfidLockedState.cpp"
#include "states/rfid/RfidOpenPhase1State.cpp"
#include "states/rfid/RfidOpenPhase2State.cpp"
#include "states/rfid/RfidTimeWindowState.cpp"

// ═══════════════════════════════════════════════════════════════════════════
// IdleState Tests
// ═══════════════════════════════════════════════════════════════════════════

TEST_F(RfidStateTestFixture, Idle_CardValid_TimeWindow)
{
    rfidReader.setCardPresent(true);
    rfidReader.setUid("AABBCCDD");
    api.setRfidValid(true);

    handle(); // reads card, validates, transitions

    EXPECT_EQ(controller.current(), controller.timeWindowState());
    EXPECT_TRUE(leds.hasCalledSuccess());
}

TEST_F(RfidStateTestFixture, Idle_CardInvalid_StaysIdle)
{
    enter(controller.idleState()); // initialise LED state
    rfidReader.setCardPresent(true);
    rfidReader.setUid("AABBCCDD");
    api.setRfidValid(false);

    handle(); // reads card, validation fails, stays idle

    EXPECT_EQ(controller.current(), controller.idleState());
    EXPECT_TRUE(leds.hasCalledIdle());
}

// ═══════════════════════════════════════════════════════════════════════════
// TimeWindowState Tests
// ═══════════════════════════════════════════════════════════════════════════

class TimeWindowSuite : public RfidStateTestFixture
{
protected:
    void SetUp() override
    {
        ctx.windowStartMs = 0;
        time.setNow(0);
        controller.transitionTo(controller.timeWindowState(), ctx);
    }
};

TEST_F(TimeWindowSuite, TimeWindow_DoorOpen_OpenPhase1)
{
    doorSensor.setOpen(true);
    handle();

    EXPECT_EQ(controller.current(), controller.openPhase1State());
}

TEST_F(TimeWindowSuite, TimeWindow_Timeout_Locked)
{
    time.setNow(15000); // past 10s window
    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
}

// ═══════════════════════════════════════════════════════════════════════════
// OpenPhase1State Tests
// ═══════════════════════════════════════════════════════════════════════════

class OpenPhase1Suite : public RfidStateTestFixture
{
protected:
    void SetUp() override
    {
        ctx.openStartMs = 0;
        time.setNow(0);
        controller.transitionTo(controller.openPhase1State(), ctx);
    }
};

TEST_F(OpenPhase1Suite, OpenPhase1_3minPassed_OpenPhase2)
{
    time.setNow(3 * 60 * 1000 + 100); // 3min + 100ms
    handle();

    EXPECT_EQ(controller.current(), controller.openPhase2State());
    EXPECT_TRUE(buzzer.wasTurnedOn());
}

TEST_F(OpenPhase1Suite, OpenPhase1_CardRetapped_Locked)
{
    rfidReader.setCardPresent(true);
    rfidReader.setUid("AABBCCDD");
    ctx.lastUid = "AABBCCDD";

    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
    EXPECT_TRUE(buzzer.wasTurnedOff());
}

TEST_F(OpenPhase1Suite, OpenPhase1_CardDifferent_NoLock)
{
    rfidReader.setCardPresent(true);
    rfidReader.setUid("DIFFERENT");
    ctx.lastUid = "AABBCCDD"; // different from the presented card

    handle();

    EXPECT_EQ(controller.current(), controller.openPhase1State()); // stays
}

// ═══════════════════════════════════════════════════════════════════════════
// OpenPhase2State Tests
// ═══════════════════════════════════════════════════════════════════════════

class OpenPhase2Suite : public RfidStateTestFixture
{
protected:
    void SetUp() override
    {
        ctx.openStartMs = 0;
        time.setNow(0);
        controller.transitionTo(controller.openPhase2State(), ctx);
    }
};

TEST_F(OpenPhase2Suite, OpenPhase2_4minPassed_Locked)
{
    time.setNow(4 * 60 * 1000 + 100); // 4min + 100ms
    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
    EXPECT_TRUE(buzzer.wasTurnedOff());
}

TEST_F(OpenPhase2Suite, OpenPhase2_CardRetapped_Locked)
{
    rfidReader.setCardPresent(true);
    rfidReader.setUid("AABBCCDD");
    ctx.lastUid = "AABBCCDD";

    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
    EXPECT_TRUE(buzzer.wasTurnedOff());
}

// ═══════════════════════════════════════════════════════════════════════════
// LockedState Tests — forced-door detection
// ═══════════════════════════════════════════════════════════════════════════

class LockedSuite : public RfidStateTestFixture
{
protected:
    void SetUp() override
    {
        // Do NOT transition yet — individual tests control when to enter LockedState.
        // This allows testing enter() behaviour (clearOpened, isOpen checks).
    }

    void enterLocked()
    {
        controller.transitionTo(controller.lockedState(), ctx);
    }
};

TEST_F(LockedSuite, Locked_BuzzerOff)
{
    enterLocked();
    EXPECT_TRUE(buzzer.wasTurnedOff());
    EXPECT_TRUE(leds.hasCalledIdle());
}

// ── Forced door (handle) — door opens while locked ─────────────────────────

TEST_F(LockedSuite, Locked_ForcedDoor_TriggersAlarm)
{
    enterLocked();
    doorSensor.setWasOpened(true);
    handle();

    EXPECT_TRUE(alarm.wasTriggered());
}

// ── Stale wasOpened flag from previous state — MUST NOT trigger ────────────

TEST_F(LockedSuite, Locked_StaleOpenedFlag_ClearedOnEntry)
{
    // Simulate: door was opened during a previous state (e.g. OpenPhase1).
    // The wasOpened flag is still true. When transitioning to LockedState,
    // enter() must call clearOpened() so handle() does NOT trigger a false alarm.
    doorSensor.setWasOpened(true);
    enterLocked(); // enter() calls clearOpened()

    handle();

    EXPECT_FALSE(alarm.wasTriggered());
}

// ── Door already open on entry ─────────────────────────────────────────────

TEST_F(LockedSuite, Locked_DoorAlreadyOpenOnEntry_TriggersAlarm)
{
    doorSensor.setOpen(true);
    enterLocked(); // enter() detects isOpen() → triggers alarm

    EXPECT_TRUE(alarm.wasTriggered());
}

// ── Normal operation — door closed, no trigger ─────────────────────────────

TEST_F(LockedSuite, Locked_DoorClosed_NoAlarm)
{
    enterLocked();
    handle();
    EXPECT_FALSE(alarm.wasTriggered());
}

// ── Re-open — valid card from LockedState ────────────────────────────────

TEST_F(LockedSuite, Locked_CardValid_TimeWindow)
{
    enterLocked();
    rfidReader.setCardPresent(true);
    rfidReader.setUid("AABBCCDD");
    api.setRfidValid(true);

    handle();

    EXPECT_EQ(controller.current(), controller.timeWindowState());
}

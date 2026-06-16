#include "mocks/MockContext.hpp"
#include <gtest/gtest.h>

// ── Source files for the linker (test_build_project_src = false) ──────────
#include "states/AlarmState.cpp"
#include "states/BlockedState.cpp"
#include "states/LockedState.cpp"
#include "states/PinDoorController.cpp"
#include "states/PinOkState.cpp"
#include "states/UnlockedState.cpp"

// ═══════════════════════════════════════════════════════════════════════════
// LockedState Tests
// ═══════════════════════════════════════════════════════════════════════════

TEST_F(StateTestFixture, Locked_ValidPin_TransitionsToPinOk)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(true);

    for (int i = 0; i < 5; i++) handle();

    EXPECT_EQ(controller.current(), controller.pinOkState());
    EXPECT_TRUE(leds.hasCalledSuccess());
}

TEST_F(StateTestFixture, Locked_WrongPin_ShowsFailure)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(false);

    for (int i = 0; i < 5; i++) handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
    EXPECT_TRUE(leds.hasCalledFailure());
}

TEST_F(StateTestFixture, Locked_Lockout_TransitionsToBlocked)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(false);
    bruteForce.setThresholdReached(true);

    for (int i = 0; i < 5; i++) handle();

    EXPECT_EQ(controller.current(), controller.blockedState());
    EXPECT_TRUE(alarm.wasTriggered());
}

TEST_F(StateTestFixture, Locked_ForcedDoor_TriggersAlarm)
{
    sensor.setWasOpened(true);
    handle();

    EXPECT_TRUE(alarm.wasTriggered());
    EXPECT_EQ(controller.current(), controller.lockedState());
}

// ═══════════════════════════════════════════════════════════════════════════
// PinOkState Tests
// ═══════════════════════════════════════════════════════════════════════════

class PinOkStateSuite : public StateTestFixture
{
protected:
    void SetUp() override
    {
        ctx.pinOkUntil = 50000;
        time.setNow(0);
        controller.transitionTo(controller.pinOkState(), ctx);
    }
};

TEST_F(PinOkStateSuite, DoorOpens_TransitionsToUnlocked)
{
    sensor.setWasOpened(true);
    handle();

    EXPECT_EQ(controller.current(), controller.unlockedState());
}

TEST_F(PinOkStateSuite, WindowExpires_TransitionsToLocked)
{
    time.setNow(60000); // past pinOkUntil (50000)
    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
}

// ═══════════════════════════════════════════════════════════════════════════
// BlockedState Tests
// ═══════════════════════════════════════════════════════════════════════════

class BlockedStateSuite : public StateTestFixture
{
protected:
    void SetUp() override
    {
        bruteForce.setBlocked(true);
        ctx.blockedUntil = 50000;
        time.setNow(0);
        controller.transitionTo(controller.blockedState(), ctx);
    }
};

TEST_F(BlockedStateSuite, TimerExpires_TransitionsToLocked)
{
    time.setNow(60000); // past blockedUntil (50000)
    handle();

    EXPECT_EQ(controller.current(), controller.lockedState());
}

TEST_F(BlockedStateSuite, ForcedDoor_TriggersAlarm)
{
    sensor.setWasOpened(true);
    handle();

    EXPECT_TRUE(alarm.wasTriggered());
    EXPECT_EQ(controller.current(), controller.blockedState());
}

// ═══════════════════════════════════════════════════════════════════════════
// AlarmState Tests
// ═══════════════════════════════════════════════════════════════════════════

class AlarmStateSuite : public StateTestFixture
{
protected:
    void SetUp() override
    {
        time.setNow(0);
        controller.transitionTo(controller.alarmState(), ctx);
    }
};

TEST_F(AlarmStateSuite, ValidPin_ClearsAlarm_ToPinOkState)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(true);
    bruteForce.setBlocked(false);

    for (int i = 0; i < 5; i++) handle();

    EXPECT_TRUE(alarm.wasCleared());
    // Two-step access: first PIN clears alarm → LockedState
    EXPECT_EQ(controller.current(), controller.lockedState());
}

TEST_F(AlarmStateSuite, ValidPinWhileBlocked_Rejected)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(true);
    bruteForce.setBlocked(true);

    for (int i = 0; i < 5; i++) handle();

    // AC-02: correct PIN is REJECTED when blocked
    EXPECT_FALSE(alarm.wasCleared());
    EXPECT_EQ(controller.current(), controller.alarmState());
    EXPECT_TRUE(leds.hasCalledFailure());
}

TEST_F(AlarmStateSuite, WrongPin_ShowsFailure)
{
    keySeq.resetSequence("1234#");
    pinEntry.setValidateResult(false);

    for (int i = 0; i < 5; i++) handle();

    EXPECT_EQ(controller.current(), controller.alarmState());
    EXPECT_TRUE(leds.hasCalledFailure());
}

// ── Provide our own main so the linker doesn't need gtest_main ───────────
int main(int argc, char** argv)
{
    ::testing::InitGoogleTest(&argc, argv);
    return RUN_ALL_TESTS();
}

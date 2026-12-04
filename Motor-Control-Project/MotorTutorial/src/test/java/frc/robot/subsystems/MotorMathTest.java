// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for the motor's "close enough?" math. No motor needed! */
class MotorMathTest {
  @Test
  void exactlyOnTargetIsWithinTolerance() {
    assertTrue(MotorSubsystem.isWithinTolerance(10, 10, 0.1));
  }

  @Test
  void slightlyShortOrPastIsStillWithinTolerance() {
    assertTrue(MotorSubsystem.isWithinTolerance(10, 9.95, 0.1)); // a little short
    assertTrue(MotorSubsystem.isWithinTolerance(10, 10.05, 0.1)); // a little past
  }

  @Test
  void farAwayIsNotWithinTolerance() {
    assertFalse(MotorSubsystem.isWithinTolerance(10, 9.5, 0.1)); // short
    assertFalse(MotorSubsystem.isWithinTolerance(10, 13.8, 0.1)); // overshot
  }
}

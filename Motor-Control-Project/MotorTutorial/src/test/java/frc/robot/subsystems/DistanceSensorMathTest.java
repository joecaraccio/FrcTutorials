// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for the distance sensor's math. No hardware needed! */
class DistanceSensorMathTest {
  @Test
  void closeValidReadingIsWithin() {
    assertTrue(DistanceSensorSubsystem.isWithin(80, true, 100));
    assertTrue(DistanceSensorSubsystem.isWithin(100, true, 100)); // exactly at the line counts
  }

  @Test
  void farReadingIsNotWithin() {
    assertFalse(DistanceSensorSubsystem.isWithin(250, true, 100));
  }

  @Test
  void invalidReadingIsNeverWithin() {
    // An invalid reading often comes back as a small number. We must NOT believe it!
    assertFalse(DistanceSensorSubsystem.isWithin(0, false, 100));
  }

  @Test
  void closenessGoesFromOneToZero() {
    assertEquals(1.0, DistanceSensorSubsystem.closeness(0, true, 1000), 1e-9);
    assertEquals(0.5, DistanceSensorSubsystem.closeness(500, true, 1000), 1e-9);
    assertEquals(0.0, DistanceSensorSubsystem.closeness(1000, true, 1000), 1e-9);
    assertEquals(0.0, DistanceSensorSubsystem.closeness(4000, true, 1000), 1e-9); // clamped
    assertEquals(0.0, DistanceSensorSubsystem.closeness(50, false, 1000), 1e-9); // invalid
  }
}
